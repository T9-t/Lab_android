package com.example.recipes.ui.screens.main

import com.example.recipes.model.Recipe
import com.example.recipes.model.RecipeSortOption

data class RecipeUiState(
    val recipes: List<Recipe> = emptyList(),
    val sortOption: RecipeSortOption = RecipeSortOption.RANDOM,
    val showOnlySaved: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val snackBarMessage: String? = null
)