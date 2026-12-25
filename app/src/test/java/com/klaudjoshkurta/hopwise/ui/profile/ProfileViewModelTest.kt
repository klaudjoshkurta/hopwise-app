package com.klaudjoshkurta.hopwise.ui.profile

import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveProfileUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SaveProfileUseCase
import com.klaudjoshkurta.hopwise.testing.FakeProfileRepository
import com.klaudjoshkurta.hopwise.testing.MainDispatcherRule
import com.klaudjoshkurta.hopwise.ui.onboarding.OnboardingViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun `ProfileViewModel seeds from saved profile and saves updates via StateFlow`() = runTest(main.dispatcher) {
        val repo = FakeProfileRepository(UserProfile(name = "Alex", avatarId = "seed-1"))
        val vm = ProfileViewModel(
            observeProfile = ObserveProfileUseCase(repo),
            saveProfile = SaveProfileUseCase(repo),
        )
        runCurrent()

        assertEquals("Alex", vm.uiState.value.name)
        assertEquals("seed-1", vm.uiState.value.avatarId)
        assertTrue(vm.uiState.value.canSave)

        vm.onNameChange("  Maria  ")
        vm.onAvatarSelected("seed-2")
        var callbackFired = false
        vm.save { callbackFired = true }
        runCurrent()

        assertTrue(callbackFired)
        assertEquals(UserProfile(name = "Maria", avatarId = "seed-2"), repo.profile.value)
    }

    @Test
    fun `OnboardingViewModel manages onboarding profile independently`() = runTest(main.dispatcher) {
        val repo = FakeProfileRepository()
        val vm = OnboardingViewModel(saveProfile = SaveProfileUseCase(repo))

        assertFalse(vm.uiState.value.canFinish)

        vm.onNameChange("Nikos")
        assertTrue(vm.uiState.value.canFinish)

        var finished = false
        vm.finish { finished = true }
        runCurrent()

        assertTrue(finished)
        assertEquals("Nikos", repo.profile.value?.name)
    }
}
