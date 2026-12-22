package com.kotoba.jlpt.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kotoba.jlpt.core.database.ReviewHistoryEntity
import com.kotoba.jlpt.core.database.StrokeEntity
import com.kotoba.jlpt.core.model.CardType
import com.kotoba.jlpt.core.model.LearningMode
import com.kotoba.jlpt.core.model.SessionOrder
import com.kotoba.jlpt.data.importer.CuratedContent
import com.kotoba.jlpt.feature.flashcards.FlashcardSessionScreen
import com.kotoba.jlpt.feature.home.TodayScreen
import com.kotoba.jlpt.feature.kanjidetail.KanjiDetailScreen
import com.kotoba.jlpt.feature.library.CustomDecksScreen
import com.kotoba.jlpt.feature.library.LibraryScreen
import com.kotoba.jlpt.feature.onboarding.OnboardingScreen
import com.kotoba.jlpt.feature.practice.HandwritingPracticeScreen
import com.kotoba.jlpt.feature.practice.PracticeHubScreen
import com.kotoba.jlpt.feature.progress.ProgressScreen
import com.kotoba.jlpt.feature.quiz.KanaPracticeScreen
import com.kotoba.jlpt.feature.quiz.MultipleChoiceQuizScreen
import com.kotoba.jlpt.feature.quiz.QuizBuilders
import com.kotoba.jlpt.feature.quiz.SimilarKanjiDrillScreen
import com.kotoba.jlpt.feature.settings.SettingsScreen
import com.kotoba.jlpt.feature.vocabulary.VocabDetailScreen
import com.kotoba.jlpt.feature.widgets.LockScreenSetupScreen
import com.kotoba.jlpt.feature.widgets.WidgetStudioScreen
import kotlinx.coroutines.launch

private object Routes {
    const val TODAY = "today"
    const val LIBRARY = "library"
    const val PRACTICE = "practice"
    const val PROGRESS = "progress"
    const val SETTINGS = "settings"
    const val FLASHCARDS = "flashcards"
    const val KANJI_DETAIL = "kanji/{id}"
    const val VOCAB_DETAIL = "vocab/{id}"
    const val WRITE_KANJI = "write/{id}"
    const val WRITE_KANA = "write_kana/{id}"
    const val KANA = "kana"
    const val CUSTOM_DECKS = "custom_decks"
    const val WIDGET_STUDIO = "widget_studio"
    const val LOCK_SCREEN = "lock_screen"
    const val SIMILAR_KANJI = "similar_kanji"
    const val QUIZ_VOCAB = "quiz_vocab/{count}"
    const val QUIZ_LISTENING = "quiz_listening"
    const val QUIZ_RADICAL = "quiz_radical"
    const val QUIZ_CONTEXT = "quiz_context"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val bottomTabs = listOf(
    BottomTab(Routes.TODAY, "Today", Icons.Rounded.WbSunny, Icons.Outlined.WbSunny),
    BottomTab(Routes.LIBRARY, "Library", Icons.Rounded.Book, Icons.Outlined.Book),
    BottomTab(Routes.PRACTICE, "Practice", Icons.Rounded.Edit, Icons.Outlined.Edit),
    BottomTab(Routes.PROGRESS, "Progress", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    BottomTab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
)

@Composable
fun KotobaApp(
    viewModel: KotobaViewModel,
    deepLinkPath: String?,
    onDeepLinkConsumed: () -> Unit,
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val todayState by viewModel.todayState.collectAsStateWithLifecycle()
    val allKanji by viewModel.allKanji.collectAsStateWithLifecycle()
    val n5Vocab by viewModel.n5Vocab.collectAsStateWithLifecycle()
    val n4Vocab by viewModel.n4Vocab.collectAsStateWithLifecycle()
    val n3Vocab by viewModel.n3Vocab.collectAsStateWithLifecycle()
    val decks by viewModel.decks.collectAsStateWithLifecycle()
    val reviewStates by viewModel.reviewStates.collectAsStateWithLifecycle()
    val dailyHistory by viewModel.dailyHistory.collectAsStateWithLifecycle()
    val writingProgress by viewModel.writingProgress.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val widgetConfigs by viewModel.widgetConfigs.collectAsStateWithLifecycle()
    val levelCounts by viewModel.levelCounts.collectAsStateWithLifecycle()
    val ttsAvail by viewModel.ttsAvailability.collectAsStateWithLifecycle()
    val flashcardState by viewModel.flashcardState.collectAsStateWithLifecycle()
    val snackbarEvent by viewModel.snackbarEvent.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarEvent) {
        val event = snackbarEvent ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = event.message,
            actionLabel = event.actionLabel,
        )
        if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
            event.onAction?.invoke()
        }
        viewModel.clearSnackbar()
    }

    if (!prefs.onboardingComplete) {
        OnboardingScreen(
            onComplete = { level, focus, dailyGoal ->
                viewModel.completeOnboarding(level, focus, dailyGoal)
            },
        )
        return
    }

    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val isTopLevel = bottomTabs.any { it.route == currentRoute }
    val useRail = LocalConfiguration.current.screenWidthDp >= 720

    // Handle widget deep links
    LaunchedEffect(deepLinkPath) {
        if (!deepLinkPath.isNullOrBlank()) {
            when {
                deepLinkPath.startsWith("kanji/") -> navController.navigate(deepLinkPath)
                deepLinkPath.startsWith("vocab/") -> navController.navigate(deepLinkPath)
                deepLinkPath.startsWith("write/") -> navController.navigate(deepLinkPath)
                deepLinkPath == "today" -> navController.navigate(Routes.TODAY) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                }
            }
            onDeepLinkConsumed()
        }
    }

    val reviewStateByCardId = remember(reviewStates) {
        reviewStates.groupBy { it.cardId }.mapValues { (_, list) ->
            list.maxByOrNull { it.lastReviewedAt } ?: list.first()
        }
    }

    val activeVocabPool = when (prefs.targetLevel.label) {
        "N4" -> n4Vocab
        "N3" -> n3Vocab
        else -> n5Vocab
    }

    val onNavigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        if (useRail && isTopLevel) {
            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                bottomTabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationRailItem(
                        selected = selected,
                        onClick = { onNavigateTab(tab.route) },
                        icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        }

        Scaffold(
            modifier = Modifier.weight(1f),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && isTopLevel) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onNavigateTab(tab.route) },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                NavHost(navController = navController, startDestination = Routes.TODAY) {
                    composable(Routes.TODAY) {
                        TodayScreen(
                            state = todayState,
                            onStartReview = { mode ->
                                viewModel.startFlashcardSession(mode, SessionOrder.DUE_FIRST)
                                navController.navigate(Routes.FLASHCARDS)
                            },
                            onOpenKanji = { id -> navController.navigate("kanji/$id") },
                            onOpenVocab = { id -> navController.navigate("vocab/$id") },
                            onOpenWriting = { id -> navController.navigate("write/$id") },
                            onOpenWidgetStudio = { navController.navigate(Routes.WIDGET_STUDIO) },
                            onOpenLibrary = { onNavigateTab(Routes.LIBRARY) },
                            onOpenKana = { navController.navigate(Routes.KANA) },
                            onOpenQuizzes = { onNavigateTab(Routes.PRACTICE) },
                            onSpeak = viewModel::speak,
                        )
                    }
                    composable(Routes.LIBRARY) {
                        LibraryScreen(
                            allKanji = allKanji,
                            n5Vocab = n5Vocab,
                            n4Vocab = n4Vocab,
                            n3Vocab = n3Vocab,
                            decks = decks,
                            reviewStates = reviewStateByCardId,
                            favoriteIds = favoriteIds,
                            showRomaji = prefs.showRomaji,
                            targetLevel = prefs.targetLevel,
                            onOpenKanji = { id -> navController.navigate("kanji/$id") },
                            onOpenVocab = { id -> navController.navigate("vocab/$id") },
                            onOpenCustomDecks = { navController.navigate(Routes.CUSTOM_DECKS) },
                            onSpeak = viewModel::speak,
                        )
                    }
                    composable(Routes.PRACTICE) {
                        PracticeHubScreen(
                            targetLevel = prefs.targetLevel,
                            onStartFlashcards = { mode, order ->
                                viewModel.startFlashcardSession(mode, order)
                                navController.navigate(Routes.FLASHCARDS)
                            },
                            onStartHandwriting = {
                                val firstId = todayState.todayKanji?.id ?: allKanji.firstOrNull()?.id
                                if (firstId != null) navController.navigate("write/$firstId")
                            },
                            onOpenKana = { navController.navigate(Routes.KANA) },
                            onOpenRadicalBuilder = { navController.navigate(Routes.QUIZ_RADICAL) },
                            onOpenSimilarKanji = { navController.navigate(Routes.SIMILAR_KANJI) },
                            onOpenReadingContext = { navController.navigate(Routes.QUIZ_CONTEXT) },
                            onOpenVocabQuiz = { count -> navController.navigate("quiz_vocab/$count") },
                            onOpenListeningQuiz = { navController.navigate(Routes.QUIZ_LISTENING) },
                            onOpenCustomDecks = { navController.navigate(Routes.CUSTOM_DECKS) },
                        )
                    }
                    composable(Routes.PROGRESS) {
                        ProgressScreen(
                            prefs = prefs,
                            dailyHistory = dailyHistory,
                            reviewStates = reviewStates,
                            writingProgress = writingProgress,
                            allKanji = allKanji,
                            levelCounts = levelCounts,
                            onUpdateTargetLevel = viewModel::updateTargetLevel,
                            onSetExamWindowDays = viewModel::setExamWindowDays,
                            onOpenKanji = { id -> navController.navigate("kanji/$id") },
                        )
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            prefs = prefs,
                            ttsAvailability = ttsAvail,
                            onUpdateTheme = viewModel::updateTheme,
                            onUpdateLevel = viewModel::updateTargetLevel,
                            onUpdateDailyGoals = viewModel::updateDailyGoals,
                            onUpdateRomaji = viewModel::updateRomaji,
                            onUpdateHints = viewModel::updateHints,
                            onUpdateHaptics = viewModel::updateHaptics,
                            onUpdateAudioSpeed = viewModel::updateAudioSpeed,
                            onTestAudio = { viewModel.speak("こんにちは") },
                            onInstallTtsVoice = viewModel::openInstallTtsVoice,
                            onOpenTtsSettings = viewModel::openTtsSettings,
                            onRefreshTts = viewModel::refreshTts,
                            onUpdateReminders = viewModel::updateReminders,
                            onOpenWidgetStudio = { navController.navigate(Routes.WIDGET_STUDIO) },
                            onOpenLockScreenSetup = { navController.navigate(Routes.LOCK_SCREEN) },
                            onExportBackup = viewModel::exportBackupJson,
                            onRestoreBackup = viewModel::restoreBackupJson,
                            onResetProgress = viewModel::resetProgress,
                        )
                    }
                    composable(Routes.FLASHCARDS) {
                        val st = flashcardState
                        if (st != null) {
                            FlashcardSessionScreen(
                                state = st,
                                onReveal = viewModel::revealFlashcard,
                                onRate = viewModel::rateFlashcard,
                                onUndo = viewModel::undoLastFlashcard,
                                onTogglePause = viewModel::togglePauseFlashcard,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onSpeak = viewModel::speak,
                                onOpenKanjiDetail = { id -> navController.navigate("kanji/$id") },
                                onOpenWriting = { id -> navController.navigate("write/$id") },
                                onExit = { navController.popBackStack() },
                            )
                        } else {
                            LaunchedEffect(Unit) { navController.popBackStack() }
                        }
                    }
                    composable(Routes.KANJI_DETAIL, listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                        val id = entry.arguments?.getString("id").orEmpty()
                        val kanji by viewModel.observeKanji(id).collectAsStateWithLifecycle(null)
                        val related by viewModel.observeVocabForKanji(kanji?.character ?: "___").collectAsStateWithLifecycle(emptyList())
                        val history by viewModel.observeCardHistory(id).collectAsStateWithLifecycle(emptyList<ReviewHistoryEntity>())
                        var strokes by remember(id) { mutableStateOf<List<StrokeEntity>>(emptyList()) }
                        LaunchedEffect(id) { strokes = viewModel.getStrokes(id) }
                        KanjiDetailScreen(
                            kanji = kanji,
                            strokes = strokes,
                            relatedVocab = related,
                            history = history,
                            isFavorite = id in favoriteIds,
                            showRomaji = prefs.showRomaji,
                            onBack = { navController.popBackStack() },
                            onToggleFavorite = { viewModel.toggleFavorite(id, CardType.KANJI) },
                            onSpeak = viewModel::speak,
                            onPracticeWrite = { navController.navigate("write/$id") },
                            onPinToWidget = viewModel::pinKanjiToWidgets,
                            onOpenVocab = { vid -> navController.navigate("vocab/$vid") },
                            onOpenSimilarKanji = { ch ->
                                scope.launch {
                                    viewModel.getKanjiByChar(ch)?.let { navController.navigate("kanji/${it.id}") }
                                }
                            },
                        )
                    }
                    composable(Routes.VOCAB_DETAIL, listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                        val id = entry.arguments?.getString("id").orEmpty()
                        val vocab by viewModel.observeVocab(id).collectAsStateWithLifecycle(null)
                        VocabDetailScreen(
                            vocab = vocab,
                            isFavorite = id in favoriteIds,
                            showRomaji = prefs.showRomaji,
                            onBack = { navController.popBackStack() },
                            onToggleFavorite = { viewModel.toggleFavorite(id, CardType.VOCAB) },
                            onSpeak = viewModel::speak,
                            onOpenKanjiChar = { ch ->
                                scope.launch {
                                    viewModel.getKanjiByChar(ch)?.let { navController.navigate("kanji/${it.id}") }
                                }
                            },
                        )
                    }
                    composable(Routes.WRITE_KANJI, listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                        val id = entry.arguments?.getString("id").orEmpty()
                        val kanji by viewModel.observeKanji(id).collectAsStateWithLifecycle(null)
                        var strokes by remember(id) { mutableStateOf<List<StrokeEntity>>(emptyList()) }
                        LaunchedEffect(id) { strokes = viewModel.getStrokes(id) }
                        HandwritingPracticeScreen(
                            charId = id,
                            character = kanji?.character.orEmpty(),
                            meaning = kanji?.primaryMeaning.orEmpty(),
                            reading = kanji?.primaryReading.orEmpty(),
                            strokes = strokes,
                            initialStrictness = prefs.validationStrictness,
                            onStrictnessChanged = viewModel::updateStrictness,
                            onSpeak = viewModel::speak,
                            onCompleted = { ev, acc -> viewModel.recordWritingCompleted(id, ev, acc) },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(Routes.WRITE_KANA, listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                        val id = entry.arguments?.getString("id").orEmpty()
                        val kana = remember(id) { (CuratedContent.hiragana + CuratedContent.katakana).firstOrNull { it.id == id } }
                        val strokeKey = remember(kana) { kana?.let { "kana_${String.format("%05x", it.character[0].code)}" }.orEmpty() }
                        var strokes by remember(strokeKey) { mutableStateOf<List<StrokeEntity>>(emptyList()) }
                        LaunchedEffect(strokeKey) { if (strokeKey.isNotBlank()) strokes = viewModel.getStrokes(strokeKey) }
                        HandwritingPracticeScreen(
                            charId = strokeKey,
                            character = kana?.character.orEmpty(),
                            meaning = kana?.romaji?.uppercase().orEmpty(),
                            reading = kana?.character.orEmpty(),
                            strokes = strokes,
                            initialStrictness = prefs.validationStrictness,
                            onStrictnessChanged = viewModel::updateStrictness,
                            onSpeak = viewModel::speak,
                            onCompleted = { ev, acc -> viewModel.recordWritingCompleted(strokeKey, ev, acc) },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(Routes.KANA) {
                        KanaPracticeScreen(
                            onSpeak = viewModel::speak,
                            onPracticeWrite = { kana -> navController.navigate("write_kana/${kana.id}") },
                            onStartKanaFlashcards = {
                                viewModel.startFlashcardSession(LearningMode.KANA_RECOGNITION, SessionOrder.SHUFFLED)
                                navController.navigate(Routes.FLASHCARDS)
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(Routes.SIMILAR_KANJI) {
                        SimilarKanjiDrillScreen(
                            allKanji = allKanji,
                            onOpenKanji = { id -> navController.navigate("kanji/$id") },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(Routes.QUIZ_VOCAB, listOf(navArgument("count") { type = NavType.IntType })) { entry ->
                        val count = entry.arguments?.getInt("count") ?: 10
                        val qs = remember(activeVocabPool, count) { QuizBuilders.buildVocabQuiz(activeVocabPool, count) }
                        MultipleChoiceQuizScreen("Vocabulary Quiz", qs, false, viewModel::speak) { navController.popBackStack() }
                    }
                    composable(Routes.QUIZ_LISTENING) {
                        val qs = remember(activeVocabPool) { QuizBuilders.buildVocabQuiz(activeVocabPool, 10) }
                        MultipleChoiceQuizScreen("Listening Quiz", qs, true, viewModel::speak) { navController.popBackStack() }
                    }
                    composable(Routes.QUIZ_RADICAL) {
                        val qs = remember(allKanji) { QuizBuilders.buildRadicalQuiz(allKanji, 10) }
                        MultipleChoiceQuizScreen("Radical Builder", qs, false, viewModel::speak) { navController.popBackStack() }
                    }
                    composable(Routes.QUIZ_CONTEXT) {
                        val qs = remember { QuizBuilders.buildContextQuiz() }
                        MultipleChoiceQuizScreen("Reading in Context", qs, false, viewModel::speak) { navController.popBackStack() }
                    }
                    composable(Routes.CUSTOM_DECKS) {
                        CustomDecksScreen(
                            customDecks = decks.filter { !it.isBuiltIn },
                            onCreateDeck = viewModel::createCustomDeck,
                            onRenameDeck = viewModel::renameCustomDeck,
                            onDeleteDeck = viewModel::deleteCustomDeck,
                            onAddCustomCard = viewModel::addCustomCard,
                            onImportCsv = viewModel::importCsv,
                            onExportCsv = viewModel::exportCsv,
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(Routes.WIDGET_STUDIO) {
                        WidgetStudioScreen(
                            configs = widgetConfigs,
                            decks = decks,
                            defaultTheme = prefs.defaultWidgetTheme,
                            defaultInterval = prefs.defaultWidgetInterval,
                            onSaveDefaultsAndApply = viewModel::applyWidgetSettings,
                            onRotateAllNow = viewModel::rotateAllWidgetsNow,
                            onOpenLockScreenSetup = { navController.navigate(Routes.LOCK_SCREEN) },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(Routes.LOCK_SCREEN) {
                        LockScreenSetupScreen(
                            notificationAlternativeEnabled = prefs.lockScreenNotificationEnabled,
                            onToggleNotificationAlternative = viewModel::updateLockScreenNotification,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}
