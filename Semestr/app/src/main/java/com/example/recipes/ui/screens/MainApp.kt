package com.example.recipes.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.recipes.R
import com.example.recipes.model.RecipeSortOption
import com.example.recipes.ui.screens.main.RecipesViewModel
import com.example.recipes.ui.screens.main.RecipesScreen
import com.example.recipes.ui.screens.details.DetailsScreen
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState

enum class Screens {
    RecipesScreen,
    DetailsScreen
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreensAppBar(
    modifier: Modifier = Modifier,
    currentScreen: Screens,
    canNavigateBack: Boolean,
    navigateUp: () -> Unit,
    showOnlySaved: Boolean = false,
    onToggleOnlySaved: () -> Unit = {},
    currentSortOption: RecipeSortOption = RecipeSortOption.RANDOM,
    onSortSelected: (RecipeSortOption) -> Unit = {},
    recipeTitle: String = "",
    isRecipeSaved: Boolean = false,
    onBookmarkClick: () -> Unit = {}
) {
    var showSortMenu by rememberSaveable { mutableStateOf(false) }

    val titleText = when (currentScreen) {
        Screens.RecipesScreen -> if (showOnlySaved) stringResource(R.string.saved_recipes_title) else stringResource(R.string.app_name)
        Screens.DetailsScreen -> recipeTitle.ifEmpty { stringResource(R.string.default_recipe_title) }
    }

    TopAppBar(
        modifier = modifier,
        title = {
            Text(
                text = titleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Bold
            )
        },
        navigationIcon = {
            if (canNavigateBack) {
                IconButton(onClick = navigateUp) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_button)
                    )
                }
            }
        },
        actions = {
            when (currentScreen) {
                Screens.RecipesScreen -> {
                    IconButton(onClick = onToggleOnlySaved) {
                        Icon(
                            imageVector = if (showOnlySaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(R.string.only_saved_desc),
                            tint = if (showOnlySaved) MaterialTheme.colorScheme.primary else LocalContentColor.current
                        )
                    }
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.List,
                                contentDescription = stringResource(R.string.sort_filter_desc)
                            )
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            RecipeSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(option.labelRes),
                                            fontWeight = if (option == currentSortOption) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        onSortSelected(option)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
                Screens.DetailsScreen -> {
                    IconButton(onClick = onBookmarkClick) {
                        Icon(
                            imageVector = if (isRecipeSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(R.string.add_to_bookmarks_desc),
                            tint = if (isRecipeSaved) MaterialTheme.colorScheme.primary else LocalContentColor.current
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun MainApp(
    viewModel: RecipesViewModel = viewModel(factory = RecipesViewModel.Factory),
    navController: NavHostController = rememberNavController()
) {
    val mainState by viewModel.mainUiState.collectAsState()
    val detailsState by viewModel.detailsUiState.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Screens.RecipesScreen.name
    val currentScreen = if (currentRoute.startsWith(Screens.DetailsScreen.name)) {
        Screens.DetailsScreen
    } else {
        Screens.RecipesScreen
    }
    val selectedRecipe = detailsState.recipe
    val snackBarHostState = remember { SnackbarHostState() }

    LaunchedEffect(mainState.snackBarMessage) {
        mainState.snackBarMessage?.let { message ->
            snackBarHostState.showSnackbar(message)
            viewModel.clearErrorMessage()
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackBarHostState) },
        topBar = {
            ScreensAppBar(
                currentScreen = currentScreen,
                canNavigateBack = navController.previousBackStackEntry != null,
                navigateUp = { navController.navigateUp() },
                showOnlySaved = mainState.showOnlySaved,
                onToggleOnlySaved = { viewModel.toggleShowOnlySaved() },
                currentSortOption = mainState.sortOption,
                onSortSelected = { viewModel.selectSortOption(it) },
                recipeTitle = selectedRecipe?.title ?: "",
                isRecipeSaved = selectedRecipe?.isSaved ?: false,
                onBookmarkClick = { selectedRecipe?.let { viewModel.toggleBookmark(it) } }
            )
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screens.RecipesScreen.name,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screens.RecipesScreen.name) {
                RecipesScreen(
                    uiState = mainState,
                    onRecipeClick = { recipe ->
                        navController.navigate("${Screens.DetailsScreen.name}/${recipe.id}")
                    },
                    onBookmarkClick = { viewModel.toggleBookmark(it) },
                    onRetry = { viewModel.refreshRecipes(force = true) },
                    onLoadMore = { viewModel.loadMore() }
                )
            }
            composable(
                route = "${Screens.DetailsScreen.name}/{recipeId}",
                arguments = listOf(
                    navArgument("recipeId") { type = NavType.IntType }
                )
            ) { entry ->
                val recipeId = entry.arguments?.getInt("recipeId") ?: return@composable
                LaunchedEffect(recipeId) {
                    viewModel.selectRecipeId(recipeId)
                }
                DetailsScreen(uiState = detailsState)
            }
        }
    }
}