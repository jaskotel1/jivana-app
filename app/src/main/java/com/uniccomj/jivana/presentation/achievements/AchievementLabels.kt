package com.uniccomj.jivana.presentation.achievements

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.uniccomj.jivana.R
import com.uniccomj.jivana.domain.model.AchievementBadge
import com.uniccomj.jivana.domain.model.AchievementFamily
import com.uniccomj.jivana.domain.model.AchievementMetric

@StringRes
@Suppress("CyclomaticComplexMethod")
internal fun AchievementBadge.label(): Int = when (this) {
    AchievementBadge.FIRST -> R.string.achievement_name_first_execution
    AchievementBadge.DAYS_07 -> R.string.achievement_name_active_days_07
    AchievementBadge.DAYS_14 -> R.string.achievement_name_active_days_14
    AchievementBadge.DAYS_30 -> R.string.achievement_name_active_days_30
    AchievementBadge.DAYS_60 -> R.string.achievement_name_active_days_60
    AchievementBadge.DAYS_90 -> R.string.achievement_name_active_days_90
    AchievementBadge.DAYS_180 -> R.string.achievement_name_active_days_180
    AchievementBadge.DAYS_365 -> R.string.achievement_name_active_days_365
    AchievementBadge.DAILY_07 -> R.string.achievement_name_habit_streak_daily_07
    AchievementBadge.WEEKLY_03 -> R.string.achievement_name_habit_streak_weekly_03
    AchievementBadge.DAILY_30 -> R.string.achievement_name_habit_streak_daily_30
    AchievementBadge.WEEKLY_08 -> R.string.achievement_name_habit_streak_weekly_08
    AchievementBadge.FINAL_01 -> R.string.achievement_name_cycle_finalized
    AchievementBadge.CHAPTER -> R.string.achievement_name_habit_second_chapter
    AchievementBadge.FINAL_02 -> R.string.achievement_name_habit_finalized_cycles_02
    AchievementBadge.FINAL_03 -> R.string.achievement_name_habit_finalized_cycles_03
    AchievementBadge.FINAL_06 -> R.string.achievement_name_habit_finalized_cycles_06
    AchievementBadge.NEW_CHALLENGE -> R.string.achievement_name_parallel_second_habit
    AchievementBadge.GROUP_02 -> R.string.achievement_name_parallel_full_week_02
    AchievementBadge.PAIR_03 -> R.string.achievement_name_parallel_pair_streak_03
    AchievementBadge.GROUP_03 -> R.string.achievement_name_parallel_full_week_03
    AchievementBadge.GROUP_04 -> R.string.achievement_name_parallel_full_week_04
    AchievementBadge.GROUP_05 -> R.string.achievement_name_parallel_full_week_05
}

@DrawableRes
@Suppress("CyclomaticComplexMethod")
internal fun AchievementBadge.medal(): Int = when (this) {
    AchievementBadge.FIRST -> R.drawable.achievement_first_execution
    AchievementBadge.DAYS_07 -> R.drawable.achievement_active_days_07
    AchievementBadge.DAYS_14 -> R.drawable.achievement_active_days_14
    AchievementBadge.DAYS_30 -> R.drawable.achievement_active_days_30
    AchievementBadge.DAYS_60 -> R.drawable.achievement_active_days_60
    AchievementBadge.DAYS_90 -> R.drawable.achievement_active_days_90
    AchievementBadge.DAYS_180 -> R.drawable.achievement_active_days_180
    AchievementBadge.DAYS_365 -> R.drawable.achievement_active_days_365
    AchievementBadge.DAILY_07 -> R.drawable.achievement_habit_streak_daily_07
    AchievementBadge.WEEKLY_03 -> R.drawable.achievement_habit_streak_weekly_03
    AchievementBadge.DAILY_30 -> R.drawable.achievement_habit_streak_daily_30
    AchievementBadge.WEEKLY_08 -> R.drawable.achievement_habit_streak_weekly_08
    AchievementBadge.FINAL_01 -> R.drawable.achievement_cycle_finalized
    AchievementBadge.CHAPTER -> R.drawable.achievement_habit_second_chapter
    AchievementBadge.FINAL_02 -> R.drawable.achievement_habit_finalized_cycles_02
    AchievementBadge.FINAL_03 -> R.drawable.achievement_habit_finalized_cycles_03
    AchievementBadge.FINAL_06 -> R.drawable.achievement_habit_finalized_cycles_06
    AchievementBadge.NEW_CHALLENGE -> R.drawable.achievement_parallel_second_habit
    AchievementBadge.GROUP_02 -> R.drawable.achievement_parallel_full_week_02
    AchievementBadge.PAIR_03 -> R.drawable.achievement_parallel_pair_streak_03
    AchievementBadge.GROUP_03 -> R.drawable.achievement_parallel_full_week_03
    AchievementBadge.GROUP_04 -> R.drawable.achievement_parallel_full_week_04
    AchievementBadge.GROUP_05 -> R.drawable.achievement_parallel_full_week_05
}

internal fun AchievementFamily.label(): Int = when (this) {
    AchievementFamily.ACTIVITY -> R.string.achievement_activity
    AchievementFamily.CONSISTENCY -> R.string.achievement_consistency
    AchievementFamily.PERSEVERANCE -> R.string.achievement_perseverance
    AchievementFamily.PARALLEL -> R.string.achievement_parallel
}

@Composable
internal fun AchievementBadge.condition(): String = when {
    this == AchievementBadge.FIRST -> stringResource(R.string.achievement_first_rule)
    this == AchievementBadge.FINAL_01 -> stringResource(R.string.achievement_final_first_rule)
    else -> stringResource(metric.rule(), threshold)
}

private fun AchievementMetric.rule(): Int = when (this) {
    AchievementMetric.DATES -> R.string.achievement_dates_rule
    AchievementMetric.DAILY -> R.string.achievement_daily_rule
    AchievementMetric.WEEKLY -> R.string.achievement_weekly_rule
    AchievementMetric.FINALIZATIONS -> R.string.achievement_final_rule
    AchievementMetric.SUCCESSOR -> R.string.achievement_chapter_rule
    AchievementMetric.PARALLEL_START -> R.string.achievement_parallel_start_rule
    AchievementMetric.GROUP -> R.string.achievement_group_rule
    AchievementMetric.PAIR -> R.string.achievement_pair_rule
}

@Composable
internal fun AchievementBadge.progressLabel(count: Int): String {
    val label = when (metric) {
        AchievementMetric.DATES -> R.string.achievement_dates_count

        AchievementMetric.DAILY -> R.string.achievement_daily_count

        AchievementMetric.WEEKLY, AchievementMetric.PAIR -> R.string.achievement_weekly_count

        AchievementMetric.FINALIZATIONS -> R.string.achievement_final_count

        AchievementMetric.SUCCESSOR, AchievementMetric.PARALLEL_START ->
            R.string.achievement_execution_count

        AchievementMetric.GROUP -> R.string.achievement_habit_count
    }
    return stringResource(label, count.coerceAtMost(threshold), threshold)
}
