package com.example.recipes.ui.screens.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recipes.RecipesApplication
import com.example.recipes.data.RecipesRepository
import com.example.recipes.model.Recipe
import com.example.recipes.model.RecipeSortOption
import com.example.recipes.ui.screens.details.DetailsUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RecipesViewModel(private val repository: RecipesRepository) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _selectedRecipeId = MutableStateFlow<Int?>(null)
    private val _isLoadingMore = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            var isFirstEmission = true
            repository.sortOptionStream
                .distinctUntilChanged()
                .collect { sortOption ->
                    refreshRecipes(sortOption = sortOption, force = !isFirstEmission)
                    isFirstEmission = false
                }
        }
    }
    val mainUiState: StateFlow<RecipeUiState> = combine(
        repository.recipesStream,
        repository.sortOptionStream,
        repository.showOnlySavedStream,
        _isLoading,
        _isLoadingMore,
        _errorMessage
    ) { flows ->
        @Suppress("UNCHECKED_CAST")
        val recipes = flows[0] as List<Recipe>
        val sortOption = flows[1] as RecipeSortOption
        val onlySaved = flows[2] as Boolean
        val loading = flows[3] as Boolean
        val loadingMore = flows[4] as Boolean
        val error = flows[5] as String?

        RecipeUiState(
            recipes = recipes,
            sortOption = sortOption,
            showOnlySaved = onlySaved,
            isLoading = loading && recipes.isEmpty(),
            isLoadingMore = loadingMore,
            errorMessage = if (recipes.isEmpty() && !onlySaved) error else null,
            snackBarMessage = if (recipes.isNotEmpty() && !onlySaved) error else null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = RecipeUiState(isLoading = true)
    )
    @OptIn(ExperimentalCoroutinesApi::class)
    val detailsUiState: StateFlow<DetailsUiState> = _selectedRecipeId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.getRecipeStream(id)
        }
        .map { DetailsUiState(recipe = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = DetailsUiState()
        )

    fun refreshRecipes(
        sortOption: RecipeSortOption = mainUiState.value.sortOption,
        force: Boolean = false
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            repository.refreshRecipes(sortOption = sortOption, forceRefresh = force)
                .onFailure { throwable ->
                    val message = when {
                        throwable is java.io.IOException ->
                            "Нет подключения к интернету. Проверьте сеть."
                        throwable.message?.contains("401") == true ->
                            "Неверный API-ключ. Проверьте настройки."
                        throwable.message?.contains("402") == true ->
                            "Дневной лимит запросов API исчерпан."
                        else ->
                            "Не удалось загрузить рецепты. Попробуйте позже."
                    }
                    _errorMessage.value = message
                }
            _isLoading.value = false
        }
    }
    fun selectSortOption(option: RecipeSortOption) {
        viewModelScope.launch { repository.saveSortOption(option) }
    }
    fun toggleShowOnlySaved() {
        viewModelScope.launch { repository.saveShowOnlySaved(!mainUiState.value.showOnlySaved) }
    }
    fun toggleBookmark(recipe: Recipe) {
        viewModelScope.launch { repository.toggleBookmark(recipe) }
    }
    fun selectRecipeId(recipeId: Int) {
        _selectedRecipeId.value = recipeId
    }
    fun loadMore() {
        if (_isLoadingMore.value || mainUiState.value.showOnlySaved) return

        viewModelScope.launch {
            _isLoadingMore.value = true
            repository.loadMoreRecipes(sortOption = mainUiState.value.sortOption)
                .onFailure { throwable ->
                    val message = if (throwable.message?.contains("402") == true) {
                        "Дневной лимит запросов API исчерпан."
                    } else {
                        "Не удалось загрузить ещё: проверьте подключение."
                    }
                    _errorMessage.value = message
                }
            _isLoadingMore.value = false
        }
    }
    fun clearErrorMessage() {
        _errorMessage.value = null
    }
    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as RecipesApplication)
                RecipesViewModel(repository = application.container.recipesRepository)
            }
        }
    }
}