package com.signalgate.pulse.ui

import com.signalgate.pulse.logic.SecurityRuleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.clearInvocations
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class BlockedNumbersViewModelPatternTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: SecurityRuleRepository
    private lateinit var viewModel: BlockedNumbersViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = mock()
        runBlocking { whenever(repository.getAllUserRules()).thenReturn(emptyList()) }
        viewModel = BlockedNumbersViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun addPatternRule_savesValidPrefix() {
        viewModel.addPatternRule("+1900", "Toll-free spam")
        dispatcher.scheduler.advanceUntilIdle()

        runBlocking { verify(repository).addManualBlockPattern("+1900", "Toll-free spam") }
        assertNull(viewModel.formError.value)
    }

    @Test
    fun addPatternRule_rejectsInvalidPrefix() {
        clearInvocations(repository)
        viewModel.addPatternRule("+19%", "")
        dispatcher.scheduler.advanceUntilIdle()

        verifyNoInteractions(repository)
        assertTrue(viewModel.formError.value?.contains("valid prefix") == true)
    }
}
