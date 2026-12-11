package com.maisha.game.ui.onboarding

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.local.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

const val ONBOARDING_STEP_COUNT = 3

@Immutable
data class OnboardingUiState(
    val currentStep: Int = 0,
    val stepHydrated: Boolean = false,
    val selectedCountryCode: String = CountryCatalog.all().first().code,
    val selectedSampleChoiceIndex: Int? = null,
    val healthStat: Int = 72,
    val happinessStat: Int = 68,
    val smartsStat: Int = 64,
    val looksStat: Int = 70,
    val healthDelta: Int = 0,
    val happinessDelta: Int = 0,
    val smartsDelta: Int = 0,
    val looksDelta: Int = 0,
    val selectedDynastyIndex: Int = 0,
    val navigateToCharacterCreation: Boolean = false
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedStep = settingsRepository.getOnboardingStepSnapshot()
            _uiState.update {
                it.copy(
                    currentStep = savedStep.coerceIn(0, ONBOARDING_STEP_COUNT - 1),
                    stepHydrated = true
                )
            }
        }
    }

    fun onStepSelected(step: Int) {
        val clamped = step.coerceIn(0, ONBOARDING_STEP_COUNT - 1)
        _uiState.update { it.copy(currentStep = clamped, stepHydrated = true) }
        viewModelScope.launch {
            settingsRepository.setOnboardingStep(clamped)
        }
    }

    fun onBackStep() {
        val current = _uiState.value.currentStep
        if (current > 0) {
            onStepSelected(current - 1)
        }
    }

    fun onNextStep() {
        val current = _uiState.value.currentStep
        if (current < ONBOARDING_STEP_COUNT - 1) {
            onStepSelected(current + 1)
        } else {
            onFinish()
        }
    }

    fun onCountrySelected(countryCode: String) {
        _uiState.update { it.copy(selectedCountryCode = countryCode) }
    }

    fun onSampleChoiceSelected(choiceIndex: Int) {
        when (choiceIndex) {
            0 -> _uiState.update {
                it.copy(
                    selectedSampleChoiceIndex = 0,
                    healthStat = 70,
                    happinessStat = 74,
                    smartsStat = 76,
                    looksStat = 70,
                    healthDelta = -2,
                    happinessDelta = 6,
                    smartsDelta = 12,
                    looksDelta = 0
                )
            }
            1 -> _uiState.update {
                it.copy(
                    selectedSampleChoiceIndex = 1,
                    healthStat = 84,
                    happinessStat = 78,
                    smartsStat = 66,
                    looksStat = 74,
                    healthDelta = 12,
                    happinessDelta = 10,
                    smartsDelta = 2,
                    looksDelta = 4
                )
            }
        }
    }

    fun onDynastyIndexSelected(index: Int) {
        _uiState.update { it.copy(selectedDynastyIndex = index.coerceIn(0, 2)) }
    }

    fun onFinish() {
        completeOnboarding()
    }

    fun onSkip() {
        completeOnboarding()
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(navigateToCharacterCreation = false) }
    }

    private fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepository.setOnboardingCompleted()
            _uiState.update { it.copy(navigateToCharacterCreation = true) }
        }
    }
}
