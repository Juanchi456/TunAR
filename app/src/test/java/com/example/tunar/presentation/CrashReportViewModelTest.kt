package com.example.tunar.presentation

import com.example.tunar.domain.repository.CrashReportRepository
import com.example.tunar.presentation.diagnostics.CrashReportUiState
import com.example.tunar.presentation.diagnostics.CrashReportViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CrashReportViewModelTest {

    private class FakeCrashReports(var report: String?) : CrashReportRepository {
        override suspend fun pendingReport(): String? = report
        override suspend fun clear() {
            report = null
        }
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `sin informe no muestra nada`() {
        val viewModel = CrashReportViewModel(FakeCrashReports(null))
        assertEquals(CrashReportUiState.None, viewModel.uiState.value)
    }

    @Test
    fun `con informe lo ofrece y al descartarlo lo borra`() {
        val repository = FakeCrashReports("informe")
        val viewModel = CrashReportViewModel(repository)
        assertEquals(CrashReportUiState.Pending("informe"), viewModel.uiState.value)

        viewModel.onDismissed()

        assertEquals(CrashReportUiState.None, viewModel.uiState.value)
        assertNull(repository.report)
    }
}
