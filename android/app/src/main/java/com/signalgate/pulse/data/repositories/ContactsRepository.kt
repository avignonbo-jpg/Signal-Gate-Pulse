package com.signalgate.pulse.data.repositories

import android.content.Context
import android.provider.ContactsContract
import com.signalgate.pulse.ui.viewmodels.ContactItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository boundary for the platform ContactsProvider.
 *
 * The ViewModel owns permission checks, user-facing errors and presentation state.
 * This class owns the provider query, cursor lifecycle, background dispatcher and
 * phone-number shaping. Provider exceptions propagate to the ViewModel.
 */
class ContactsRepository(private val context: Context) {

    suspend fun loadContacts(): List<ContactItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<ContactItem>()
        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        )

        cursor?.use {
            val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val rawNumberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            if (nameIndex < 0 || rawNumberIndex < 0) return@use
            while (it.moveToNext()) {
                val name = it.getString(nameIndex) ?: continue
                val number = it.getString(rawNumberIndex) ?: continue
                val normalized = normalizeNumber(number)
                if (normalized.isNotBlank()) {
                    result.add(ContactItem(name, number, normalized))
                }
            }
        }

        result
    }

    private fun normalizeNumber(raw: String): String {
        var cleaned = raw.replace(Regex("[^0-9+]"), "")
        if (cleaned.startsWith("1") && cleaned.length == 11) cleaned = "+$cleaned"
        else if (!cleaned.startsWith("+")) cleaned = "+1$cleaned"
        return cleaned
    }
}
