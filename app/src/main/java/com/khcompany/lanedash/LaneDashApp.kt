package com.khcompany.lanedash

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.khcompany.lanedash.ads.AdManager
import com.khcompany.lanedash.game.Board
import com.khcompany.lanedash.game.GameCatalog
import com.khcompany.lanedash.game.GameSessionViewModel
import com.khcompany.lanedash.review.ReviewPrompter
import com.khcompany.lanedash.ui.screens.CarSelectScreen
import com.khcompany.lanedash.ui.screens.CitySelectScreen
import com.khcompany.lanedash.ui.screens.HighwayScreen
import com.khcompany.lanedash.ui.screens.HomeScreen
import com.khcompany.lanedash.ui.screens.LeaderboardScreen

private object Routes {
    const val HOME = "home"
    const val CITIES = "cities"
    const val CARS = "cars"
    const val GAME = "game"
    const val LEADERBOARD = "leaderboard"
}

@Composable
fun LaneDashApp(adManager: AdManager, modifier: Modifier = Modifier) {
    val navController: NavHostController = rememberNavController()
    val session: GameSessionViewModel = viewModel()
    val context = LocalContext.current
    val reviewPrompter = remember { ReviewPrompter(context) }

    NavHost(navController = navController, startDestination = Routes.HOME, modifier = modifier) {
        composable(Routes.HOME) {
            LaunchedEffect(Unit) { session.refreshDaily() }
            HomeScreen(
                daily = session.daily,
                highScore = session.highScore,
                // First time: pick a city and car. After that PLAY drives off with the saved ones.
                onPlay = {
                    session.beginNormalRun()
                    navController.navigate(if (session.hasSavedRide) Routes.GAME else Routes.CITIES)
                },
                challenge = session.todaysChallenge(),
                challengeBest = session.myBest(Board.challenge(session.todaysChallenge().dayKey)),
                bestStreak = session.bestStreak,
                onChallenge = {
                    session.beginChallenge()
                    navController.navigate(Routes.GAME)
                },
                onChangeRide = if (session.hasSavedRide) {
                    { navController.navigate(Routes.CITIES) }
                } else {
                    null
                },
            )
        }
        composable(Routes.CITIES) {
            CitySelectScreen(
                selectedCityId = session.selectedCityId,
                onSelect = { session.selectCity(it) },
                onNext = { navController.navigate(Routes.CARS) },
            )
        }
        composable(Routes.CARS) {
            CarSelectScreen(
                selectedCarId = session.selectedCarId,
                onSelect = { session.selectCar(it) },
                paint = session.selectedPaint,
                bestStreak = session.bestStreak,
                onSelectPaint = { session.selectPaint(it) },
                onStart = {
                    session.saveRide()
                    navController.navigate(Routes.GAME)
                },
            )
        }
        composable(Routes.GAME) {
            HighwayScreen(
                city = GameCatalog.cityById(session.runCityId),
                car = GameCatalog.carById(session.runCarId),
                challenge = session.activeChallenge,
                paint = session.selectedPaint,
                paintJustUnlocked = session.paintJustUnlocked,
                highScore = session.runBest,
                playsToday = session.playsToday,
                adManager = adManager,
                onScoreFinal = { session.reportScore(it) },
                onGameOverAndShouldShowInterstitial = { session.onGameOverAndShouldShowInterstitial() },
                onRecordRun = { score, seconds, nearMisses, fuel -> session.recordRun(score, seconds, nearMisses, fuel) },
                daily = session.daily,
                goalJustDone = session.goalJustDone,
                onMaybeAskReview = { activity, newBest -> reviewPrompter.maybeAsk(activity, session.gamesPlayed, newBest) },
                leaderboardRepository = session.leaderboardRepository,
                onSubmitScore = { name, boards, onFailed ->
                    session.submitToLeaderboard(
                        name,
                        boards,
                        onDone = { navController.navigate(Routes.LEADERBOARD) },
                        onFailed = onFailed,
                    )
                },
                onViewLeaderboard = {
                    session.clearJustSubmitted()
                    navController.navigate(Routes.LEADERBOARD)
                },
                onExit = {
                    navController.popBackStack(Routes.HOME, inclusive = false)
                },
            )
        }
        composable(Routes.LEADERBOARD) {
            LeaderboardScreen(
                repository = session.leaderboardRepository,
                initialTab = session.leaderboardTab,
                myBest = { session.myBest(it) },
                highlightName = session.justSubmittedName,
                highlightScore = session.lastRunScore,
                onHome = {
                    navController.popBackStack(Routes.HOME, inclusive = false)
                },
            )
        }
    }
}
