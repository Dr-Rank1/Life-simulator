// app/src/main/java/com/maisha/game/ui/main/EducationFormatter.kt
package com.maisha.game.ui.main

import android.content.res.Resources
import com.maisha.game.R
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.SchoolStage

object EducationFormatter {

    fun formatStatus(
        education: EducationState,
        res: Resources,
        countryCode: String = "XX",
        age: Int = -1
    ): String {
        if (education.expelled) return res.getString(R.string.edu_expelled)
        when (education.droppedOutFrom) {
            SchoolStage.SECONDARY -> return res.getString(R.string.edu_dropped_out_secondary)
            SchoolStage.UNIVERSITY -> return res.getString(R.string.edu_dropped_out_university)
            else -> Unit
        }
        return when (education.stage) {
            SchoolStage.NONE -> res.getString(R.string.edu_not_enrolled)
            SchoolStage.PRIMARY -> {
                if (age >= 16) {
                    res.getString(R.string.edu_left_primary)
                } else {
                    val school = education.schoolName ?: res.getString(R.string.edu_primary_school_fallback)
                    res.getString(R.string.edu_primary_class, education.currentGrade, school)
                }
            }
            SchoolStage.SECONDARY -> {
                val secondaryFinished = (education.currentGrade >= 4 && education.kcseGrade != null && (age < 0 || age >= 18)) ||
                    age >= 19
                if (secondaryFinished) {
                    education.kcseGrade?.let { grade ->
                        res.getString(R.string.edu_completed_secondary, grade)
                    } ?: res.getString(R.string.edu_completed_secondary_no_grade)
                } else {
                    val school = education.schoolName ?: res.getString(R.string.edu_secondary_school_fallback)
                    val gradeLabel = com.maisha.game.data.CountryCatalog.flavorFor(countryCode).secondaryGradeLabel
                    res.getString(
                        R.string.edu_secondary_year,
                        gradeLabel,
                        education.currentGrade,
                        school
                    )
                }
            }
            SchoolStage.UNIVERSITY -> {
                val course = education.courseOfStudy ?: res.getString(R.string.edu_general_studies)
                val school = education.schoolName ?: res.getString(R.string.edu_university_fallback)
                res.getString(R.string.edu_university_year, education.currentGrade, course, school)
            }
            SchoolStage.GRADUATED -> {
                val course = education.courseOfStudy ?: res.getString(R.string.edu_your_studies)
                val base = res.getString(R.string.edu_graduated, course)
                if (education.graduationHonors != com.maisha.game.data.model.GraduationHonors.NONE &&
                    education.graduationHonors != com.maisha.game.data.model.GraduationHonors.PASS
                ) {
                    val honors = when (education.graduationHonors) {
                        com.maisha.game.data.model.GraduationHonors.CUM_LAUDE ->
                            res.getString(R.string.honors_cum_laude)
                        com.maisha.game.data.model.GraduationHonors.MAGNA_CUM_LAUDE ->
                            res.getString(R.string.honors_magna_cum_laude)
                        com.maisha.game.data.model.GraduationHonors.SUMMA_CUM_LAUDE ->
                            res.getString(R.string.honors_summa_cum_laude)
                        com.maisha.game.data.model.GraduationHonors.FIRST_CLASS ->
                            res.getString(R.string.honors_first_class)
                        else -> null
                    }
                    if (honors != null) "$base · $honors" else base
                } else {
                    base
                }
            }
        }
    }

    fun formatHighestEducation(education: EducationState, res: Resources): String {
        if (education.expelled) return res.getString(R.string.edu_expelled_from_school)
        when (education.droppedOutFrom) {
            SchoolStage.SECONDARY -> return res.getString(R.string.edu_dropped_out_secondary)
            SchoolStage.UNIVERSITY -> return res.getString(R.string.edu_dropped_out_university)
            else -> Unit
        }
        return when (education.stage) {
            SchoolStage.GRADUATED -> {
                val course = education.courseOfStudy ?: res.getString(R.string.edu_university_fallback)
                res.getString(R.string.edu_graduated, course)
            }
            SchoolStage.UNIVERSITY -> {
                val course = education.courseOfStudy ?: res.getString(R.string.edu_general_studies)
                res.getString(R.string.edu_university_in_progress, course)
            }
            SchoolStage.SECONDARY -> res.getString(R.string.edu_secondary_school)
            SchoolStage.PRIMARY -> res.getString(R.string.edu_primary_school)
            SchoolStage.NONE -> res.getString(R.string.edu_no_formal_education)
        }
    }
}
