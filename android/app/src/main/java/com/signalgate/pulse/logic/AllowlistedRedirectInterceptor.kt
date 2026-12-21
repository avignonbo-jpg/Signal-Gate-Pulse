package com.signalgate.pulse.logic

import java.io.IOException
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

private const val MAX_SOURCE_REDIRECTS = 5

/**
 * Rejects non-allowlisted source hosts before any request is sent. Automatic
 * redirects are disabled on the client, so each redirect hop is checked here
 * before a follow-up request is built.
 */
internal class AllowlistedRedirectInterceptor(
    private val allowedHosts: Set<String>
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()
        requireAllowedHost(request)
        var response = chain.proceed(request)
        var redirectCount = 0

        while (response.isRedirect) {
            val location = response.header("Location")
            val nextUrl = location?.let { request.url.resolve(it) }
            if (nextUrl == null) {
                response.close()
                throw IOException("Source returned a redirect without a valid Location header")
            }
            if (nextUrl.host !in allowedHosts) {
                response.close()
                throw IOException("Source redirected to untrusted host: ${nextUrl.host}")
            }
            if (++redirectCount > MAX_SOURCE_REDIRECTS) {
                response.close()
                throw IOException("Source exceeded $MAX_SOURCE_REDIRECTS redirect limit")
            }
            response.close()
            request = request.newBuilder().url(nextUrl).build()
            requireAllowedHost(request)
            response = chain.proceed(request)
        }
        return response
    }

    private fun requireAllowedHost(request: Request) {
        if (request.url.host !in allowedHosts) {
            throw IOException("Source host is not allowlisted: ${request.url.host}")
        }
    }
}
