package com.maisha.game.ui.collections

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maisha.game.R
import com.maisha.game.data.local.CollectionsRepository
import com.maisha.game.data.local.DailyLifeRepository
import com.maisha.game.domain.CollectionCategory
import com.maisha.game.domain.CollectionCategorySummary
import com.maisha.game.domain.CollectionsCatalog
import com.maisha.game.domain.DailyStreakState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class CollectionsUiState(
    val isLoading: Boolean = true,
    val totalUnlocked: Int = 0,
    val totalPossible: Int = 0,
    val overallPercent: Int = 0,
    val equippedFrameId: String = DailyStreakState.DEFAULT_FRAME_ID,
    val categories: List<CollectionCategorySummary> = emptyList(),
    val statusMessage: String? = null
)

@HiltViewModel
class CollectionsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val collectionsRepository: CollectionsRepository,
    private val dailyLifeRepository: DailyLifeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CollectionsUiState())
    val uiState: StateFlow<CollectionsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                collectionsRepository.summaryFlow,
                dailyLifeRepository.streakStateFlow
            ) { summary, _ -> summary }
                .collect { summary ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            totalUnlocked = summary.totalUnlocked,
                            totalPossible = summary.totalPossible,
                            overallPercent = summary.overallPercent,
                            equippedFrameId = summary.equippedFrameId,
                            categories = summary.categories
                        )
                    }
                }
        }
    }

    fun onEquipFrame(frameId: String) {
        viewModelScope.launch {
            val equipped = collectionsRepository.equipPortraitFrame(frameId)
            if (equipped) {
                val label = frameDisplayLabel(frameId)
                _uiState.update {
                    it.copy(
                        equippedFrameId = frameId,
                        statusMessage = context.getString(R.string.collections_equipped_tag) + ": $label"
                    )
                }
            }
        }
    }

    fun onDismissStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun frameDisplayLabel(frameId: String): String {
        val spec = CollectionsCatalog.frameSpecOrDefault(frameId)
        val resId = context.resources.getIdentifier(spec.titleKey, "string", context.packageName)
        return if (resId != 0) context.getString(resId) else frameId
    }
}
