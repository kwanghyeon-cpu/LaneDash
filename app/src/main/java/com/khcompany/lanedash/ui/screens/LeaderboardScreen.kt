package com.khcompany.lanedash.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khcompany.lanedash.R
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import com.khcompany.lanedash.game.Board
import com.khcompany.lanedash.game.BoardKind
import com.khcompany.lanedash.game.BoardRank
import com.khcompany.lanedash.game.LeaderboardRules
import com.khcompany.lanedash.game.LeaderboardEntry
import com.khcompany.lanedash.game.LeaderboardRepository
import com.khcompany.lanedash.game.NetworkErrorKind
import com.khcompany.lanedash.game.classifyNetworkError
import com.khcompany.lanedash.game.messageRes
import com.khcompany.lanedash.ui.components.RelatedAppsCard
import com.khcompany.lanedash.ui.components.rememberRelatedApps

/** Tab and line labels of each board. */
internal fun BoardKind.labelRes(): Int = when (this) {
    BoardKind.ALL_TIME -> R.string.board_all_time
    BoardKind.WEEKLY -> R.string.board_weekly
    BoardKind.TODAY -> R.string.board_today
    BoardKind.CHALLENGE -> R.string.board_challenge
}

@Composable
fun LeaderboardScreen(
    repository: LeaderboardRepository,
    initialTab: BoardKind,
    myBest: (Board) -> Int,
    highlightName: String?,
    highlightScore: Int?,
    onHome: () -> Unit,
) {
    val tabs = remember { Board.tabs() }
    var board by remember { mutableStateOf(tabs.first { it.kind == initialTab }) }
    var entries by remember { mutableStateOf<List<LeaderboardEntry>?>(null) }
    var loadError by remember { mutableStateOf<NetworkErrorKind?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var myRank by remember { mutableStateOf<BoardRank?>(null) }
    val best = myBest(board)
    LaunchedEffect(board, attempt) {
        entries = null
        loadError = null
        myRank = null
        val top = try {
            repository.fetchTopScores(board)
        } catch (e: Exception) {
            android.util.Log.e("Leaderboard", "fetchTopScores failed", e)
            loadError = classifyNetworkError(e)
            emptyList()
        }
        entries = top
        // Outside the TOP 10: where the player's best on this board stands ("#57 · top 12%").
        if (LeaderboardRules.showsMyRank(top, best)) {
            myRank = try {
                repository.rankOf(board, best)
            } catch (e: Exception) {
                android.util.Log.w("Leaderboard", "rankOf failed", e)
                null
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp),
    ) {
        Text(
            text = "TOP 10",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.leaderboard_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            modifier = Modifier.padding(bottom = 10.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .selectableGroup(),
        ) {
            for (tab in tabs) {
                val selected = tab == board
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                        .selectable(selected = selected, role = Role.Tab, onClick = { board = tab })
                        .padding(vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(tab.kind.labelRes()),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.sp),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        val currentEntries = entries
        if (currentEntries == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.leaderboard_loading),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                )
            }
        } else if (currentEntries.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val error = loadError
                if (error != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.leaderboard_failed_title) + "\n" + stringResource(error.messageRes()),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                        )
                        OutlinedButton(
                            onClick = { attempt += 1 },
                            modifier = Modifier.padding(top = 16.dp),
                        ) {
                            Text(text = stringResource(R.string.retry), fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.leaderboard_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(currentEntries.size) { index ->
                    val entry = currentEntries[index]
                    val isHighlighted = highlightName != null &&
                        entry.name == highlightName &&
                        entry.score == highlightScore
                    LeaderboardRow(rank = index + 1, entry = entry, highlighted = isHighlighted)
                }
            }
        }

        myRank?.let { rank ->
            Text(
                text = if (rank.capped) {
                    stringResource(R.string.my_rank_capped, best, LeaderboardRules.RANK_COUNT_CAP)
                } else {
                    val percent = LeaderboardRules.topPercent(rank)
                    if (percent != null) {
                        stringResource(R.string.my_rank, best, rank.rank, percent)
                    } else {
                        stringResource(R.string.my_rank_no_percent, best, rank.rank)
                    }
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }

        RelatedAppsCard(apps = rememberRelatedApps(), modifier = Modifier.padding(top = 12.dp))

        Button(
            onClick = onHome,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .height(52.dp),
        ) {
            Text(text = stringResource(R.string.leaderboard_home), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LeaderboardRow(rank: Int, entry: LeaderboardEntry, highlighted: Boolean) {
    val medalColor = when (rank) {
        1 -> androidx.compose.ui.graphics.Color(0xFFFFD166)
        2 -> androidx.compose.ui.graphics.Color(0xFFC9CDD6)
        3 -> androidx.compose.ui.graphics.Color(0xFFCC8A4D)
        else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            // TalkBack reads the rank, name and score as one line.
            .semantics(mergeDescendants = true) {}
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = "#$rank",
            style = MaterialTheme.typography.titleLarge,
            color = medalColor,
            modifier = Modifier.padding(end = 16.dp),
        )
        Text(
            text = entry.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = entry.score.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
