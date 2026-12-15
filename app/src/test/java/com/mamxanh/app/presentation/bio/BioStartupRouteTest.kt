package com.mamxanh.app.presentation.bio

import androidx.lifecycle.SavedStateHandle
import com.mamxanh.app.core.domain.RepositoryResult
import com.mamxanh.app.feature.home.domain.repository.OnboardingRepository
import com.mamxanh.app.feature.home.domain.repository.OnboardingRequest
import com.mamxanh.app.feature.home.presentation.ui.onboarding.OnboardingAction
import com.mamxanh.app.feature.home.presentation.ui.onboarding.OnboardingViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BioStartupRouteTest {
    @Test
    fun `fresh install starts directly on onboarding instead of flashing home`() {
        assertEquals("onboard", resolveInitialRoute(onboarded = false))
        assertFalse(loadingNativeWorld(onboarded = false).onboarded)
    }

    @Test
    fun `onboarded user starts directly on home`() {
        assertEquals("home", resolveInitialRoute(onboarded = true))
        assertTrue(loadingNativeWorld(onboarded = true).onboarded)
    }

    @Test
    fun `acknowledgeCompletion preserves final onboarding step so first step does not flash`() {
        val repo =
            object : OnboardingRepository {
                override fun isComplete(): Boolean = false

                override fun finish(request: OnboardingRequest): RepositoryResult<String> = RepositoryResult.Success("ok")
            }
        val viewModel = OnboardingViewModel(repo, SavedStateHandle(mapOf("step" to 4)))
        assertEquals(4, viewModel.state.value.step)
        viewModel.acknowledgeCompletion()
        assertEquals(4, viewModel.state.value.step)
        viewModel.resetForEntry()
        assertEquals(0, viewModel.state.value.step)
        viewModel.dispatch(OnboardingAction.Next)
        assertEquals(1, viewModel.state.value.step)
    }
}
