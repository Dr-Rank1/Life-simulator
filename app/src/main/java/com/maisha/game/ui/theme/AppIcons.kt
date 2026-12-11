// app/src/main/java/com/maisha/game/ui/theme/AppIcons.kt (new)
package com.maisha.game.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.maisha.game.data.model.AchievementCategory
import com.maisha.game.data.model.CrimeType
import com.maisha.game.domain.InteractionType
import com.maisha.game.ui.components.MainTab
import com.maisha.game.ui.components.StatType

/** Semantic vector categories for Actions tab hubs and sub-sheets. */
enum class ActionCategoryIcon {
    CHILDHOOD,
    MIND_BODY,
    DOCTOR_HEALTH,
    SIDE_HUSTLES,
    SKILLS_MASTERY,
    LOVE_FAMILY,
    RELOCATION,
    DRIVING,
    PHILANTHROPY,
    BUCKET_GOALS,
    COMMUTE,
    CRIME,
    DOUBLE_LIFE,
    PRISON
}

/** Semantic vector categories for Career & School tab hubs. */
enum class CareerCategoryIcon {
    EARLY_CHILDHOOD,
    SCHOOL,
    CLASSMATES,
    CLUBS,
    UNIVERSITY,
    TRADE_SCHOOL,
    LICENSES,
    JOBS,
    WORKPLACE,
    BUSINESS,
    POLITICS,
    MILITARY,
    FAME,
    RETIREMENT
}

/** Semantic vector categories for Assets & Finance tab hubs. */
enum class AssetCategoryIcon {
    OVERVIEW,
    BANKING_SAVINGS,
    MARKETS,
    CREDIT_DEBT,
    REAL_ESTATE,
    VEHICLES,
    WATERCRAFT,
    AIRCRAFT,
    HEIRLOOMS,
    ESTATE_WILL,
    LIVING_STANDARD,
    REMITTANCE,
    VAULT_STORE
}

/**
 * Maisha custom icon set — theme-aligned line art for stats, tabs, and actions.
 *
 * Icon-to-concept mapping (for commissioning final art):
 * - Stats: health=heart, happiness=sun, smarts=book, looks=sparkle, money=coin
 * - Achievement categories: career=briefcase, education=cap, family=house+heart,
 *   wealth=coin-stack, longevity=hourglass, mischief=mask
 * - Bottom nav: life=path, family=people, career=briefcase, assets=chest, actions=bolt
 * - Actions: crime=mask/wallet, health=cross, clinic=hospital cross
 * - Interactions: spend-time=clock, gift=box, travel=plane, etc.
 */
object AppIcons {

    // —— Stats ——
    val Health: ImageVector = icon("Health") {
        moveTo(12f, 20f)
        curveToRelative(-3.5f, -2.5f, -6f, -5f, -6f, -8.5f)
        curveTo(6f, 8f, 8.5f, 6f, 12f, 9f)
        curveToRelative(3.5f, -3f, 6f, -1f, 6f, 2.5f)
        curveTo(18f, 15f, 15.5f, 17.5f, 12f, 20f)
        close()
    }

    val Happiness: ImageVector = strokeIcon("Happiness") {
        // Radiant sun motif: crisp circle + 8 rays (no smiley face)
        moveTo(12f, 8f)
        arcTo(4f, 4f, 0f, true, true, 12f, 16f)
        arcTo(4f, 4f, 0f, true, true, 12f, 8f)
        close()
        moveTo(12f, 2.5f)
        lineTo(12f, 4.5f)
        moveTo(12f, 19.5f)
        lineTo(12f, 21.5f)
        moveTo(2.5f, 12f)
        lineTo(4.5f, 12f)
        moveTo(19.5f, 12f)
        lineTo(21.5f, 12f)
        moveTo(5.3f, 5.3f)
        lineTo(6.8f, 6.8f)
        moveTo(17.2f, 17.2f)
        lineTo(18.7f, 18.7f)
        moveTo(18.7f, 5.3f)
        lineTo(17.2f, 6.8f)
        moveTo(6.8f, 17.2f)
        lineTo(5.3f, 18.7f)
    }

    val Smarts: ImageVector = strokeIcon("Smarts") {
        moveTo(5.5f, 4f)
        lineTo(18.5f, 4f)
        lineTo(18.5f, 20f)
        lineTo(5.5f, 20f)
        close()
        moveTo(8.5f, 8f)
        lineTo(15.5f, 8f)
        moveTo(8.5f, 12f)
        lineTo(15.5f, 12f)
        moveTo(8.5f, 16f)
        lineTo(13f, 16f)
    }

    val Looks: ImageVector = icon("Looks") {
        moveTo(12f, 2f)
        lineTo(14.5f, 9f)
        lineTo(22f, 9f)
        lineTo(16f, 13.5f)
        lineTo(18.5f, 20.5f)
        lineTo(12f, 16f)
        lineTo(5.5f, 20.5f)
        lineTo(8f, 13.5f)
        lineTo(2f, 9f)
        lineTo(9.5f, 9f)
        close()
    }

    val Money: ImageVector = strokeIcon("Money") {
        moveTo(12f, 3f)
        arcTo(9f, 9f, 0f, true, true, 12f, 21f)
        arcTo(9f, 9f, 0f, true, true, 12f, 3f)
        close()
        moveTo(12f, 7f)
        lineTo(12f, 17f)
        moveTo(9.5f, 9.5f)
        curveTo(9.5f, 8.5f, 10.5f, 8f, 12f, 8f)
        curveTo(13.5f, 8f, 14.5f, 8.5f, 14.5f, 9.5f)
        curveTo(14.5f, 10.5f, 13.5f, 11f, 12f, 11f)
        curveTo(10.5f, 11f, 9.5f, 11.5f, 9.5f, 12.5f)
        curveTo(9.5f, 13.5f, 10.5f, 14f, 12f, 14f)
        curveTo(13.5f, 14f, 14.5f, 13.5f, 14.5f, 12.5f)
    }

    val Relationship: ImageVector = icon("Relationship") {
        moveTo(12f, 20f)
        curveToRelative(-2.5f, -1.8f, -5f, -4f, -5f, -6.5f)
        curveTo(7f, 10f, 9f, 8f, 12f, 10.5f)
        curveToRelative(3f, -2.5f, 5f, -0.5f, 5f, 3.5f)
        curveTo(17f, 16f, 14.5f, 18.2f, 12f, 20f)
        close()
        moveTo(5f, 11f)
        curveToRelative(-1.5f, -1f, -2.5f, -2.5f, -2.5f, -4f)
        curveTo(2.5f, 5f, 4f, 4f, 5.5f, 5.5f)
        curveTo(7f, 4f, 8.5f, 5f, 8.5f, 7f)
        curveTo(8.5f, 8.5f, 7.5f, 10f, 5f, 11f)
        close()
    }

    val Condition: ImageVector = icon("Condition") {
        moveTo(14.7f, 6.3f)
        lineTo(17.7f, 3.3f)
        lineTo(20.7f, 6.3f)
        lineTo(17.7f, 9.3f)
        close()
        moveTo(3f, 17f)
        lineTo(13f, 7f)
        lineTo(16f, 10f)
        lineTo(6f, 20f)
        lineTo(3f, 20f)
        close()
    }

    val Performance: ImageVector = icon("Performance") {
        moveTo(12f, 2f)
        lineTo(15f, 9f)
        lineTo(22f, 9.5f)
        lineTo(17f, 14.5f)
        lineTo(18.5f, 21.5f)
        lineTo(12f, 18f)
        lineTo(5.5f, 21.5f)
        lineTo(7f, 14.5f)
        lineTo(2f, 9.5f)
        lineTo(9f, 9f)
        close()
    }

    // —— Achievement categories ——
    val Career: ImageVector = strokeIcon("Career") {
        moveTo(4f, 8f)
        lineTo(20f, 8f)
        lineTo(20f, 19f)
        lineTo(4f, 19f)
        close()
        moveTo(8f, 8f)
        lineTo(8f, 6f)
        curveTo(8f, 5f, 9f, 4f, 10f, 4f)
        lineTo(14f, 4f)
        curveTo(15f, 4f, 16f, 5f, 16f, 6f)
        lineTo(16f, 8f)
    }

    val Education: ImageVector = strokeIcon("Education") {
        moveTo(2f, 8f)
        lineTo(12f, 3f)
        lineTo(22f, 8f)
        lineTo(12f, 13f)
        close()
        moveTo(5f, 10f)
        lineTo(5f, 16f)
        curveTo(8f, 18f, 16f, 18f, 19f, 16f)
        lineTo(19f, 10f)
    }

    val Family: ImageVector = strokeIcon("Family") {
        moveTo(9f, 7f)
        arcTo(2.5f, 2.5f, 0f, true, true, 9f, 12f)
        arcTo(2.5f, 2.5f, 0f, true, true, 9f, 7f)
        close()
        moveTo(16.5f, 8f)
        arcTo(2f, 2f, 0f, true, true, 16.5f, 12f)
        arcTo(2f, 2f, 0f, true, true, 16.5f, 8f)
        close()
        moveTo(4f, 19f)
        curveTo(4f, 16f, 6.2f, 14.5f, 9f, 14.5f)
        curveTo(11.8f, 14.5f, 14f, 16f, 14f, 19f)
        moveTo(14.5f, 15f)
        curveTo(16.8f, 15f, 19.5f, 16.2f, 20f, 19f)
    }

    val Wealth: ImageVector = icon("Wealth") {
        moveTo(6f, 14f)
        lineTo(18f, 14f)
        lineTo(18f, 18f)
        lineTo(6f, 18f)
        close()
        moveTo(7f, 11f)
        lineTo(17f, 11f)
        lineTo(17f, 14f)
        lineTo(7f, 14f)
        close()
        moveTo(8f, 8f)
        lineTo(16f, 8f)
        lineTo(16f, 11f)
        lineTo(8f, 11f)
        close()
    }

    val Longevity: ImageVector = icon("Longevity") {
        moveTo(8f, 4f)
        lineTo(16f, 4f)
        lineTo(12f, 10f)
        close()
        moveTo(8f, 20f)
        lineTo(16f, 20f)
        lineTo(12f, 14f)
        close()
        moveTo(10f, 11f)
        lineTo(14f, 11f)
        lineTo(14f, 13f)
        lineTo(10f, 13f)
        close()
    }

    val Mischief: ImageVector = strokeIcon("Mischief") {
        // Sharp spark/diamond trickster emblem (no mask face)
        moveTo(12f, 2.5f)
        lineTo(14.5f, 9.5f)
        lineTo(21.5f, 12f)
        lineTo(14.5f, 14.5f)
        lineTo(12f, 21.5f)
        lineTo(9.5f, 14.5f)
        lineTo(2.5f, 12f)
        lineTo(9.5f, 9.5f)
        close()
        moveTo(17.5f, 4f)
        lineTo(19f, 6f)
        moveTo(5f, 18f)
        lineTo(6.5f, 20f)
    }

    val Achievements: ImageVector = strokeIcon("Achievements") {
        moveTo(7f, 4f)
        lineTo(17f, 4f)
        lineTo(19f, 10f)
        lineTo(12f, 21f)
        lineTo(5f, 10f)
        close()
        moveTo(12f, 10f)
        lineTo(12f, 14f)
    }

    // —— Bottom nav ——
    val NavLife: ImageVector = strokeIcon("NavLife") {
        moveTo(3f, 13f)
        lineTo(7f, 13f)
        lineTo(9.5f, 7f)
        lineTo(13.5f, 17f)
        lineTo(16.5f, 11f)
        lineTo(21f, 11f)
    }

    val NavFamily: ImageVector = strokeIcon("NavFamily") {
        moveTo(9f, 7f)
        arcTo(2.5f, 2.5f, 0f, true, true, 9f, 12f)
        arcTo(2.5f, 2.5f, 0f, true, true, 9f, 7f)
        close()
        moveTo(16.5f, 8f)
        arcTo(2f, 2f, 0f, true, true, 16.5f, 12f)
        arcTo(2f, 2f, 0f, true, true, 16.5f, 8f)
        close()
        moveTo(4f, 19f)
        curveTo(4f, 16f, 6.2f, 14.5f, 9f, 14.5f)
        curveTo(11.8f, 14.5f, 14f, 16f, 14f, 19f)
        moveTo(14.5f, 15f)
        curveTo(16.8f, 15f, 19.5f, 16.2f, 20f, 19f)
    }

    val NavCareer: ImageVector = Career

    val NavAssets: ImageVector = strokeIcon("NavAssets") {
        moveTo(3f, 7f)
        lineTo(19f, 7f)
        curveTo(20.1f, 7f, 21f, 7.9f, 21f, 9f)
        lineTo(21f, 18f)
        curveTo(21f, 19.1f, 20.1f, 20f, 19f, 20f)
        lineTo(5f, 20f)
        curveTo(3.9f, 20f, 3f, 19.1f, 3f, 18f)
        close()
        moveTo(3f, 11f)
        lineTo(21f, 11f)
        moveTo(15f, 15.5f)
        lineTo(18f, 15.5f)
    }

    val NavActions: ImageVector = icon("NavActions") {
        moveTo(13f, 2f)
        lineTo(11f, 12f)
        lineTo(21f, 12f)
        lineTo(6f, 22f)
        lineTo(8f, 14f)
        lineTo(2f, 14f)
        close()
    }

    val Lock: ImageVector = icon("Lock") {
        moveTo(18f, 8f)
        lineTo(17f, 8f)
        lineTo(17f, 6f)
        curveTo(17f, 3.8f, 15.2f, 2f, 12f, 2f)
        curveTo(8.8f, 2f, 7f, 3.8f, 7f, 6f)
        lineTo(7f, 8f)
        lineTo(6f, 8f)
        curveTo(4.9f, 8f, 4f, 8.9f, 4f, 10f)
        lineTo(4f, 20f)
        curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
        lineTo(18f, 22f)
        curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
        lineTo(20f, 10f)
        curveTo(20f, 8.9f, 19.1f, 8f, 18f, 8f)
        close()
        moveTo(9f, 6f)
        curveTo(9f, 4.9f, 10.3f, 4f, 12f, 4f)
        curveTo(13.7f, 4f, 15f, 4.9f, 15f, 6f)
        lineTo(15f, 8f)
        lineTo(9f, 8f)
        close()
    }

    val QuestionMark: ImageVector = strokeIcon("QuestionMark", strokeWidth = 2.1f) {
        moveTo(9.2f, 9f)
        curveTo(9.5f, 6.8f, 11.1f, 5.5f, 12.3f, 5.5f)
        curveTo(14.3f, 5.5f, 15.6f, 6.9f, 15.6f, 8.7f)
        curveTo(15.6f, 10.6f, 13.8f, 11.4f, 12.6f, 12.2f)
        curveTo(12.1f, 12.5f, 12f, 13.1f, 12f, 14.4f)
        moveTo(12f, 18.2f)
        lineTo(12.01f, 18.25f)
    }

    // —— Actions / crime / health ——
    val CrimePickpocket: ImageVector = strokeIcon("CrimePickpocket") {
        moveTo(4f, 8f)
        lineTo(20f, 8f)
        lineTo(20f, 16f)
        lineTo(4f, 16f)
        close()
        moveTo(6f, 11f)
        lineTo(18f, 11f)
    }

    val CrimeShoplift: ImageVector = strokeIcon("CrimeShoplift") {
        moveTo(6f, 6f)
        lineTo(18f, 6f)
        lineTo(20f, 20f)
        lineTo(4f, 20f)
        close()
        moveTo(9f, 10f)
        lineTo(15f, 10f)
    }

    val CrimeFraud: ImageVector = strokeIcon("CrimeFraud") {
        moveTo(3f, 10f)
        lineTo(21f, 10f)
        lineTo(21f, 19f)
        lineTo(3f, 19f)
        close()
        moveTo(6f, 10f)
        lineTo(6f, 6f)
        lineTo(18f, 6f)
        lineTo(18f, 10f)
        moveTo(12f, 13f)
        arcTo(2f, 2f, 0f, true, true, 12f, 17f)
        arcTo(2f, 2f, 0f, true, true, 12f, 13f)
    }

    val HealthClinic: ImageVector = icon("HealthClinic") {
        moveTo(6f, 4f)
        lineTo(18f, 4f)
        lineTo(18f, 20f)
        lineTo(6f, 20f)
        close()
        moveTo(11f, 9f)
        lineTo(13f, 9f)
        lineTo(13f, 15f)
        lineTo(11f, 15f)
        close()
        moveTo(9f, 11f)
        lineTo(15f, 11f)
        lineTo(15f, 13f)
        lineTo(9f, 13f)
        close()
    }

    val HealthHospital: ImageVector = icon("HealthHospital") {
        moveTo(3f, 9f)
        lineTo(21f, 9f)
        lineTo(21f, 20f)
        lineTo(3f, 20f)
        close()
        moveTo(7f, 9f)
        lineTo(7f, 5f)
        lineTo(17f, 5f)
        lineTo(17f, 9f)
        moveTo(11f, 12f)
        lineTo(13f, 12f)
        lineTo(13f, 17f)
        lineTo(11f, 17f)
        close()
    }

    val Peaceful: ImageVector = strokeIcon("Peaceful") {
        moveTo(12f, 3f)
        arcTo(9f, 9f, 0f, true, true, 12f, 21f)
        arcTo(9f, 9f, 0f, true, true, 12f, 3f)
        close()
        moveTo(7f, 12f)
        lineTo(10.5f, 15.5f)
        lineTo(17f, 9f)
    }

    val AssetsEmpty: ImageVector = NavAssets

    // —— Interactions ——
    val SpendTime: ImageVector = strokeIcon("SpendTime") {
        moveTo(12f, 3f)
        arcTo(9f, 9f, 0f, true, true, 12f, 21f)
        arcTo(9f, 9f, 0f, true, true, 12f, 3f)
        close()
        moveTo(12f, 7f)
        lineTo(12f, 12f)
        lineTo(16f, 14f)
    }

    val Gift: ImageVector = strokeIcon("Gift") {
        moveTo(4f, 10f)
        lineTo(20f, 10f)
        lineTo(20f, 19f)
        lineTo(4f, 19f)
        close()
        moveTo(12f, 5f)
        lineTo(12f, 10f)
        moveTo(8f, 7f)
        curveTo(8f, 5f, 10f, 4f, 12f, 6f)
        curveTo(14f, 4f, 16f, 5f, 16f, 7f)
    }

    val Travel: ImageVector = icon("Travel") {
        moveTo(3f, 12f)
        lineTo(21f, 12f)
        lineTo(18f, 8f)
        lineTo(21f, 4f)
        lineTo(3f, 4f)
        lineTo(6f, 8f)
        close()
    }

    val Compliment: ImageVector = icon("Compliment") {
        moveTo(12f, 20f)
        curveToRelative(-3f, -2f, -6f, -4.5f, -6f, -7.5f)
        curveTo(6f, 9f, 9f, 7f, 12f, 10f)
        curveToRelative(3f, -3f, 6f, -1f, 6f, 2.5f)
        curveTo(18f, 15.5f, 15f, 18f, 12f, 20f)
        close()
    }

    val Argue: ImageVector = strokeIcon("Argue") {
        moveTo(4f, 4f)
        lineTo(10f, 12f)
        lineTo(4f, 20f)
        moveTo(20f, 4f)
        lineTo(14f, 12f)
        lineTo(20f, 20f)
    }

    val AskMoney: ImageVector = Money

    val Advice: ImageVector = Smarts

    val Prank: ImageVector = Mischief

    val SetUpDate: ImageVector = Relationship

    val Insult: ImageVector = strokeIcon("Insult") {
        // Slashed speech bubble motif (no angry face)
        moveTo(4f, 5f)
        lineTo(20f, 5f)
        lineTo(20f, 16f)
        lineTo(10f, 16f)
        lineTo(5.5f, 20f)
        lineTo(5.5f, 16f)
        lineTo(4f, 16f)
        close()
        moveTo(9f, 8.5f)
        lineTo(15f, 12.5f)
        moveTo(15f, 8.5f)
        lineTo(9f, 12.5f)
    }

    val Dice: ImageVector = strokeIcon("Dice") {
        moveTo(5f, 3f)
        lineTo(19f, 3f)
        curveTo(20.1f, 3f, 21f, 3.9f, 21f, 5f)
        lineTo(21f, 19f)
        curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
        lineTo(5f, 21f)
        curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
        lineTo(3f, 5f)
        curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
        close()
        // Center pip
        moveTo(12f, 12f)
        lineTo(12.05f, 12f)
        // Corner pips
        moveTo(7.5f, 7.5f)
        lineTo(7.55f, 7.5f)
        moveTo(16.5f, 16.5f)
        lineTo(16.55f, 16.5f)
        moveTo(16.5f, 7.5f)
        lineTo(16.55f, 7.5f)
        moveTo(7.5f, 16.5f)
        lineTo(7.55f, 16.5f)
    }

    val Male: ImageVector = strokeIcon("Male") {
        moveTo(17.5f, 3f)
        lineTo(21f, 3f)
        lineTo(21f, 6.5f)
        moveTo(20.5f, 3.5f)
        lineTo(14.5f, 9.5f)
        moveTo(11f, 7f)
        arcTo(6f, 6f, 0f, true, false, 11f, 19f)
        arcTo(6f, 6f, 0f, true, false, 11f, 7f)
        close()
    }

    val Female: ImageVector = strokeIcon("Female") {
        moveTo(12f, 4f)
        arcTo(6f, 6f, 0f, true, false, 12f, 16f)
        arcTo(6f, 6f, 0f, true, false, 12f, 4f)
        close()
        moveTo(12f, 16f)
        lineTo(12f, 22f)
        moveTo(9f, 19f)
        lineTo(15f, 19f)
    }

    val Tombstone: ImageVector = strokeIcon("Tombstone") {
        moveTo(4f, 21f)
        lineTo(20f, 21f)
        lineTo(20f, 19f)
        lineTo(18f, 19f)
        lineTo(18f, 10f)
        curveTo(18f, 6.7f, 15.3f, 4f, 12f, 4f)
        curveTo(8.7f, 4f, 6f, 6.7f, 6f, 10f)
        lineTo(6f, 19f)
        lineTo(4f, 19f)
        close()
        // Memorial Cross in center
        moveTo(12f, 8f)
        lineTo(12f, 15f)
        moveTo(10f, 10.5f)
        lineTo(14f, 10.5f)
    }

    val HeirCrown: ImageVector = icon("HeirCrown") {
        moveTo(3f, 18f)
        lineTo(21f, 18f)
        lineTo(21f, 20f)
        lineTo(3f, 20f)
        close()
        moveTo(4f, 16f)
        lineTo(6f, 8f)
        lineTo(10f, 12f)
        lineTo(12f, 6f)
        lineTo(14f, 12f)
        lineTo(18f, 8f)
        lineTo(20f, 16f)
        close()
    }

    val Exam: ImageVector = strokeIcon("Exam") {
        moveTo(6f, 3f)
        lineTo(18f, 3f)
        curveTo(19.1f, 3f, 20f, 3.9f, 20f, 5f)
        lineTo(20f, 19f)
        curveTo(20f, 20.1f, 19.1f, 21f, 18f, 21f)
        lineTo(6f, 21f)
        curveTo(4.9f, 21f, 4f, 20.1f, 4f, 19f)
        lineTo(4f, 5f)
        curveTo(4f, 3.9f, 4.9f, 3f, 6f, 3f)
        close()
        moveTo(8f, 7f)
        lineTo(16f, 7f)
        moveTo(8f, 11f)
        lineTo(16f, 11f)
        moveTo(8f, 15f)
        lineTo(13f, 15f)
    }

    val Transport: ImageVector = icon("Transport") {
        moveTo(6f, 4f)
        lineTo(18f, 4f)
        curveTo(19.1f, 4f, 20f, 4.9f, 20f, 6f)
        lineTo(20f, 16f)
        lineTo(18f, 16f)
        lineTo(18f, 19f)
        lineTo(16f, 19f)
        lineTo(16f, 16f)
        lineTo(8f, 16f)
        lineTo(8f, 19f)
        lineTo(6f, 19f)
        lineTo(6f, 16f)
        lineTo(4f, 16f)
        lineTo(4f, 6f)
        curveTo(4f, 4.9f, 4.9f, 4f, 6f, 4f)
        close()
        moveTo(6f, 7f)
        lineTo(18f, 7f)
        lineTo(18f, 12f)
        lineTo(6f, 12f)
        close()
    }

    val Rocket: ImageVector = icon("Rocket") {
        moveTo(12f, 2.5f)
        curveTo(9f, 4.5f, 7f, 8f, 7f, 13f)
        lineTo(5f, 15f)
        lineTo(7f, 16f)
        lineTo(7f, 18f)
        lineTo(9f, 18f)
        lineTo(9.5f, 16f)
        lineTo(14.5f, 16f)
        lineTo(15f, 18f)
        lineTo(17f, 18f)
        lineTo(17f, 16f)
        lineTo(19f, 15f)
        lineTo(17f, 13f)
        curveTo(17f, 8f, 15f, 4.5f, 12f, 2.5f)
        close()
        moveTo(12f, 8f)
        arcTo(1.5f, 1.5f, 0f, true, true, 12f, 11f)
        arcTo(1.5f, 1.5f, 0f, true, true, 12f, 8f)
    }

    val Megaphone: ImageVector = strokeIcon("Megaphone") {
        moveTo(4f, 9f)
        lineTo(10f, 9f)
        lineTo(16f, 5f)
        lineTo(16f, 19f)
        lineTo(10f, 15f)
        lineTo(4f, 15f)
        close()
        moveTo(6f, 15f)
        lineTo(6f, 19f)
        lineTo(8f, 19f)
        lineTo(8f, 15f)
        moveTo(18f, 9.5f)
        curveTo(19.2f, 10.5f, 19.2f, 13.5f, 18f, 14.5f)
    }

    val VoteBallot: ImageVector = strokeIcon("VoteBallot") {
        moveTo(4f, 8f)
        lineTo(20f, 8f)
        lineTo(20f, 20f)
        lineTo(4f, 20f)
        close()
        moveTo(7f, 4f)
        lineTo(17f, 4f)
        lineTo(17f, 8f)
        lineTo(7f, 8f)
        close()
        moveTo(9f, 14f)
        lineTo(11f, 16f)
        lineTo(15f, 12f)
    }

    val GovernmentSeal: ImageVector = icon("GovernmentSeal") {
        moveTo(12f, 2f)
        lineTo(21f, 6f)
        lineTo(21f, 11f)
        curveTo(21f, 16.5f, 17f, 21.2f, 12f, 22.5f)
        curveTo(7f, 21.2f, 3f, 16.5f, 3f, 11f)
        lineTo(3f, 6f)
        close()
        moveTo(12f, 7f)
        lineTo(16f, 12f)
        lineTo(8f, 12f)
        close()
        moveTo(9f, 13f)
        lineTo(9f, 17f)
        lineTo(11f, 17f)
        lineTo(11f, 13f)
        close()
        moveTo(13f, 13f)
        lineTo(13f, 17f)
        lineTo(15f, 17f)
        lineTo(15f, 13f)
        close()
    }

    val BrandSponsor: ImageVector = icon("BrandSponsor") {
        moveTo(12f, 2f)
        lineTo(15f, 8f)
        lineTo(21.5f, 9f)
        lineTo(16.5f, 14f)
        lineTo(18f, 20.5f)
        lineTo(12f, 17.5f)
        lineTo(6f, 20.5f)
        lineTo(7.5f, 14f)
        lineTo(2.5f, 9f)
        lineTo(9f, 8f)
        close()
    }

    val CreatorCollab: ImageVector = icon("CreatorCollab") {
        moveTo(9f, 11f)
        arcTo(4f, 4f, 0f, true, true, 9f, 3f)
        arcTo(4f, 4f, 0f, true, true, 9f, 11f)
        close()
        moveTo(16f, 9f)
        arcTo(3f, 3f, 0f, true, true, 16f, 3f)
        arcTo(3f, 3f, 0f, true, true, 16f, 9f)
        close()
        moveTo(2f, 20f)
        curveTo(2f, 16.5f, 5.5f, 14.5f, 9f, 14.5f)
        curveTo(12.5f, 14.5f, 16f, 16.5f, 16f, 20f)
        close()
        moveTo(16.5f, 16f)
        curveTo(18.5f, 16.5f, 21f, 17.8f, 21f, 20f)
    }

    val DigitalDetox: ImageVector = icon("DigitalDetox") {
        moveTo(12f, 3f)
        curveTo(7f, 3f, 3f, 7f, 3f, 12f)
        curveTo(3f, 17f, 7f, 21f, 12f, 21f)
        curveTo(17f, 21f, 21f, 17f, 21f, 12f)
        curveTo(21f, 7f, 17f, 3f, 12f, 3f)
        close()
        moveTo(12f, 6f)
        curveTo(13.5f, 8.5f, 15f, 11f, 15f, 13f)
        curveTo(15f, 15f, 13.5f, 16.5f, 12f, 16.5f)
        curveTo(10.5f, 16.5f, 9f, 15f, 9f, 13f)
        curveTo(9f, 11f, 10.5f, 8.5f, 12f, 6f)
        close()
    }

    val CourtGavel: ImageVector = icon("CourtGavel") {
        // Sound block base
        moveTo(3f, 19f)
        lineTo(21f, 19f)
        lineTo(21f, 21f)
        lineTo(3f, 21f)
        close()
        // Gavel head
        moveTo(12f, 3.5f)
        lineTo(18.5f, 10f)
        lineTo(16f, 12.5f)
        lineTo(9.5f, 6f)
        close()
        // Gavel handle
        moveTo(11.5f, 10.5f)
        lineTo(4.5f, 17.5f)
        lineTo(6f, 19f)
        lineTo(13f, 12f)
        close()
    }

    val PrisonBars: ImageVector = icon("PrisonBars") {
        // Outer cell frame
        moveTo(3f, 3f)
        lineTo(21f, 3f)
        lineTo(21f, 5f)
        lineTo(3f, 5f)
        close()
        moveTo(3f, 19f)
        lineTo(21f, 19f)
        lineTo(21f, 21f)
        lineTo(3f, 21f)
        close()
        // Vertical bars
        moveTo(5f, 5f)
        lineTo(7f, 5f)
        lineTo(7f, 19f)
        lineTo(5f, 19f)
        close()
        moveTo(10f, 5f)
        lineTo(12f, 5f)
        lineTo(12f, 19f)
        lineTo(10f, 19f)
        close()
        moveTo(15f, 5f)
        lineTo(17f, 5f)
        lineTo(17f, 19f)
        lineTo(15f, 19f)
        close()
    }

    val Handcuffs: ImageVector = icon("Handcuffs") {
        // Left cuff
        moveTo(7f, 6f)
        arcTo(4f, 4f, 0f, true, false, 7f, 14f)
        arcTo(4f, 4f, 0f, true, false, 7f, 6f)
        close()
        moveTo(7f, 8f)
        arcTo(2f, 2f, 0f, true, true, 7f, 12f)
        arcTo(2f, 2f, 0f, true, true, 7f, 8f)
        close()
        // Right cuff
        moveTo(17f, 10f)
        arcTo(4f, 4f, 0f, true, false, 17f, 18f)
        arcTo(4f, 4f, 0f, true, false, 17f, 10f)
        close()
        moveTo(17f, 12f)
        arcTo(2f, 2f, 0f, true, true, 17f, 16f)
        arcTo(2f, 2f, 0f, true, true, 17f, 12f)
        close()
        // Center chain link
        moveTo(10f, 9.5f)
        lineTo(14f, 12.5f)
        lineTo(13f, 14f)
        lineTo(9f, 11f)
        close()
    }

    val PrisonEscape: ImageVector = icon("PrisonEscape") {
        // Broken fence left
        moveTo(4f, 4f)
        lineTo(8f, 4f)
        lineTo(8f, 10f)
        lineTo(4f, 10f)
        close()
        moveTo(4f, 14f)
        lineTo(8f, 14f)
        lineTo(8f, 20f)
        lineTo(4f, 20f)
        close()
        // Broken fence right
        moveTo(16f, 4f)
        lineTo(20f, 4f)
        lineTo(20f, 20f)
        lineTo(16f, 20f)
        close()
        // Breakout arrow through middle
        moveTo(9f, 12f)
        lineTo(15f, 8f)
        lineTo(15f, 11f)
        lineTo(12f, 11f)
        lineTo(12f, 13f)
        lineTo(15f, 13f)
        lineTo(15f, 16f)
        close()
    }

    val HeistMask: ImageVector = icon("HeistMask") {
        // Balaclava head shape
        moveTo(7f, 3f)
        lineTo(17f, 3f)
        curveTo(20f, 3f, 20f, 8f, 20f, 13f)
        curveTo(20f, 18f, 17f, 21f, 12f, 21f)
        curveTo(7f, 21f, 4f, 18f, 4f, 13f)
        curveTo(4f, 8f, 4f, 3f, 7f, 3f)
        close()
        // Eye slit
        moveTo(7f, 9f)
        lineTo(17f, 9f)
        lineTo(17f, 11.5f)
        lineTo(7f, 11.5f)
        close()
        // Mouth cutout
        moveTo(9f, 15.5f)
        lineTo(15f, 15.5f)
        lineTo(15f, 17f)
        lineTo(9f, 17f)
        close()
    }

    val UnderworldHeat: ImageVector = icon("UnderworldHeat") {
        // Siren / Alert beacon
        moveTo(12f, 3f)
        lineTo(15f, 8f)
        lineTo(20f, 9f)
        lineTo(16.5f, 13f)
        lineTo(18f, 18f)
        lineTo(12f, 15f)
        lineTo(6f, 18f)
        lineTo(7.5f, 13f)
        lineTo(4f, 9f)
        lineTo(9f, 8f)
        close()
    }

    val Share: ImageVector = icon("Share") {
        moveTo(18f, 16f)
        curveToRelative(-0.8f, 0f, -1.5f, 0.3f, -2f, 0.8f)
        lineToRelative(-7.1f, -4.1f)
        curveToRelative(0.1f, -0.2f, 0.1f, -0.5f, 0.1f, -0.7f)
        reflectiveCurveToRelative(0f, -0.5f, -0.1f, -0.7f)
        lineToRelative(7f, -4.1f)
        curveToRelative(0.5f, 0.5f, 1.2f, 0.8f, 2.1f, 0.8f)
        curveToRelative(1.7f, 0f, 3f, -1.3f, 3f, -3f)
        reflectiveCurveToRelative(-1.3f, -3f, -3f, -3f)
        reflectiveCurveToRelative(-3f, 1.3f, -3f, 3f)
        curveToRelative(0f, 0.2f, 0f, 0.5f, 0.1f, 0.7f)
        lineToRelative(-7f, 4.1f)
        curveToRelative(-0.5f, -0.5f, -1.2f, -0.8f, -2.1f, -0.8f)
        curveToRelative(-1.7f, 0f, -3f, 1.3f, -3f, 3f)
        reflectiveCurveToRelative(1.3f, 3f, 3f, 3f)
        curveToRelative(0.9f, 0f, 1.6f, -0.3f, 2.1f, -0.8f)
        lineToRelative(7.1f, 4.2f)
        curveToRelative(0f, 0.2f, -0.1f, 0.4f, -0.1f, 0.6f)
        curveToRelative(0f, 1.6f, 1.3f, 2.9f, 2.9f, 2.9f)
        reflectiveCurveToRelative(2.9f, -1.3f, 2.9f, -2.9f)
        curveToRelative(0.1f, -1.6f, -1.2f, -2.9f, -2.8f, -2.9f)
        close()
    }

    val Activity: ImageVector = icon("Activity") {
        moveTo(19f, 3f)
        lineTo(5f, 3f)
        curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
        verticalLineToRelative(14f)
        curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
        horizontalLineToRelative(14f)
        curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
        lineTo(21f, 5f)
        curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
        close()
        moveTo(19f, 19f)
        lineTo(5f, 19f)
        lineTo(5f, 5f)
        horizontalLineToRelative(14f)
        verticalLineToRelative(14f)
        close()
        moveTo(7f, 10f)
        horizontalLineToRelative(10f)
        verticalLineToRelative(2f)
        lineTo(7f, 12f)
        close()
        moveTo(7f, 7f)
        horizontalLineToRelative(10f)
        verticalLineToRelative(2f)
        lineTo(7f, 9f)
        close()
        moveTo(7f, 13f)
        horizontalLineToRelative(7f)
        verticalLineToRelative(2f)
        lineTo(7f, 15f)
        close()
    }

    // —— Warm sunrise & audited Actions / Career / Assets categories ——
    val Sunrise: ImageVector = strokeIcon("Sunrise") {
        // Horizon line + half-sun dome + rays (Maisha brand dawn motif)
        moveTo(3f, 17.5f)
        lineTo(21f, 17.5f)
        moveTo(7f, 17.5f)
        arcTo(5f, 5f, 0f, false, true, 17f, 17.5f)
        moveTo(12f, 4.5f)
        lineTo(12f, 8.5f)
        moveTo(5.6f, 8.2f)
        lineTo(8.1f, 10.7f)
        moveTo(18.4f, 8.2f)
        lineTo(15.9f, 10.7f)
        moveTo(6f, 20.5f)
        lineTo(18f, 20.5f)
    }

    val Childhood: ImageVector = strokeIcon("Childhood") {
        // Stacked nursery/play blocks with star pip
        moveTo(4.5f, 12.5f)
        lineTo(11f, 12.5f)
        lineTo(11f, 19.5f)
        lineTo(4.5f, 19.5f)
        close()
        moveTo(13f, 12.5f)
        lineTo(19.5f, 12.5f)
        lineTo(19.5f, 19.5f)
        lineTo(13f, 19.5f)
        close()
        moveTo(8.75f, 5f)
        lineTo(15.25f, 5f)
        lineTo(15.25f, 11.5f)
        lineTo(8.75f, 11.5f)
        close()
    }

    val MindBody: ImageVector = strokeIcon("MindBody") {
        // Botanical lotus / wellness leaf petals
        moveTo(12f, 4.5f)
        curveTo(9.5f, 8f, 9.5f, 13f, 12f, 16.5f)
        curveTo(14.5f, 13f, 14.5f, 8f, 12f, 4.5f)
        close()
        moveTo(5f, 11.5f)
        curveTo(5.5f, 16f, 8.5f, 18.5f, 12f, 18.5f)
        curveTo(10f, 15.5f, 8f, 13f, 5f, 11.5f)
        close()
        moveTo(19f, 11.5f)
        curveTo(16f, 13f, 14f, 15.5f, 12f, 18.5f)
        curveTo(15.5f, 18.5f, 18.5f, 16f, 19f, 11.5f)
        close()
        moveTo(6f, 20.5f)
        lineTo(18f, 20.5f)
    }

    val SkillCraft: ImageVector = strokeIcon("SkillCraft") {
        // Compass & chisel/pen craft precision emblem
        moveTo(12f, 4f)
        lineTo(12f, 7f)
        moveTo(10f, 7f)
        lineTo(14f, 7f)
        lineTo(17.5f, 19.5f)
        moveTo(10f, 7f)
        lineTo(6.5f, 19.5f)
        moveTo(7.5f, 14.5f)
        lineTo(16.5f, 14.5f)
    }

    val SideHustle: ImageVector = strokeIcon("SideHustle") {
        // Dual cog / gig hustle spark box
        moveTo(4.5f, 8.5f)
        lineTo(19.5f, 8.5f)
        lineTo(19.5f, 19f)
        lineTo(4.5f, 19f)
        close()
        moveTo(9f, 8.5f)
        lineTo(9f, 5.5f)
        lineTo(15f, 5.5f)
        lineTo(15f, 8.5f)
        moveTo(13f, 11f)
        lineTo(10.5f, 14f)
        lineTo(13.5f, 14f)
        lineTo(11f, 17f)
    }

    val AdoptionPets: ImageVector = icon("AdoptionPets") {
        // Clean paw emblem (pad + 3 toes)
        moveTo(12f, 12f)
        curveTo(9f, 12f, 7f, 14.2f, 7f, 17f)
        curveTo(7f, 18.8f, 8.6f, 20f, 10.5f, 19.5f)
        curveTo(11.4f, 19.3f, 12.6f, 19.3f, 13.5f, 19.5f)
        curveTo(15.4f, 20f, 17f, 18.8f, 17f, 17f)
        curveTo(17f, 14.2f, 15f, 12f, 12f, 12f)
        close()
        moveTo(6.5f, 8.5f)
        arcTo(1.7f, 2.2f, 0f, true, true, 6.5f, 12.9f)
        arcTo(1.7f, 2.2f, 0f, true, true, 6.5f, 8.5f)
        close()
        moveTo(12f, 5.5f)
        arcTo(1.8f, 2.3f, 0f, true, true, 12f, 10.1f)
        arcTo(1.8f, 2.3f, 0f, true, true, 12f, 5.5f)
        close()
        moveTo(17.5f, 8.5f)
        arcTo(1.7f, 2.2f, 0f, true, true, 17.5f, 12.9f)
        arcTo(1.7f, 2.2f, 0f, true, true, 17.5f, 8.5f)
        close()
    }

    val RelocationCompass: ImageVector = strokeIcon("RelocationCompass") {
        moveTo(12f, 3.5f)
        arcTo(8.5f, 8.5f, 0f, true, true, 12f, 20.5f)
        arcTo(8.5f, 8.5f, 0f, true, true, 12f, 3.5f)
        close()
        moveTo(3.5f, 12f)
        lineTo(20.5f, 12f)
        moveTo(12f, 3.5f)
        curveTo(14.8f, 6.5f, 14.8f, 17.5f, 12f, 20.5f)
        moveTo(12f, 3.5f)
        curveTo(9.2f, 6.5f, 9.2f, 17.5f, 12f, 20.5f)
    }

    val DrivingWheel: ImageVector = strokeIcon("DrivingWheel") {
        moveTo(12f, 3.5f)
        arcTo(8.5f, 8.5f, 0f, true, true, 12f, 20.5f)
        arcTo(8.5f, 8.5f, 0f, true, true, 12f, 3.5f)
        close()
        moveTo(12f, 10f)
        arcTo(2f, 2f, 0f, true, true, 12f, 14f)
        arcTo(2f, 2f, 0f, true, true, 12f, 10f)
        close()
        moveTo(4f, 11.5f)
        lineTo(10f, 11.5f)
        moveTo(14f, 11.5f)
        lineTo(20f, 11.5f)
        moveTo(12f, 14f)
        lineTo(12f, 20.5f)
    }

    val Philanthropy: ImageVector = strokeIcon("Philanthropy") {
        // Heart cupped above open hands
        moveTo(12f, 13.5f)
        curveTo(9.5f, 11.5f, 8f, 9.8f, 8f, 8f)
        curveTo(8f, 6.2f, 9.8f, 5.2f, 12f, 7f)
        curveTo(14.2f, 5.2f, 16f, 6.2f, 16f, 8f)
        curveTo(16f, 9.8f, 14.5f, 11.5f, 12f, 13.5f)
        close()
        moveTo(4.5f, 16.5f)
        lineTo(9.5f, 19.5f)
        lineTo(15f, 19.5f)
        lineTo(19.5f, 16.5f)
    }

    val BucketGoal: ImageVector = strokeIcon("BucketGoal") {
        // Concentric target + flag/arrow
        moveTo(12f, 4f)
        arcTo(8f, 8f, 0f, true, true, 12f, 20f)
        arcTo(8f, 8f, 0f, true, true, 12f, 4f)
        close()
        moveTo(12f, 8.2f)
        arcTo(3.8f, 3.8f, 0f, true, true, 12f, 15.8f)
        arcTo(3.8f, 3.8f, 0f, true, true, 12f, 8.2f)
        close()
        moveTo(12f, 12f)
        lineTo(19.5f, 4.5f)
    }

    val BusinessBuilding: ImageVector = strokeIcon("BusinessBuilding") {
        moveTo(4f, 20f)
        lineTo(4f, 5f)
        lineTo(13f, 5f)
        lineTo(13f, 20f)
        moveTo(13f, 10f)
        lineTo(20f, 10f)
        lineTo(20f, 20f)
        moveTo(2.5f, 20f)
        lineTo(21.5f, 20f)
        moveTo(7.5f, 9f)
        lineTo(9.5f, 9f)
        moveTo(7.5f, 13f)
        lineTo(9.5f, 13f)
        moveTo(15.5f, 14f)
        lineTo(17.5f, 14f)
    }

    val SchoolClub: ImageVector = strokeIcon("SchoolClub") {
        // Cup / sports club trophy
        moveTo(7f, 5f)
        lineTo(17f, 5f)
        lineTo(16f, 12.5f)
        curveTo(15.5f, 14.5f, 14f, 15.5f, 12f, 15.5f)
        curveTo(10f, 15.5f, 8.5f, 14.5f, 8f, 12.5f)
        close()
        moveTo(7f, 7f)
        lineTo(4.5f, 7f)
        curveTo(4.5f, 10f, 6f, 11.5f, 7.8f, 11.5f)
        moveTo(17f, 7f)
        lineTo(19.5f, 7f)
        curveTo(19.5f, 10f, 18f, 11.5f, 16.2f, 11.5f)
        moveTo(12f, 15.5f)
        lineTo(12f, 19.5f)
        moveTo(8f, 19.5f)
        lineTo(16f, 19.5f)
    }

    val TradeSkill: ImageVector = strokeIcon("TradeSkill") {
        // Diagonal wrench tool for trades & night school certs
        moveTo(15.5f, 4.5f)
        curveTo(13.5f, 5.2f, 12.5f, 7.3f, 13.3f, 9.2f)
        lineTo(6.2f, 16.3f)
        curveTo(5.4f, 17.1f, 5.4f, 18.3f, 6.2f, 19.1f)
        curveTo(7f, 19.9f, 8.2f, 19.9f, 9f, 19.1f)
        lineTo(16.1f, 12f)
        curveTo(18f, 12.8f, 20.1f, 11.8f, 20.8f, 9.8f)
        lineTo(17.5f, 9.2f)
        lineTo(16.1f, 7.8f)
        close()
    }

    val LicenseBadge: ImageVector = strokeIcon("LicenseBadge") {
        // Certified credential shield/ribbon
        moveTo(6f, 4.5f)
        lineTo(18f, 4.5f)
        lineTo(18f, 15.5f)
        lineTo(6f, 15.5f)
        close()
        moveTo(9f, 8.5f)
        lineTo(15f, 8.5f)
        moveTo(9f, 11.5f)
        lineTo(13f, 11.5f)
        moveTo(9f, 15.5f)
        lineTo(9f, 20.5f)
        lineTo(12f, 18.8f)
        lineTo(15f, 20.5f)
        lineTo(15f, 15.5f)
    }

    val MilitaryShield: ImageVector = strokeIcon("MilitaryShield") {
        moveTo(12f, 3.5f)
        lineTo(19f, 6.5f)
        lineTo(19f, 12.5f)
        curveTo(19f, 16.8f, 15.8f, 19.5f, 12f, 20.8f)
        curveTo(8.2f, 19.5f, 5f, 16.8f, 5f, 12.5f)
        lineTo(5f, 6.5f)
        close()
        moveTo(9.5f, 12.5f)
        lineTo(12f, 10f)
        lineTo(14.5f, 12.5f)
    }

    val RealEstate: ImageVector = strokeIcon("RealEstate") {
        moveTo(3.5f, 11.5f)
        lineTo(12f, 4.5f)
        lineTo(20.5f, 11.5f)
        moveTo(6f, 9.8f)
        lineTo(6f, 19.5f)
        lineTo(18f, 19.5f)
        lineTo(18f, 9.8f)
        moveTo(10f, 19.5f)
        lineTo(10f, 14f)
        lineTo(14f, 14f)
        lineTo(14f, 19.5f)
    }

    val VehicleCar: ImageVector = strokeIcon("VehicleCar") {
        moveTo(5.5f, 12f)
        lineTo(7.5f, 7f)
        lineTo(16.5f, 7f)
        lineTo(18.5f, 12f)
        lineTo(20.5f, 12.5f)
        lineTo(20.5f, 17f)
        lineTo(3.5f, 17f)
        lineTo(3.5f, 12.5f)
        close()
        moveTo(7f, 17f)
        lineTo(7f, 19f)
        moveTo(17f, 17f)
        lineTo(17f, 19f)
        moveTo(6.5f, 14.5f)
        lineTo(8.5f, 14.5f)
        moveTo(15.5f, 14.5f)
        lineTo(17.5f, 14.5f)
    }

    val Watercraft: ImageVector = strokeIcon("Watercraft") {
        moveTo(4f, 14f)
        lineTo(20f, 14f)
        lineTo(18f, 18f)
        lineTo(6f, 18f)
        close()
        moveTo(8f, 14f)
        lineTo(10.5f, 7f)
        lineTo(14f, 7f)
        lineTo(14f, 14f)
        moveTo(3f, 20.5f)
        curveTo(6f, 19.5f, 9f, 21.5f, 12f, 20.5f)
        curveTo(15f, 19.5f, 18f, 21.5f, 21f, 20.5f)
    }

    val MarketsChart: ImageVector = strokeIcon("MarketsChart") {
        moveTo(4f, 4.5f)
        lineTo(4f, 19.5f)
        lineTo(20f, 19.5f)
        moveTo(7f, 15f)
        lineTo(10.5f, 11f)
        lineTo(14f, 13.5f)
        lineTo(19f, 7f)
        moveTo(15.5f, 7f)
        lineTo(19f, 7f)
        lineTo(19f, 10.5f)
    }

    val BankVault: ImageVector = strokeIcon("BankVault") {
        moveTo(3.5f, 8.5f)
        lineTo(12f, 4f)
        lineTo(20.5f, 8.5f)
        close()
        moveTo(6f, 10.5f)
        lineTo(6f, 17.5f)
        moveTo(10f, 10.5f)
        lineTo(10f, 17.5f)
        moveTo(14f, 10.5f)
        lineTo(14f, 17.5f)
        moveTo(18f, 10.5f)
        lineTo(18f, 17.5f)
        moveTo(3.5f, 19.5f)
        lineTo(20.5f, 19.5f)
    }

    val CreditCard: ImageVector = strokeIcon("CreditCard") {
        moveTo(3.5f, 6.5f)
        lineTo(20.5f, 6.5f)
        lineTo(20.5f, 17.5f)
        lineTo(3.5f, 17.5f)
        close()
        moveTo(3.5f, 10.5f)
        lineTo(20.5f, 10.5f)
        moveTo(7f, 14.5f)
        lineTo(11.5f, 14.5f)
    }

    val Remittance: ImageVector = strokeIcon("Remittance") {
        moveTo(5f, 9f)
        lineTo(19f, 9f)
        lineTo(15.5f, 5.5f)
        moveTo(19f, 15f)
        lineTo(5f, 15f)
        lineTo(8.5f, 18.5f)
    }

    val WillDocument: ImageVector = strokeIcon("WillDocument") {
        moveTo(6f, 4f)
        lineTo(15f, 4f)
        lineTo(18.5f, 7.5f)
        lineTo(18.5f, 20f)
        lineTo(6f, 20f)
        close()
        moveTo(9f, 10.5f)
        lineTo(15.5f, 10.5f)
        moveTo(9f, 14f)
        lineTo(15.5f, 14f)
        moveTo(9f, 17f)
        lineTo(12.5f, 17f)
    }

    val HeirloomGem: ImageVector = strokeIcon("HeirloomGem") {
        moveTo(7.5f, 5f)
        lineTo(16.5f, 5f)
        lineTo(20.5f, 9.8f)
        lineTo(12f, 19.5f)
        lineTo(3.5f, 9.8f)
        close()
        moveTo(3.5f, 9.8f)
        lineTo(20.5f, 9.8f)
        moveTo(9f, 9.8f)
        lineTo(12f, 19.5f)
        lineTo(15f, 9.8f)
    }

    fun forActionCategory(category: ActionCategoryIcon): ImageVector = when (category) {
        ActionCategoryIcon.CHILDHOOD -> Childhood
        ActionCategoryIcon.MIND_BODY -> MindBody
        ActionCategoryIcon.DOCTOR_HEALTH -> HealthHospital
        ActionCategoryIcon.SIDE_HUSTLES -> SideHustle
        ActionCategoryIcon.SKILLS_MASTERY -> SkillCraft
        ActionCategoryIcon.LOVE_FAMILY -> AdoptionPets
        ActionCategoryIcon.RELOCATION -> RelocationCompass
        ActionCategoryIcon.DRIVING -> DrivingWheel
        ActionCategoryIcon.PHILANTHROPY -> Philanthropy
        ActionCategoryIcon.BUCKET_GOALS -> BucketGoal
        ActionCategoryIcon.COMMUTE -> Transport
        ActionCategoryIcon.CRIME -> HeistMask
        ActionCategoryIcon.DOUBLE_LIFE -> Mischief
        ActionCategoryIcon.PRISON -> PrisonBars
    }

    fun forCareerCategory(category: CareerCategoryIcon): ImageVector = when (category) {
        CareerCategoryIcon.EARLY_CHILDHOOD -> Childhood
        CareerCategoryIcon.SCHOOL -> Education
        CareerCategoryIcon.CLASSMATES -> NavFamily
        CareerCategoryIcon.CLUBS -> SchoolClub
        CareerCategoryIcon.UNIVERSITY -> Exam
        CareerCategoryIcon.TRADE_SCHOOL -> TradeSkill
        CareerCategoryIcon.LICENSES -> LicenseBadge
        CareerCategoryIcon.JOBS -> Career
        CareerCategoryIcon.WORKPLACE -> Performance
        CareerCategoryIcon.BUSINESS -> BusinessBuilding
        CareerCategoryIcon.POLITICS -> GovernmentSeal
        CareerCategoryIcon.MILITARY -> MilitaryShield
        CareerCategoryIcon.FAME -> BrandSponsor
        CareerCategoryIcon.RETIREMENT -> Sunrise
    }

    fun forAssetCategory(category: AssetCategoryIcon): ImageVector = when (category) {
        AssetCategoryIcon.OVERVIEW -> Wealth
        AssetCategoryIcon.BANKING_SAVINGS -> BankVault
        AssetCategoryIcon.MARKETS -> MarketsChart
        AssetCategoryIcon.CREDIT_DEBT -> CreditCard
        AssetCategoryIcon.REAL_ESTATE -> RealEstate
        AssetCategoryIcon.VEHICLES -> VehicleCar
        AssetCategoryIcon.WATERCRAFT -> Watercraft
        AssetCategoryIcon.AIRCRAFT -> Travel
        AssetCategoryIcon.HEIRLOOMS -> HeirloomGem
        AssetCategoryIcon.ESTATE_WILL -> WillDocument
        AssetCategoryIcon.LIVING_STANDARD -> Sunrise
        AssetCategoryIcon.REMITTANCE -> Remittance
        AssetCategoryIcon.VAULT_STORE -> NavAssets
    }

    fun forStat(type: StatType): ImageVector = when (type) {
        StatType.HEALTH -> Health
        StatType.HAPPINESS -> Happiness
        StatType.SMARTS -> Smarts
        StatType.LOOKS -> Looks
        StatType.MONEY -> Money
        StatType.NET_WORTH -> Money
        StatType.RELATIONSHIP -> Relationship
        StatType.CONDITION -> Condition
        StatType.PERFORMANCE -> Performance
        StatType.FOLLOWERS -> Looks
        StatType.SKILL -> Smarts
        StatType.KARMA -> Longevity
        StatType.ENERGY -> NavActions
        StatType.STRESS -> UnderworldHeat
    }

    fun forAchievementCategory(category: AchievementCategory): ImageVector = when (category) {
        AchievementCategory.CAREER -> Career
        AchievementCategory.EDUCATION -> Education
        AchievementCategory.FAMILY -> Family
        AchievementCategory.WEALTH -> Wealth
        AchievementCategory.LONGEVITY -> Longevity
        AchievementCategory.MISCHIEF -> Mischief
        AchievementCategory.WORLDLY -> Family
    }

    fun forMainTab(tab: MainTab): ImageVector = when (tab) {
        MainTab.LIFE -> NavLife
        MainTab.FAMILY -> NavFamily
        MainTab.CAREER -> NavCareer
        MainTab.ASSETS -> NavAssets
        MainTab.ACTIONS -> NavActions
    }

    fun forCrime(type: CrimeType): ImageVector = when (type) {
        CrimeType.PICKPOCKET -> CrimePickpocket
        CrimeType.SHOPLIFT -> CrimeShoplift
        CrimeType.FRAUD -> CrimeFraud
    }

    fun forInteraction(type: InteractionType): ImageVector = when (type) {
        InteractionType.SPEND_TIME -> SpendTime
        InteractionType.GIFT -> Gift
        InteractionType.TRAVEL_TOGETHER -> Travel
        InteractionType.COMPLIMENT -> Compliment
        InteractionType.ARGUE -> Argue
        InteractionType.ASK_FOR_MONEY -> AskMoney
        InteractionType.ASK_FOR_ADVICE -> Advice
        InteractionType.PRANK -> Prank
        InteractionType.SET_UP_ON_DATE -> SetUpDate
        InteractionType.INSULT -> Insult
        InteractionType.HELP_WITH_HOMEWORK -> Advice
        InteractionType.PAY_ALLOWANCE -> AskMoney
        InteractionType.DISCIPLINE -> Argue
        InteractionType.DATE_NIGHT -> SetUpDate
        InteractionType.MAKE_PEACE -> Compliment
        InteractionType.FINANCIAL_SUPPORT -> AskMoney
        InteractionType.CELEBRATE_MILESTONE -> Gift
        InteractionType.DISCUSS_LIFE_CHOICES -> Advice
        InteractionType.SIBLING_TEAM_UP -> SpendTime
        InteractionType.SIBLING_BORROW_ITEM -> Gift
        InteractionType.SIBLING_COMPETE -> Prank
    }

    // —— Family Redesign (Tree, Memory, Timeline, Cooldown, Match) ——
    val ListView: ImageVector = strokeIcon("ListView") {
        moveTo(4f, 6f)
        lineTo(5f, 6f)
        moveTo(8.5f, 6f)
        lineTo(20f, 6f)
        moveTo(4f, 12f)
        lineTo(5f, 12f)
        moveTo(8.5f, 12f)
        lineTo(20f, 12f)
        moveTo(4f, 18f)
        lineTo(5f, 18f)
        moveTo(8.5f, 18f)
        lineTo(20f, 18f)
    }

    val TreeView: ImageVector = strokeIcon("TreeView") {
        moveTo(9f, 4f)
        lineTo(15f, 4f)
        lineTo(15f, 8f)
        lineTo(9f, 8f)
        close()
        moveTo(12f, 8f)
        lineTo(12f, 12f)
        moveTo(6f, 12f)
        lineTo(18f, 12f)
        moveTo(6f, 12f)
        lineTo(6f, 16f)
        moveTo(18f, 12f)
        lineTo(18f, 16f)
        moveTo(3.5f, 16f)
        lineTo(8.5f, 16f)
        lineTo(8.5f, 20f)
        lineTo(3.5f, 20f)
        close()
        moveTo(15.5f, 16f)
        lineTo(20.5f, 16f)
        lineTo(20.5f, 20f)
        lineTo(15.5f, 20f)
        close()
    }

    val CooldownRing: ImageVector = strokeIcon("CooldownRing") {
        moveTo(12f, 3.5f)
        arcTo(8.5f, 8.5f, 0f, true, true, 5.2f, 6.9f)
        moveTo(12f, 8f)
        lineTo(12f, 12.2f)
        lineTo(15f, 14f)
    }

    val Timeline: ImageVector = strokeIcon("Timeline") {
        moveTo(6f, 5f)
        arcTo(2f, 2f, 0f, true, true, 6f, 9f)
        arcTo(2f, 2f, 0f, true, true, 6f, 5f)
        close()
        moveTo(6f, 9f)
        lineTo(6f, 15f)
        moveTo(6f, 15f)
        arcTo(2f, 2f, 0f, true, true, 6f, 19f)
        arcTo(2f, 2f, 0f, true, true, 6f, 15f)
        close()
        moveTo(11f, 7f)
        lineTo(20f, 7f)
        moveTo(11f, 17f)
        lineTo(20f, 17f)
    }

    val PastMarker: ImageVector = strokeIcon("PastMarker") {
        moveTo(12f, 4f)
        lineTo(19f, 12f)
        lineTo(12f, 20f)
        lineTo(5f, 12f)
        close()
        moveTo(9.5f, 12f)
        lineTo(14.5f, 12f)
    }

    val SparkMatch: ImageVector = strokeIcon("SparkMatch") {
        moveTo(12f, 3f)
        lineTo(14.2f, 9.8f)
        lineTo(21f, 12f)
        lineTo(14.2f, 14.2f)
        lineTo(12f, 21f)
        lineTo(9.8f, 14.2f)
        lineTo(3f, 12f)
        lineTo(9.8f, 9.8f)
        close()
    }

    private fun icon(name: String, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                pathFillType = PathFillType.EvenOdd,
                pathBuilder = block
            )
        }.build()
    }

    private fun strokeIcon(
        name: String,
        strokeWidth: Float = 1.9f,
        block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeAlpha = 1f,
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block
            )
        }.build()
    }
}
