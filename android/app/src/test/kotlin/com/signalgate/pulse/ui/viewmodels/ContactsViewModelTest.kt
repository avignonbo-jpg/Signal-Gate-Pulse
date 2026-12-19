package com.signalgate.pulse.ui.viewmodels

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.signalgate.pulse.data.repositories.ContactsRepository
import com.signalgate.pulse.database.SignalGateDatabase
import com.signalgate.pulse.database.daos.UnifiedEntryDao
import com.signalgate.pulse.database.repositories.DataSourceRepository
import com.signalgate.pulse.database.repositories.SettingRepository
import com.signalgate.pulse.logic.SecurityRuleRepository
import com.signalgate.pulse.ui.screens.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ContactsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun loadContacts_leavesContactsUnselectedAndDoesNotWriteAllowList(): Unit {
        runTest(mainDispatcherRule.dispatcher) {
            val contactsRepository = mock<ContactsRepository>()
            whenever(contactsRepository.loadContacts()).thenReturn(
                listOf(
                    ContactItem("Ada", "+1 555 0100", "15550100"),
                    ContactItem("Grace", "+1 555 0101", "15550101")
                )
            )
            val securityRuleRepository = mock<SecurityRuleRepository>()
            val viewModel = ContactsViewModel(
                securityRuleRepository = securityRuleRepository,
                settingRepository = mock(),
                contactsRepository = contactsRepository
            )

            viewModel.loadContacts(mock<Context>())
            advanceUntilIdle()

            assertEquals(0, viewModel.selectedCount)
            verify(securityRuleRepository, never()).addContactsAllowBatch(any(), any())
        }
    }

    @Test
    fun loadContacts_whenPermissionDenied_showsMessageAndSkipsRepository(): Unit {
        runTest(mainDispatcherRule.dispatcher) {
            val app = ApplicationProvider.getApplicationContext<Application>()
            Shadows.shadowOf(app).denyPermissions(Manifest.permission.READ_CONTACTS)
            val contactsRepository = mock<ContactsRepository>()
            val viewModel = ContactsViewModel(
                securityRuleRepository = mock(),
                settingRepository = mock(),
                contactsRepository = contactsRepository
            )

            viewModel.loadContacts(app)
            advanceUntilIdle()

            assertEquals(0, viewModel.contacts.value.size)
            assertEquals(
                "Contacts permission is not granted. You can skip this step.",
                viewModel.saveError.value
            )
            verifyNoInteractions(contactsRepository)
        }
    }

    @Test
    fun loadContacts_whenRepositoryFails_showsErrorAndClearsContacts(): Unit {
        runTest(mainDispatcherRule.dispatcher) {
            val contactsRepository = mock<ContactsRepository>()
            whenever(contactsRepository.loadContacts()).thenThrow(RuntimeException("provider failed"))
            val viewModel = ContactsViewModel(
                securityRuleRepository = mock(),
                settingRepository = mock(),
                contactsRepository = contactsRepository
            )

            viewModel.loadContacts(mock())
            advanceUntilIdle()

            assertEquals(0, viewModel.contacts.value.size)
            assertEquals(
                "Couldn't load contacts — please try again.",
                viewModel.saveError.value
            )
        }
    }

    @Test
    fun skipContactImport_doesNotWriteAllowListOrEntries(): Unit {
        runTest(mainDispatcherRule.dispatcher) {
            val dataSourceRepository = mock<DataSourceRepository>()
            val database = mock<SignalGateDatabase>()
            val unifiedEntryDao = mock<UnifiedEntryDao>()
            val viewModel = ContactsViewModel(
                securityRuleRepository = SecurityRuleRepository(
                    dataSourceRepository = dataSourceRepository,
                    database = database,
                    unifiedEntryDao = unifiedEntryDao,
                    settingRepository = mock<SettingRepository>()
                ),
                settingRepository = mock(),
                contactsRepository = mock()
            )

            viewModel.skipContactImport()

            verifyNoInteractions(dataSourceRepository, database, unifiedEntryDao)
        }
    }
}
