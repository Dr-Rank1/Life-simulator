// app/src/main/java/com/maisha/game/ui/main/FamilyScreen.kt
package com.maisha.game.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.BenefactorFavorType
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CommunityStandingTier
import com.maisha.game.data.model.FamilyAlliance
import com.maisha.game.data.model.FamilyFeud
import com.maisha.game.data.model.FamilyHeritageTag
import com.maisha.game.data.model.FeudAction
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.Pet
import com.maisha.game.data.model.PetSpecies
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SocialBondType
import com.maisha.game.data.model.SocialEcosystemState
import com.maisha.game.domain.GiftTier
import com.maisha.game.domain.InteractionType
import com.maisha.game.domain.PetCareAction
import com.maisha.game.domain.RelationshipEngine
import com.maisha.game.domain.YearQuestKind
import com.maisha.game.domain.hasSpouse
import com.maisha.game.domain.isMarried
import com.maisha.game.domain.isPlatonicAlly
import com.maisha.game.ui.components.ConfirmActionDialog
import com.maisha.game.ui.components.ConfirmSeverity
import com.maisha.game.ui.components.ConfirmableActionHost
import com.maisha.game.ui.components.FamilyTreeCanvas
import com.maisha.game.ui.components.MaishaIcon
import com.maisha.game.ui.components.PersonCard
import com.maisha.game.ui.components.PersonDetailSheet
import com.maisha.game.ui.components.PetCard
import com.maisha.game.ui.components.PetDetailSheet
import com.maisha.game.ui.components.JuaMascot
import com.maisha.game.ui.components.JuaPose
import com.maisha.game.ui.components.rememberConfirmableAction
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.EmptyState
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaRadius
import com.maisha.game.ui.theme.MaishaSpacing
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

private enum class FamilyCategory { ALL, FAMILY, FRIENDS, PETS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyScreen(
    character: Character,
    uiState: LifeUiState,
    snackbarHostState: SnackbarHostState,
    onMemberClick: (Person) -> Unit,
    onMemberDismiss: () -> Unit,
    onPetClick: (Pet) -> Unit,
    onPetDismiss: () -> Unit,
    onPetCare: (String, PetCareAction) -> Unit,
    onInteraction: (String, InteractionType, GiftTier?) -> Unit,
    onMessageDismissed: () -> Unit,
    onFindDate: () -> Unit,
    onSeekFriendship: () -> Unit,
    onDismissDatingProspects: () -> Unit,
    onStartDating: (Person) -> Unit,
    onMakeExclusive: (String) -> Unit = {},
    onPropose: (String) -> Unit,
    onProposeWithPrenup: (String) -> Unit = onPropose,
    onBreakUp: (String) -> Unit,
    onHaveChild: () -> Unit,
    onRelationshipMessageDismissed: () -> Unit,
    onDismissFamilyDatingTip: () -> Unit,
    onDismissFamilyDetailTip: () -> Unit,
    onThrowParty: (Int) -> Unit,
    onResolveFeudAction: (String, FeudAction) -> Unit = { _, _ -> },
    onCallInBenefactorFavor: (String, BenefactorFavorType) -> Unit = { _, _ -> },
    onReconcileRivalry: (String) -> Unit = {},
    onOpenAncestry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val partyConfirm = rememberConfirmableAction<Int>()
    var showPartyTiers by remember { mutableStateOf(false) }
    var activeFeudToManage by remember { mutableStateOf<FamilyFeud?>(null) }
    var activeAllianceToManage by remember { mutableStateOf<FamilyAlliance?>(null) }

    val partyModest = EconomyScaler.scaleAmount(
        RelationshipEngine.PARTY_BUDGET_MIN_KENYA,
        character.countryCode
    )
    val partyNice = EconomyScaler.scaleAmount(
        RelationshipEngine.partyBudgetNiceKenya(),
        character.countryCode
    )
    val partyLavish = EconomyScaler.scaleAmount(
        RelationshipEngine.PARTY_BUDGET_MAX_KENYA,
        character.countryCode
    )
    val dateFee = EconomyScaler.scaleAmount(
        RelationshipEngine.FIRST_DATE_COST_KENYA,
        character.countryCode
    )
    val seekCost = EconomyScaler.scaleAmount(
        RelationshipEngine.SEEK_FRIEND_COST_KENYA,
        character.countryCode
    )
    val feedCost = EconomyScaler.scaleAmount(
        RelationshipEngine.PET_FEED_COST_KENYA,
        character.countryCode
    )
    val vetCost = EconomyScaler.scaleAmount(
        RelationshipEngine.PET_VET_COST_KENYA,
        character.countryCode
    )
    val childCost = EconomyScaler.scaleAmount(
        RelationshipEngine.CHILD_HOSPITAL_COST_KENYA,
        character.countryCode
    )
    val divorceCost = EconomyScaler.scaleAmount(
        RelationshipEngine.DIVORCE_SETTLEMENT_KENYA,
        character.countryCode
    )
    val dateNightCost = EconomyScaler.scaleRelationshipCost(
        RelationshipEngine.DATE_NIGHT_COST_KENYA,
        character.countryCode,
        character.age
    )

    val friendCount = character.family.count { it.alive && it.isPlatonicAlly() }
    val incarcerated = character.criminalRecord.currentlyIncarcerated
    val awaitingTrial = character.criminalRecord.awaitingTrial
    val canHostParty = character.alive &&
        character.age >= 16 &&
        !incarcerated &&
        !awaitingTrial &&
        character.family.any {
            it.alive && (it.isPlatonicAlly() || it.relation == RelationType.SIBLING)
        }
    val canMeetPeople = character.alive &&
        character.age >= 6 &&
        !character.lifestyle.socializedThisYear &&
        friendCount < RelationshipEngine.MAX_FRIENDS &&
        !incarcerated &&
        !awaitingTrial

    LaunchedEffect(uiState.familyInteractionMessage) {
        uiState.familyInteractionMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onMessageDismissed()
        }
    }

    LaunchedEffect(uiState.relationshipMessage) {
        uiState.relationshipMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onRelationshipMessageDismissed()
        }
    }

    val partner = remember(character.family) { character.family.filter { it.relation == RelationType.SPOUSE } }
    val children = remember(character.family) { character.family.filter { it.relation == RelationType.CHILD } }
    val grandchildren = remember(character.family) { character.family.filter { it.relation == RelationType.GRANDCHILD } }
    val parents = remember(character.family) {
        character.family.filter {
            it.relation == RelationType.MOTHER || it.relation == RelationType.FATHER
        }
    }
    val siblings = remember(character.family) { character.family.filter { it.relation == RelationType.SIBLING } }
    val socialCircle = remember(character.family) {
        character.family.filter {
            it.relation == RelationType.FRIEND ||
                it.relation == RelationType.BEST_FRIEND ||
                it.relation == RelationType.ENEMY
        }
    }
    val others = remember(character.family) {
        character.family.filter {
            it.relation != RelationType.SPOUSE &&
                it.relation != RelationType.CHILD &&
                it.relation != RelationType.GRANDCHILD &&
                it.relation != RelationType.MOTHER &&
                it.relation != RelationType.FATHER &&
                it.relation != RelationType.SIBLING &&
                it.relation != RelationType.FRIEND &&
                it.relation != RelationType.BEST_FRIEND &&
                it.relation != RelationType.ENEMY
        }
    }

    val recurringRivals = remember(character.family) {
        character.family.filter {
            it.alive && (it.socialBond == SocialBondType.RECURRING_RIVAL || it.relation == RelationType.ENEMY)
        }
    }
    val mentorsAndBenefactors = remember(character.family) {
        character.family.filter {
            it.alive && it.socialBond == SocialBondType.BENEFACTOR_MENTOR
        }
    }

    ConfirmableActionHost(
        state = partyConfirm,
        onConfirmed = { budget -> onThrowParty(budget) }
    ) { budget, onConfirm, onDismiss ->
        val estimatedBoost = run {
            val minB = partyModest.coerceAtLeast(1)
            val maxB = partyLavish.coerceAtLeast(minB + 1)
            val t = ((budget - minB).toFloat() / (maxB - minB)).coerceIn(0f, 1f)
            (RelationshipEngine.PARTY_BOOST_MIN +
                (RelationshipEngine.PARTY_BOOST_MAX - RelationshipEngine.PARTY_BOOST_MIN) * t)
                .toInt()
                .coerceIn(RelationshipEngine.PARTY_BOOST_MIN, RelationshipEngine.PARTY_BOOST_MAX)
        }
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_throw_party_title),
            description = stringResource(
                R.string.dialog_throw_party_tier_body,
                formatMoney(budget, character.countryCode),
                estimatedBoost
            ),
            confirmLabel = stringResource(R.string.btn_host_party),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    var selectedCategoryIndex by rememberSaveable { mutableIntStateOf(0) }
    var isTreeView by rememberSaveable { mutableStateOf(false) }

    val category = FamilyCategory.entries.getOrElse(selectedCategoryIndex) { FamilyCategory.ALL }
    val showFamily = category == FamilyCategory.ALL || category == FamilyCategory.FAMILY
    val showFriends = category == FamilyCategory.ALL || category == FamilyCategory.FRIENDS
    val showPets = category == FamilyCategory.ALL || category == FamilyCategory.PETS

    val chipLabels = listOf(
        stringResource(R.string.chip_family_all),
        stringResource(R.string.chip_family_family),
        stringResource(R.string.chip_family_friends),
        stringResource(R.string.chip_family_pets)
    )
    val hasBondFamilyQuest = uiState.yearQuests.any { it.kind == YearQuestKind.BOND_FAMILY }

    val filteredEmpty = when (category) {
        FamilyCategory.ALL -> character.family.isEmpty() && character.pets.isEmpty()
        FamilyCategory.FAMILY ->
            parents.isEmpty() && siblings.isEmpty() && partner.isEmpty() &&
                children.isEmpty() && grandchildren.isEmpty() && others.isEmpty()
        FamilyCategory.FRIENDS -> socialCircle.isEmpty()
        FamilyCategory.PETS -> character.pets.isEmpty()
    }

    val peopleForTree = remember(category, character.family, partner, parents, siblings, children, grandchildren, socialCircle, others) {
        when (category) {
            FamilyCategory.ALL -> character.family
            FamilyCategory.FAMILY -> partner + parents + siblings + children + grandchildren + others
            FamilyCategory.FRIENDS -> socialCircle
            FamilyCategory.PETS -> emptyList()
        }
    }

    val canDateFromScreen = character.alive &&
        character.age >= 18 &&
        !character.hasSpouse() &&
        !incarcerated &&
        !awaitingTrial

    val familyListState = rememberLazyListState()
    val bannerState = com.maisha.game.ui.kit.rememberContextBannerCollapseState()
    val familyContext = com.maisha.game.ui.theme.MaishaContext.FAMILY
    CompositionLocalProvider(com.maisha.game.ui.theme.LocalMaishaContext provides familyContext) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(tokens.canvas)
                .nestedScroll(
                    bannerState.createNestedScroll {
                        isTreeView || (familyListState.firstVisibleItemIndex == 0 && familyListState.firstVisibleItemScrollOffset == 0)
                    }
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                com.maisha.game.ui.kit.ContextHeaderBanner(
                    context = familyContext,
                    title = stringResource(R.string.screen_family),
                    subtitle = stringResource(R.string.format_family_member_count, character.family.size + character.pets.size),
                    leadingIcon = AppIcons.Family,
                    scrollOffsetPx = bannerState.scrollOffsetPx,
                    collapseRangePx = bannerState.collapseRangePx,
                    expandedHeight = 96.dp,
                    collapsedHeight = 56.dp
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
            if (hasBondFamilyQuest) {
                InlineBanner(
                    message = stringResource(R.string.family_quest_hint),
                    severity = BannerSeverity.SUCCESS
                )
            }

            if (incarcerated) {
                InlineBanner(
                    message = stringResource(R.string.family_prison_notice),
                    severity = BannerSeverity.WARNING
                )
            }

            val emptyWithDateCta = character.family.isEmpty() && character.pets.isEmpty() && canDateFromScreen
            val showTopDateButton = canDateFromScreen && !emptyWithDateCta
            if (showTopDateButton || canMeetPeople) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showTopDateButton) {
                        LedgeButton(
                            text = stringResource(R.string.btn_find_date),
                            onClick = onFindDate,
                            variant = LedgeButtonVariant.PRIMARY,
                            size = LedgeButtonSize.SMALL,
                            tone = Tone.BRAND,
                            leadingIcon = Icons.Rounded.Favorite,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    if (canMeetPeople) {
                        LedgeButton(
                            text = stringResource(
                                R.string.btn_meet_people,
                                formatMoney(seekCost, character.countryCode)
                            ),
                            onClick = onSeekFriendship,
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL,
                            tone = Tone.INFO,
                            leadingIcon = AppIcons.Relationship,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }

            // Segmented Filter Chips (ALL / FAMILY / FRIENDS / PETS) + List/Tree View Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                chipLabels.forEachIndexed { idx, label ->
                    TagChip(
                        label = label,
                        tone = Tone.BRAND,
                        selected = selectedCategoryIndex == idx,
                        onClick = { selectedCategoryIndex = idx }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val totalPeopleCount = character.family.size + character.pets.size
                Text(
                    text = stringResource(R.string.format_family_member_count, totalPeopleCount),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.inkSecondary
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TagChip(
                        label = stringResource(R.string.family_view_list),
                        tone = Tone.INFO,
                        leadingIcon = AppIcons.ListView,
                        selected = !isTreeView,
                        onClick = { isTreeView = false },
                        modifier = Modifier.testTag("family_toggle_list")
                    )
                    TagChip(
                        label = stringResource(R.string.family_view_tree),
                        tone = Tone.INFO,
                        leadingIcon = AppIcons.TreeView,
                        selected = isTreeView,
                        onClick = {
                            isTreeView = true
                            if (category == FamilyCategory.PETS) {
                                selectedCategoryIndex = 0
                            }
                        },
                        modifier = Modifier.testTag("family_toggle_tree")
                    )
                }
            }

            if (isTreeView) {
                Box(modifier = Modifier.weight(1f)) {
                    FamilyTreeCanvas(
                        character = character,
                        people = peopleForTree,
                        onMemberClick = onMemberClick,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else if (character.family.isEmpty() && character.pets.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.empty_family_title),
                    body = stringResource(R.string.empty_family),
                    icon = AppIcons.Family,
                    tone = Tone.WARM,
                    vectorIllustration = { JuaMascot(pose = JuaPose.WAVE, size = 60.dp) },
                    ctaLabel = if (canDateFromScreen) stringResource(R.string.btn_find_date) else null,
                    onCtaClick = if (canDateFromScreen) onFindDate else null,
                    modifier = Modifier.padding(top = MaishaSpacing.sm)
                )
            } else if (filteredEmpty) {
                EmptyState(
                    title = stringResource(R.string.family_filter_empty_title, chipLabels[selectedCategoryIndex]),
                    body = stringResource(R.string.family_filter_empty_body),
                    icon = AppIcons.Sunrise,
                    tone = Tone.INFO,
                    vectorIllustration = { JuaMascot(pose = JuaPose.THINK, size = 56.dp) },
                    modifier = Modifier.padding(top = MaishaSpacing.sm)
                )
            } else {
                LazyColumn(
                    state = familyListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("family_roster_list")
                        .semantics {
                            isTraversalGroup = true
                            traversalIndex = 1f
                        },
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (category == FamilyCategory.ALL || category == FamilyCategory.FAMILY || category == FamilyCategory.FRIENDS) {
                        item(key = "section_community_standing") {
                            SocialEcosystemPanel(
                                state = character.socialEcosystem,
                                rivals = recurringRivals,
                                mentors = mentorsAndBenefactors,
                                onFeudActionClick = { activeFeudToManage = it },
                                onAllianceActionClick = { activeAllianceToManage = it },
                                onRivalActionClick = { onReconcileRivalry(it.id) },
                                onMentorActionClick = onMemberClick,
                                onOpenAncestry = onOpenAncestry
                            )
                        }
                    }

                    if (showFamily && partner.isNotEmpty()) {
                        item(key = "section_partner_header") {
                            SectionHeader(
                                title = stringResource(R.string.section_partner),
                                icon = AppIcons.SetUpDate,
                                tone = Tone.WARM
                            )
                        }
                        items(partner, key = { "partner_${it.id}" }) { member ->
                            FamilyPersonCard(
                                member = member,
                                playerCountryCode = character.countryCode,
                                onQuickAction = { type -> onInteraction(member.id, type, null) },
                                onClick = { onMemberClick(member) }
                            )
                        }
                    }

                    if (showFamily && parents.isNotEmpty()) {
                        item(key = "section_parents_header") {
                            SectionHeader(
                                title = stringResource(R.string.section_parents),
                                icon = AppIcons.Family,
                                tone = Tone.INFO
                            )
                        }
                        items(parents, key = { "parent_${it.id}" }) { member ->
                            FamilyPersonCard(
                                member = member,
                                playerCountryCode = character.countryCode,
                                onQuickAction = { type -> onInteraction(member.id, type, null) },
                                onClick = { onMemberClick(member) }
                            )
                        }
                    }

                    if (showFamily && siblings.isNotEmpty()) {
                        item(key = "section_siblings_header") {
                            SectionHeader(
                                title = stringResource(R.string.section_siblings),
                                icon = AppIcons.Family,
                                tone = Tone.BRAND
                            )
                        }
                        items(siblings, key = { "sibling_${it.id}" }) { member ->
                            FamilyPersonCard(
                                member = member,
                                playerCountryCode = character.countryCode,
                                onQuickAction = { type -> onInteraction(member.id, type, null) },
                                onClick = { onMemberClick(member) }
                            )
                        }
                    }

                    if (showFamily && children.isNotEmpty()) {
                        item(key = "section_children_header") {
                            SectionHeader(
                                title = stringResource(R.string.section_children),
                                icon = AppIcons.Childhood,
                                tone = Tone.POSITIVE
                            )
                        }
                        items(children, key = { "child_${it.id}" }) { member ->
                            FamilyPersonCard(
                                member = member,
                                playerCountryCode = character.countryCode,
                                onQuickAction = { type -> onInteraction(member.id, type, null) },
                                onClick = { onMemberClick(member) }
                            )
                        }
                    }

                    if (showFamily && grandchildren.isNotEmpty()) {
                        item(key = "section_grandchildren_header") {
                            SectionHeader(
                                title = stringResource(R.string.section_grandchildren),
                                icon = AppIcons.Childhood,
                                tone = Tone.POSITIVE
                            )
                        }
                        items(grandchildren, key = { "grandchild_${it.id}" }) { member ->
                            FamilyPersonCard(
                                member = member,
                                playerCountryCode = character.countryCode,
                                onQuickAction = { type -> onInteraction(member.id, type, null) },
                                onClick = { onMemberClick(member) }
                            )
                        }
                    }

                    if (showFriends && socialCircle.isNotEmpty()) {
                        item(key = "section_friends_header") {
                            SectionHeader(
                                title = stringResource(R.string.section_friends_rivals),
                                icon = AppIcons.Relationship,
                                tone = Tone.INFO
                            )
                        }
                        items(socialCircle, key = { "friend_${it.id}" }) { member ->
                            FamilyPersonCard(
                                member = member,
                                playerCountryCode = character.countryCode,
                                onQuickAction = { type -> onInteraction(member.id, type, null) },
                                onClick = { onMemberClick(member) }
                            )
                        }
                    }

                    if (showFamily && others.isNotEmpty()) {
                        item(key = "section_other_header") {
                            SectionHeader(
                                title = stringResource(R.string.section_other),
                                icon = AppIcons.Relationship,
                                tone = Tone.NEUTRAL
                            )
                        }
                        items(others, key = { "other_${it.id}" }) { member ->
                            FamilyPersonCard(
                                member = member,
                                playerCountryCode = character.countryCode,
                                onQuickAction = { type -> onInteraction(member.id, type, null) },
                                onClick = { onMemberClick(member) }
                            )
                        }
                    }

                    if (showPets && character.pets.isNotEmpty()) {
                        item(key = "section_pets_header") {
                            SectionHeader(
                                title = stringResource(R.string.section_pets),
                                icon = AppIcons.AdoptionPets,
                                tone = Tone.WARM
                            )
                        }
                        items(character.pets, key = { "pet_${it.id}" }) { pet ->
                            PetCard(
                                pet = pet,
                                speciesLabel = petSpeciesLabel(pet.species),
                                onClick = { onPetClick(pet) }
                            )
                        }
                    }

                    item(key = "fab_spacer") {
                        Spacer(modifier = Modifier.height(76.dp))
                    }
                }
            }
        }
        }

        if (canHostParty) {
            FloatingActionButton(
                onClick = { showPartyTiers = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(MaishaSpacing.md),
                containerColor = tokens.positive.accent,
                contentColor = tokens.positive.onAccent
            ) {
                MaishaIcon(
                    icon = AppIcons.Family,
                    contentDescription = stringResource(R.string.btn_host_party),
                    size = 24.dp
                )
            }
        }
    }
    }

    if (showPartyTiers) {
        SheetScaffold(
            title = stringResource(R.string.sheet_party_tiers_title),
            subtitle = stringResource(R.string.btn_host_party),
            leadingIcon = AppIcons.Family,
            tone = Tone.POSITIVE,
            context = com.maisha.game.ui.theme.MaishaContext.FAMILY,
            onDismiss = { showPartyTiers = false }
        ) {
            LedgeButton(
                text = "${stringResource(R.string.party_tier_modest)} · ${formatMoney(partyModest, character.countryCode)}",
                onClick = {
                    showPartyTiers = false
                    partyConfirm.request(partyModest)
                },
                variant = LedgeButtonVariant.PRIMARY,
                size = LedgeButtonSize.MEDIUM,
                tone = Tone.POSITIVE,
                fillMaxWidth = true,
                enabled = character.stats.money >= partyModest
            )
            LedgeButton(
                text = "${stringResource(R.string.party_tier_nice)} · ${formatMoney(partyNice, character.countryCode)}",
                onClick = {
                    showPartyTiers = false
                    partyConfirm.request(partyNice)
                },
                variant = LedgeButtonVariant.PRIMARY,
                size = LedgeButtonSize.MEDIUM,
                tone = Tone.WARM,
                fillMaxWidth = true,
                enabled = character.stats.money >= partyNice
            )
            LedgeButton(
                text = "${stringResource(R.string.party_tier_lavish)} · ${formatMoney(partyLavish, character.countryCode)}",
                onClick = {
                    showPartyTiers = false
                    partyConfirm.request(partyLavish)
                },
                variant = LedgeButtonVariant.PRIMARY,
                size = LedgeButtonSize.MEDIUM,
                tone = Tone.BRAND,
                fillMaxWidth = true,
                enabled = character.stats.money >= partyLavish
            )
        }
    }

    if (uiState.showDatingProspects) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val pendingDate = rememberConfirmableAction<Person>()
        ConfirmableActionHost(
            state = pendingDate,
            onConfirmed = { prospect -> onStartDating(prospect) }
        ) { prospect, onConfirm, onDismiss ->
            ConfirmActionDialog(
                title = stringResource(R.string.btn_start_dating),
                description = stringResource(
                    R.string.confirm_first_date_body,
                    prospect.name,
                    formatMoney(dateFee, character.countryCode)
                ),
                confirmLabel = stringResource(R.string.btn_start_dating),
                severity = ConfirmSeverity.NEUTRAL,
                onConfirm = onConfirm,
                onDismiss = onDismiss
            )
        }
        ModalBottomSheet(
            onDismissRequest = onDismissDatingProspects,
            sheetState = sheetState,
            containerColor = tokens.surface,
            contentColor = tokens.inkPrimary,
            scrimColor = tokens.scrim,
            shape = RoundedCornerShape(topStart = MaishaRadius.sheet, topEnd = MaishaRadius.sheet),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(tokens.hairline)
                )
            }
        ) {
            com.maisha.game.ui.components.DatingMatchSheet(
                prospects = uiState.datingProspects,
                playerCountryCode = character.countryCode,
                dateFeeLabel = formatMoney(dateFee, character.countryCode),
                onStartDating = { pendingDate.request(it) },
                onDismiss = onDismissDatingProspects,
                playerSmarts = character.stats.smarts,
                playerLooks = character.stats.looks
            )
        }
    }

    uiState.selectedFamilyMember?.let { member ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onMemberDismiss,
            sheetState = sheetState,
            containerColor = tokens.surface,
            contentColor = tokens.inkPrimary,
            scrimColor = tokens.scrim,
            shape = RoundedCornerShape(topStart = MaishaRadius.sheet, topEnd = MaishaRadius.sheet),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(tokens.hairline)
                )
            }
        ) {
            PersonDetailSheet(
                member = member,
                playerCountryCode = character.countryCode,
                playerMoney = character.stats.money,
                playerAge = character.age,
                isIncarcerated = character.criminalRecord.currentlyIncarcerated,
                isMarried = character.isMarried(),
                relationLabel = relationLabel(member),
                dateNightCost = dateNightCost,
                childHospitalCost = childCost,
                divorceSettlementCost = divorceCost,
                onInteraction = { type, giftTier -> onInteraction(member.id, type, giftTier) },
                onMakeExclusive = { onMakeExclusive(member.id) },
                onPropose = { onPropose(member.id) },
                onProposeWithPrenup = { onProposeWithPrenup(member.id) },
                onBreakUp = { onBreakUp(member.id) },
                onHaveChild = onHaveChild,
                onReconcileRivalry = onReconcileRivalry,
                onDismiss = onMemberDismiss
            )
        }
    }

    activeFeudToManage?.let { feud ->
        FeudManageDialog(
            feud = feud,
            countryCode = character.countryCode,
            onAction = { action ->
                activeFeudToManage = null
                onResolveFeudAction(feud.id, action)
            },
            onDismiss = { activeFeudToManage = null }
        )
    }

    activeAllianceToManage?.let { ally ->
        AllianceManageDialog(
            alliance = ally,
            onFavor = { favor ->
                activeAllianceToManage = null
                onCallInBenefactorFavor(ally.id, favor)
            },
            onDismiss = { activeAllianceToManage = null }
        )
    }

    uiState.selectedPet?.let { pet ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onPetDismiss,
            sheetState = sheetState,
            containerColor = tokens.surface,
            contentColor = tokens.inkPrimary,
            scrimColor = tokens.scrim,
            shape = RoundedCornerShape(topStart = MaishaRadius.sheet, topEnd = MaishaRadius.sheet),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(tokens.hairline)
                )
            }
        ) {
            PetDetailSheet(
                pet = pet,
                speciesLabel = petSpeciesLabel(pet.species),
                playerCountryCode = character.countryCode,
                playerMoney = character.stats.money,
                feedCost = feedCost,
                vetCost = vetCost,
                onCare = { action -> onPetCare(pet.id, action) },
                onDismiss = onPetDismiss
            )
        }
    }
}

@Composable
private fun FamilyPersonCard(
    member: Person,
    playerCountryCode: String,
    insideContainer: Boolean = false,
    onQuickAction: ((InteractionType) -> Unit)? = null,
    onClick: () -> Unit
) {
    key(member.id, member.relation, member.isMarried, member.relationshipLevel, member.interactedTypesThisYear, member.alive) {
        PersonCard(
            person = member,
            relationLabel = relationLabel(member),
            playerCountryCode = playerCountryCode,
            insideContainer = insideContainer,
            onQuickAction = onQuickAction,
            onClick = onClick
        )
    }
}

@Composable
private fun petSpeciesLabel(species: PetSpecies): String = when (species) {
    PetSpecies.DOG -> stringResource(R.string.pet_species_dog)
    PetSpecies.CAT -> stringResource(R.string.pet_species_cat)
    PetSpecies.BIRD -> stringResource(R.string.pet_species_bird)
    PetSpecies.FISH -> stringResource(R.string.pet_species_fish)
    PetSpecies.EXOTIC -> stringResource(R.string.pet_species_exotic)
}

@Composable
fun rememberFamilySnackbarHostState(): SnackbarHostState = remember { SnackbarHostState() }

@Composable
private fun relationLabel(member: Person): String = when (member.relation) {
    RelationType.MOTHER -> stringResource(R.string.relation_mother)
    RelationType.FATHER -> stringResource(R.string.relation_father)
    RelationType.SIBLING -> stringResource(R.string.relation_sibling)
    RelationType.SPOUSE -> if (member.isMarried) {
        stringResource(R.string.relation_spouse)
    } else {
        stringResource(R.string.relation_partner_dating)
    }
    RelationType.CHILD -> stringResource(R.string.relation_child)
    RelationType.GRANDCHILD -> stringResource(R.string.relation_grandchild)
    RelationType.FRIEND -> stringResource(R.string.relation_friend)
    RelationType.BEST_FRIEND -> stringResource(R.string.relation_best_friend)
    RelationType.ENEMY -> stringResource(R.string.relation_enemy)
}

/**
 * Social Ecosystem & Community Standing panel rendering Standing progress bar, Heritage tag,
 * plus dedicated next-step cards for Recurring Rivals, Mentors/Benefactors, Alliances, and Feuds.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialEcosystemPanel(
    state: SocialEcosystemState,
    rivals: List<Person>,
    mentors: List<Person>,
    onFeudActionClick: (FamilyFeud) -> Unit,
    onAllianceActionClick: (FamilyAlliance) -> Unit,
    onRivalActionClick: (Person) -> Unit,
    onMentorActionClick: (Person) -> Unit,
    onOpenAncestry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val standingTone = when (state.currentStandingTier) {
        CommunityStandingTier.PILLAR_OF_SOCIETY,
        CommunityStandingTier.WELL_RESPECTED -> Tone.POSITIVE
        CommunityStandingTier.DISTRUSTED,
        CommunityStandingTier.NOTORIOUS_PARIAH -> Tone.DANGER
        CommunityStandingTier.RESPECTABLE -> Tone.INFO
    }

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = Tone.INFO,
        hasLedge = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.ecosystem_panel_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                TagChip(
                    label = heritageLabel(state.familyHeritage),
                    tone = Tone.INFO
                )
            }

            StatBar(
                label = standingTierLabel(state.currentStandingTier),
                value = state.communityStandingScore,
                icon = AppIcons.Achievements,
                tone = standingTone
            )

            if (onOpenAncestry != null) {
                LedgeButton(
                    text = stringResource(R.string.ancestry_hall_open_btn),
                    onClick = onOpenAncestry,
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.SMALL,
                    tone = Tone.WARM,
                    leadingIcon = AppIcons.Timeline,
                    fillMaxWidth = true
                )
            }

            val hasDynamics = rivals.isNotEmpty() ||
                mentors.isNotEmpty() ||
                state.activeAlliances.isNotEmpty() ||
                state.activeFeuds.isNotEmpty()

            if (!hasDynamics) {
                Text(
                    text = stringResource(R.string.ecosystem_quiet_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            } else {
                rivals.forEach { rival ->
                    EcosystemDynamicRow(
                        title = "${stringResource(R.string.ecosystem_rival_title)} · ${rival.name}",
                        subtitle = stringResource(R.string.reactive_rival_desc),
                        statusLabel = "${rival.relationshipLevel}%",
                        tone = Tone.WARNING,
                        actionLabel = stringResource(R.string.ecosystem_rival_action),
                        onActionClick = { onRivalActionClick(rival) }
                    )
                }

                mentors.forEach { mentor ->
                    EcosystemDynamicRow(
                        title = "${stringResource(R.string.ecosystem_mentor_title)} · ${mentor.name}",
                        subtitle = stringResource(R.string.reactive_benefactor_desc),
                        statusLabel = "${mentor.relationshipLevel}%",
                        tone = Tone.INFO,
                        actionLabel = stringResource(R.string.ecosystem_mentor_action),
                        onActionClick = { onMentorActionClick(mentor) }
                    )
                }

                state.activeAlliances.forEach { ally ->
                    EcosystemDynamicRow(
                        title = ally.allyFamilyName,
                        subtitle = ally.pactReason.ifBlank {
                            stringResource(R.string.reactive_ally_desc, ally.allyFamilyName, ally.trustLevel)
                        },
                        statusLabel = stringResource(R.string.ecosystem_trust_fmt, ally.trustLevel),
                        tone = Tone.POSITIVE,
                        actionLabel = stringResource(R.string.ecosystem_alliance_action),
                        onActionClick = { onAllianceActionClick(ally) }
                    )
                }

                state.activeFeuds.forEach { feud ->
                    EcosystemDynamicRow(
                        title = feud.rivalFamilyName,
                        subtitle = feud.originReason.ifBlank {
                            stringResource(R.string.reactive_feud_desc, feud.rivalFamilyName, feud.intensity)
                        },
                        statusLabel = stringResource(R.string.ecosystem_intensity_fmt, feud.intensity),
                        tone = Tone.DANGER,
                        actionLabel = stringResource(R.string.ecosystem_feud_action),
                        onActionClick = { onFeudActionClick(feud) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EcosystemDynamicRow(
    title: String,
    subtitle: String,
    statusLabel: String,
    tone: Tone,
    actionLabel: String,
    onActionClick: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(tone)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.surface)
            .border(BorderStroke(1.dp, toneColors.border), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            StatusPill(label = statusLabel, tone = tone)
        }

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        LedgeButton(
            text = actionLabel,
            onClick = onActionClick,
            variant = LedgeButtonVariant.PRIMARY,
            size = LedgeButtonSize.SMALL,
            tone = tone,
            fillMaxWidth = true
        )
    }
}

/** Backwards-compatible wrapper for callers of [CommunityStandingCard]. */
@Composable
fun CommunityStandingCard(
    state: SocialEcosystemState,
    countryCode: String,
    onFeudClick: (FamilyFeud) -> Unit,
    onAllianceClick: (FamilyAlliance) -> Unit,
    modifier: Modifier = Modifier
) {
    SocialEcosystemPanel(
        state = state,
        rivals = emptyList(),
        mentors = emptyList(),
        onFeudActionClick = onFeudClick,
        onAllianceActionClick = onAllianceClick,
        onRivalActionClick = {},
        onMentorActionClick = {},
        modifier = modifier
    )
}

@Composable
private fun standingTierLabel(tier: CommunityStandingTier): String = when (tier) {
    CommunityStandingTier.PILLAR_OF_SOCIETY -> stringResource(R.string.standing_pillar_of_society)
    CommunityStandingTier.WELL_RESPECTED -> stringResource(R.string.standing_well_respected)
    CommunityStandingTier.RESPECTABLE -> stringResource(R.string.standing_respectable)
    CommunityStandingTier.DISTRUSTED -> stringResource(R.string.standing_distrusted)
    CommunityStandingTier.NOTORIOUS_PARIAH -> stringResource(R.string.standing_notorious_pariah)
}

@Composable
private fun heritageLabel(tag: FamilyHeritageTag): String = when (tag) {
    FamilyHeritageTag.HUMBLE_ROOTS -> stringResource(R.string.heritage_humble_roots)
    FamilyHeritageTag.HONORED_PHILANTHROPISTS -> stringResource(R.string.heritage_honored_philanthropists)
    FamilyHeritageTag.PROSPEROUS_DYNASTY -> stringResource(R.string.heritage_prosperous_dynasty)
    FamilyHeritageTag.SCANDAL_TAINTED -> stringResource(R.string.heritage_scandal_tainted)
    FamilyHeritageTag.RUTHLESS_MOGULS -> stringResource(R.string.heritage_ruthless_moguls)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeudManageDialog(
    feud: FamilyFeud,
    countryCode: String,
    onAction: (FeudAction) -> Unit,
    onDismiss: () -> Unit
) {
    val oliveBranchCost = EconomyScaler.scaleAmount(1_500, countryCode)
    val legalFee = EconomyScaler.scaleAmount(3_000, countryCode)

    SheetScaffold(
        title = feud.rivalFamilyName,
        subtitle = stringResource(R.string.reactive_feud_desc, feud.rivalFamilyName, feud.intensity),
        leadingIcon = AppIcons.UnderworldHeat,
        tone = Tone.DANGER,
        context = com.maisha.game.ui.theme.MaishaContext.CRIME,
        onDismiss = onDismiss
    ) {
        if (feud.originReason.isNotBlank()) {
            InlineBanner(
                message = feud.originReason,
                severity = BannerSeverity.WARNING
            )
        }

        LedgeButton(
            text = stringResource(R.string.btn_feud_olive_branch, formatMoney(oliveBranchCost, countryCode)),
            onClick = { onAction(FeudAction.OFFER_OLIVE_BRANCH) },
            variant = LedgeButtonVariant.PRIMARY,
            size = LedgeButtonSize.MEDIUM,
            tone = Tone.POSITIVE,
            fillMaxWidth = true
        )

        LedgeButton(
            text = stringResource(R.string.btn_feud_escalate),
            onClick = { onAction(FeudAction.ESCALATE_FEUD) },
            variant = LedgeButtonVariant.DANGER,
            size = LedgeButtonSize.MEDIUM,
            fillMaxWidth = true
        )

        LedgeButton(
            text = stringResource(R.string.btn_feud_legal, formatMoney(legalFee, countryCode)),
            onClick = { onAction(FeudAction.LEGAL_INJUNCTION) },
            variant = LedgeButtonVariant.SECONDARY,
            size = LedgeButtonSize.MEDIUM,
            tone = Tone.INFO,
            fillMaxWidth = true
        )

        LedgeButton(
            text = stringResource(R.string.btn_cancel),
            onClick = onDismiss,
            variant = LedgeButtonVariant.GHOST,
            size = LedgeButtonSize.SMALL,
            fillMaxWidth = true
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllianceManageDialog(
    alliance: FamilyAlliance,
    onFavor: (BenefactorFavorType) -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffold(
        title = alliance.allyFamilyName,
        subtitle = stringResource(R.string.reactive_ally_desc, alliance.allyFamilyName, alliance.trustLevel),
        leadingIcon = AppIcons.Philanthropy,
        tone = Tone.POSITIVE,
        context = com.maisha.game.ui.theme.MaishaContext.FAMILY,
        onDismiss = onDismiss
    ) {
        if (alliance.pactReason.isNotBlank()) {
            InlineBanner(
                message = alliance.pactReason,
                severity = BannerSeverity.SUCCESS
            )
        }

        LedgeButton(
            text = stringResource(R.string.btn_benefactor_career),
            onClick = { onFavor(BenefactorFavorType.CAREER_RECOMMENDATION) },
            variant = LedgeButtonVariant.PRIMARY,
            size = LedgeButtonSize.MEDIUM,
            tone = Tone.INFO,
            fillMaxWidth = true
        )

        LedgeButton(
            text = stringResource(R.string.btn_benefactor_financial),
            onClick = { onFavor(BenefactorFavorType.FINANCIAL_BACKING) },
            variant = LedgeButtonVariant.PRIMARY,
            size = LedgeButtonSize.MEDIUM,
            tone = Tone.POSITIVE,
            fillMaxWidth = true
        )

        LedgeButton(
            text = stringResource(R.string.btn_benefactor_defense),
            onClick = { onFavor(BenefactorFavorType.COMMUNITY_DEFENSE) },
            variant = LedgeButtonVariant.PRIMARY,
            size = LedgeButtonSize.MEDIUM,
            tone = Tone.BRAND,
            fillMaxWidth = true
        )

        LedgeButton(
            text = stringResource(R.string.btn_cancel),
            onClick = onDismiss,
            variant = LedgeButtonVariant.GHOST,
            size = LedgeButtonSize.SMALL,
            fillMaxWidth = true
        )
    }
}
