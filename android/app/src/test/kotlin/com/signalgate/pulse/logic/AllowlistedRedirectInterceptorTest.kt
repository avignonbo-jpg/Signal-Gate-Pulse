package com.signalgate.pulse.logic

import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.Call
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AllowlistedRedirectInterceptorTest {

    private val interceptor = AllowlistedRedirectInterceptor(
        setOf("raw.githubusercontent.com")
    )

    @Test
    fun nonAllowlistedRedirect_isRejectedBeforeTheNextRequestIsSent() {
        val chain = FakeChain(
            initialRequest = Request.Builder()
                .url("https://raw.githubusercontent.com/start")
                .build(),
            responses = ArrayDeque(
                listOf(
                    redirect("https://evil.example/steal"),
                    ok()
                )
            )
        )

        val failure = assertThrows(IOException::class.java) {
            interceptor.intercept(chain)
        }

        assertEquals("Source redirected to untrusted host: evil.example", failure.message)
        assertEquals(1, chain.proceedCount)
        assertEquals(listOf("raw.githubusercontent.com"), chain.proceededHosts)
    }

    @Test
    fun allowlistedRedirect_isFollowed() {
        val chain = FakeChain(
            initialRequest = Request.Builder()
                .url("https://raw.githubusercontent.com/start")
                .build(),
            responses = ArrayDeque(
                listOf(
                    redirect("https://raw.githubusercontent.com/final"),
                    ok()
                )
            )
        )

        interceptor.intercept(chain).use { response ->
            assertEquals(200, response.code)
        }

        assertEquals(2, chain.proceedCount)
        assertEquals(
            listOf("raw.githubusercontent.com", "raw.githubusercontent.com"),
            chain.proceededHosts
        )
    }

    @Test
    fun nonAllowlistedInitialHost_isRejectedBeforeAnyRequestIsSent() {
        val chain = FakeChain(
            initialRequest = Request.Builder()
                .url("https://evil.example/start")
                .build(),
            responses = ArrayDeque(listOf(ok()))
        )

        val failure = assertThrows(IOException::class.java) {
            interceptor.intercept(chain)
        }

        assertEquals("Source host is not allowlisted: evil.example", failure.message)
        assertEquals(0, chain.proceedCount)
    }

    private fun redirect(location: String): Response = baseResponse()
        .code(302)
        .header("Location", location)
        .build()

    private fun ok(): Response = baseResponse().code(200).build()

    private fun baseResponse(): Response.Builder = Response.Builder()
        .request(Request.Builder().url("https://raw.githubusercontent.com/placeholder").build())
        .protocol(Protocol.HTTP_1_1)
        .message("test")
        .body(ByteArray(0).toResponseBody("text/plain".toMediaType()))

    private class FakeChain(
        private val initialRequest: Request,
        private val responses: ArrayDeque<Response>
    ) : Interceptor.Chain {
        var proceedCount = 0
            private set
        val proceededHosts = mutableListOf<String>()

        override fun request(): Request = initialRequest

        override fun proceed(request: Request): Response {
            proceedCount++
            proceededHosts += request.url.host
            return responses.removeFirst().newBuilder().request(request).build()
        }

        override fun connection(): Connection? = null
        override fun call(): Call = error("unused")
        override fun connectTimeoutMillis(): Int = 1_000
        override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun readTimeoutMillis(): Int = 1_000
        override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun writeTimeoutMillis(): Int = 1_000
        override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
    }
}
