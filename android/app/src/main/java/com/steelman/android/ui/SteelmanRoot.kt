package com.steelman.android.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private object Route {
    const val Discover = "discover"
    const val Browse = "browse"
    const val Answer = "answer"
    const val NewQuestion = "new-question"
    const val Rules = "rules"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SteelmanRoot(viewModel: SteelmanViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: Route.Discover
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.notice) {
        val message = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeNotice()
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (route) {
                            Route.Browse -> "Questions"
                            Route.Answer -> "Answer"
                            Route.NewQuestion -> "New question"
                            Route.Rules -> "Steelmanning rules"
                            else -> "Steelman"
                        },
                    )
                },
                navigationIcon = {
                    if (route != Route.Discover) {
                        IconButton(onClick = {
                            if (!navController.popBackStack()) navController.navigate(Route.Discover)
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (route == Route.Discover) {
                        IconButton(onClick = { navController.navigate(Route.Browse) }) {
                            Icon(Icons.Default.QuestionAnswer, contentDescription = "Browse questions")
                        }
                        IconButton(onClick = { navController.navigate(Route.Answer) }) {
                            Icon(Icons.Default.AddComment, contentDescription = "Submit an answer")
                        }
                        IconButton(onClick = { navController.navigate(Route.Rules) }) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Steelmanning rules")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            if (route == Route.Browse) {
                FloatingActionButton(onClick = { navController.navigate(Route.NewQuestion) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add question")
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Route.Discover,
            modifier = Modifier,
        ) {
            composable(Route.Discover) {
                DiscoverScreen(uiState, playback, viewModel, padding)
            }
            composable(Route.Browse) {
                BrowseScreen(
                    state = uiState,
                    contentPadding = padding,
                    onSelect = { questionId ->
                        viewModel.selectQuestion(questionId)
                        navController.navigate(Route.Discover) {
                            popUpTo(Route.Discover) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(Route.Answer) {
                AnswerScreen(uiState, viewModel, padding)
            }
            composable(Route.NewQuestion) {
                NewQuestionScreen(
                    state = uiState,
                    contentPadding = padding,
                    onSave = { prompt, a, b, detail, category ->
                        if (viewModel.addQuestion(prompt, a, b, detail, category)) {
                            navController.navigate(Route.Discover) {
                                popUpTo(Route.Discover) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    },
                )
            }
            composable(Route.Rules) {
                RulesScreen(padding)
            }
        }
    }
}
