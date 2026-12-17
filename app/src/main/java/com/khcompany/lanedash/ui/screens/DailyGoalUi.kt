package com.khcompany.lanedash.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import com.khcompany.lanedash.R
import com.khcompany.lanedash.game.DailyGoal
import com.khcompany.lanedash.game.DailyView
import com.khcompany.lanedash.game.GoalKind
import com.khcompany.lanedash.ui.components.GameIcon

/** The goal's wording ("score %d in one run"…), also used by the home-screen widget. */
internal fun GoalKind.descriptionRes(): Int = when (this) {
    GoalKind.SCORE -> R.string.goal_score
    GoalKind.SURVIVE -> R.string.goal_survive
    GoalKind.NEAR_MISS -> R.string.goal_near_miss
    GoalKind.FUEL -> R.string.goal_fuel
    GoalKind.PLAYS -> R.string.goal_plays
}

@Composable
private fun goalDescription(goal: DailyGoal): String = stringResource(goal.kind.descriptionRes(), goal.target)

/** "Today's goal: score 600 in one run  320/600", or "Today's goal complete!" once met. */
@Composable
internal fun DailyGoalLine(view: DailyView, color: Color, doneColor: Color, style: TextStyle, modifier: Modifier = Modifier) {
    if (view.done) {
        HudIconText(GameIcon.CHECK_CIRCLE, stringResource(R.string.goal_done), doneColor, style, iconSize = 16, modifier = modifier)
    } else {
        val text = stringResource(R.string.daily_goal, goalDescription(view.goal)) +
            "  ${minOf(view.progress, view.goal.target)}/${view.goal.target}"
        HudIconText(GameIcon.FLAG, text, color, style, iconSize = 16, modifier = modifier)
    }
}

/** "3 days in a row", shown from the second day on. */
@Composable
internal fun StreakLine(streak: Int, color: Color, style: TextStyle, modifier: Modifier = Modifier) {
    if (streak < 2) return
    HudIconText(GameIcon.FLAME, stringResource(R.string.streak_days, streak), color, style, iconSize = 16, modifier = modifier)
}
