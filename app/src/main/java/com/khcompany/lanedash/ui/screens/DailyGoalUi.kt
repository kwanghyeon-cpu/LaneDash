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

@Composable
private fun goalDescription(goal: DailyGoal): String = when (goal.kind) {
    GoalKind.SCORE -> stringResource(R.string.goal_score, goal.target)
    GoalKind.SURVIVE -> stringResource(R.string.goal_survive, goal.target)
    GoalKind.NEAR_MISS -> stringResource(R.string.goal_near_miss, goal.target)
    GoalKind.FUEL -> stringResource(R.string.goal_fuel, goal.target)
    GoalKind.PLAYS -> stringResource(R.string.goal_plays, goal.target)
}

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
