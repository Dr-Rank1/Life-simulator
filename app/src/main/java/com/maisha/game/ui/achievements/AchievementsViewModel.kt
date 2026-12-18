// app/src/main/java/com/maisha/game/ui/achievements/AchievementsViewModel.kt
package com.maisha.game.ui.achievements

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maisha.game.R
import com.maisha.game.data.AchievementCatalog
import com.maisha.game.data.AchievementRepository
import com.maisha.game.data.local.CharacterRepository
import com.maisha.game.data.local.DAILY_SLOT_ID
import com.maisha.game.data.local.DailyLifeRepository
import com.maisha.game.data.local.MAX_SLOTS
import com.maisha.game.data.local.SavedGameLoadResult
import com.maisha.game.data.model.Achievement
import com.maisha.game.data.model.AchievementCategory
import com.maisha.game.data.model.AchievementProgress
import com.maisha.game.data.model.Character
import com.maisha.game.domain.AchievementEngine
import com.maisha.game.domain.AchievementProgressUnit
import com.maisha.game.domain.FinanceEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

@Immutable
data class AchievementListItem(
    val achievement: Achievement,
    val progress: AchievementProgress,
    /** 0f–1f when numeric/tiered progress applies; null for binary achievements. */
    val progressFraction: Float? = null,
    val progressCurrent: Int? = null,
    val progressTarget: Int? = null,
    val progressUnit: AchievementProgressUnit = AchievementProgressUnit.COUNT
)

@Immutable
data class AchievementsUiState(
    val isLoading: Boolean = true,
    val items: List<AchievementListItem> = emptyList(),
    val displayCountryCode: String = "XX",
    val bestNetWorth: Int = 0,
    val bestAge: Int = 0
)

@HiltViewModel
class AchievementsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val achievementRepository: AchievementRepository,
    private val characterRepository: CharacterRepository,
    private val financeEngine: FinanceEngine,
    private val achievementEngine: AchievementEngine,
    private val dailyLifeRepository: DailyLifeRepository
) : ViewModel() {

    constructor(
        context: Context,
        achievementRepository: AchievementRepository,
        characterRepository: CharacterRepository,
        financeEngine: FinanceEngine
    ) : this(
        context = context,
        achievementRepository = achievementRepository,
        characterRepository = characterRepository,
        financeEngine = financeEngine,
        achievementEngine = AchievementEngine(financeEngine),
        dailyLifeRepository = DailyLifeRepository(context)
    )

    private val _uiState = MutableStateFlow(AchievementsUiState())
    val uiState: StateFlow<AchievementsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val slots = characterRepository.getAllSlots().first()
            val loadedCharacters = mutableListOf<Character>()
            var displayCountryCode = slots
                .firstOrNull { !it.isEmpty && !it.isCorrupted }
                ?.countryCode
                ?: "XX"

            var bestNetWorth = 0
            var bestAge = 0
            var latestCharacter: Character? = null
            for (slotId in 0 until MAX_SLOTS) {
                when (val result = characterRepository.loadGame(slotId)) {
                    is SavedGameLoadResult.Success -> {
                        val character = result.game.character
                        loadedCharacters += character
                        if (latestCharacter == null) latestCharacter = character
                        bestNetWorth = maxOf(
                            bestNetWorth,
                            financeEngine.calculateNetWorth(character)
                        )
                        bestAge = maxOf(bestAge, character.age)
                    }
                    else -> Unit
                }
            }
            dailyLifeRepository.getRunForToday()?.character?.let { dailyChar ->
                loadedCharacters += dailyChar
                if (displayCountryCode == "XX") displayCountryCode = dailyChar.countryCode
                if (latestCharacter == null) latestCharacter = dailyChar
                bestNetWorth = maxOf(bestNetWorth, financeEngine.calculateNetWorth(dailyChar))
                bestAge = maxOf(bestAge, dailyChar.age)
            }
            slots.forEach { summary ->
                bestAge = maxOf(bestAge, summary.age ?: 0)
            }

            achievementRepository.getAllProgress().collect { progressList ->
                val progressById = progressList.associateBy { it.achievementId }
                val items = AchievementCatalog.all.map { achievement ->
                    val progress = progressById[achievement.id]
                        ?: AchievementProgress(achievement.id)
                    val bestSpec = if (progress.unlocked) {
                        null
                    } else {
                        val specs = if (loadedCharacters.isEmpty()) {
                            listOfNotNull(
                                achievementEngine.progressFor(
                                    achievementId = achievement.id,
                                    unlocked = false,
                                    countryCode = displayCountryCode,
                                    bestNetWorth = bestNetWorth,
                                    bestAge = bestAge,
                                    character = latestCharacter
                                )
                            )
                        } else {
                            loadedCharacters.mapNotNull { candidate ->
                                achievementEngine.progressFor(
                                    achievementId = achievement.id,
                                    unlocked = false,
                                    countryCode = displayCountryCode,
                                    bestNetWorth = bestNetWorth,
                                    bestAge = bestAge,
                                    character = candidate
                                )
                            }
                        }
                        specs.maxByOrNull { it.fraction }
                    }
                    AchievementListItem(
                        achievement = achievement,
                        progress = progress,
                        progressFraction = bestSpec?.fraction,
                        progressCurrent = bestSpec?.current,
                        progressTarget = bestSpec?.target,
                        progressUnit = bestSpec?.unit ?: AchievementProgressUnit.COUNT
                    )
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        items = items,
                        displayCountryCode = displayCountryCode,
                        bestNetWorth = bestNetWorth,
                        bestAge = bestAge
                    )
                }
            }
        }
    }

    fun formatUnlockDate(unlockedAt: Long?): String? {
        unlockedAt ?: return null
        val formatter = DateFormat.getDateFormat(context)
        val dateText = formatter.format(Date(unlockedAt))
        return context.getString(R.string.format_achievement_unlocked_date, dateText)
    }

    fun itemsForCategory(category: AchievementCategory): List<AchievementListItem> =
        _uiState.value.items.filter { it.achievement.category == category }
}
