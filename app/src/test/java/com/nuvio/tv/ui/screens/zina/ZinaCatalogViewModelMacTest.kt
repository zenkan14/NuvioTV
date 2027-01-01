package com.nuvio.tv.ui.screens.zina

import com.nuvio.tv.MainDispatcherRule
import com.nuvio.tv.data.local.ZinaDevicePreferences
import com.nuvio.tv.data.zina.ZinaCatalogRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ZinaCatalogViewModelMacTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @Test
    fun changingSelectedMacReopensTheCatalogSession() = runTest {
        val selectedMac = MutableStateFlow("02:00:00:00:00:00")
        val preferences = mockk<ZinaDevicePreferences> {
            every { resolvedMacAddress } returns selectedMac
        }
        val repository = mockk<ZinaCatalogRepository> {
            coEvery { openSession() } returns mockk(relaxed = true)
        }
        val viewModel = ZinaCatalogViewModel(repository, preferences)
        runCurrent()

        viewModel.load(ZinaCatalogSection.LIVE_TV)
        runCurrent()
        coVerify(exactly = 1) { repository.openSession() }

        selectedMac.value = "11:22:33:44:55:66"
        runCurrent()

        coVerify(exactly = 2) { repository.openSession() }
    }
}
