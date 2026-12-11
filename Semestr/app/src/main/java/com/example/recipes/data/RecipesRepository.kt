package com.example.recipes.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.recipes.model.Recipe
import com.example.recipes.model.RecipeSortOption
import com.example.recipes.network.RecipesApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface RecipesRepository {
    val recipesStream: Flow<List<Recipe>>
    val sortOptionStream: Flow<RecipeSortOption>
    val showOnlySavedStream: Flow<Boolean>

    suspend fun refreshRecipes(
        sortOption: RecipeSortOption,
        count: Int = 5,
        forceRefresh: Boolean = false
    ): Result<Unit>

    fun getRecipeStream(id: Int): Flow<Recipe?>
    suspend fun saveSortOption(option: RecipeSortOption)
    suspend fun saveShowOnlySaved(onlySaved: Boolean)
    suspend fun toggleBookmark(recipe: Recipe)
    suspend fun loadMoreRecipes(sortOption: RecipeSortOption, count: Int = 5): Result<Unit>
}

class DefaultRecipesRepository(
    private val apiService: RecipesApiService,
    private val recipeDao: RecipeDao,
    private val dataStore: DataStore<Preferences>,
    private val apiKey: String
) : RecipesRepository {

    private companion object {
        val SORT_OPTION = stringPreferencesKey("recipe_sort_option")
        val SHOW_ONLY_SAVED = booleanPreferencesKey("show_only_saved")
        val LAST_FETCH_TIME = longPreferencesKey("last_fetch_time")
        val LOADED_OFFSET = intPreferencesKey("loaded_offset")
        const val CACHE_TTL_MS = 30 * 60 * 1000L
    }

    override val sortOptionStream: Flow<RecipeSortOption> = dataStore.data.map { prefs ->
        val saved = prefs[SORT_OPTION]
        RecipeSortOption.entries.find { it.name == saved } ?: RecipeSortOption.RANDOM
    }

    override val showOnlySavedStream: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[SHOW_ONLY_SAVED] ?: false
    }

    override val recipesStream: Flow<List<Recipe>> = combine(
        recipeDao.getAllCachedRecipes(),
        recipeDao.getBookmarkedRecipes(),
        showOnlySavedStream
    ) { allCached, bookmarked, onlySaved ->
        if (onlySaved) bookmarked else allCached
    }

    override suspend fun refreshRecipes(
        sortOption: RecipeSortOption,
        count: Int,
        forceRefresh: Boolean
    ): Result<Unit> = runCatching {
        val prefs = dataStore.data.first()
        val lastFetch = prefs[LAST_FETCH_TIME] ?: 0L
        val isCacheFresh = (System.currentTimeMillis() - lastFetch) < CACHE_TTL_MS
        val loadedOffset = prefs[LOADED_OFFSET] ?: 0
        val hasCachedData = loadedOffset > 0 && recipeDao.getAllCachedRecipes().first().isNotEmpty()

        if (!forceRefresh && isCacheFresh && hasCachedData) {
            return@runCatching
        }
        val direction = when (sortOption) {
            RecipeSortOption.POPULARITY, RecipeSortOption.HEALTHINESS -> "desc"
            else -> "asc"
        }
        val response = apiService.getRecipes(
            apiKey = apiKey,
            sort = sortOption.apiValue,
            sortDirection = direction,
            number = count,
            offset = 0
        )
        val existingRecipes = recipeDao.getAllCachedRecipes().first().associateBy { it.id }
        val baseOrder = System.currentTimeMillis()

        val preparedRecipes = response.results.mapIndexed { index, recipe ->
            val existing = existingRecipes[recipe.id]
            recipe.prepareForCache(
                isAlreadySaved = existing?.isSaved == true,
                order = existing?.displayOrder ?: (baseOrder + index)
            )
        }
        recipeDao.updateNetworkCache(preparedRecipes)
        dataStore.edit {
            it[LAST_FETCH_TIME] = System.currentTimeMillis()
            it[LOADED_OFFSET] = response.results.size
        }
    }

    override fun getRecipeStream(id: Int): Flow<Recipe?> =
        recipeDao.getRecipe(id)

    override suspend fun saveSortOption(option: RecipeSortOption) {
        dataStore.edit { it[SORT_OPTION] = option.name }
    }

    override suspend fun saveShowOnlySaved(onlySaved: Boolean) {
        dataStore.edit { it[SHOW_ONLY_SAVED] = onlySaved }
    }

    override suspend fun toggleBookmark(recipe: Recipe) {
        if (recipe.isSaved) {
            recipeDao.removeBookmark(recipe.id)
        } else {
            val order = if (recipe.displayOrder == 0L) System.currentTimeMillis() else recipe.displayOrder
            recipeDao.insert(recipe.prepareForBookmark().copy(displayOrder = order))
        }
    }

    override suspend fun loadMoreRecipes(
        sortOption: RecipeSortOption,
        count: Int
    ): Result<Unit> = runCatching {
        val currentOffset = dataStore.data.first()[LOADED_OFFSET] ?: 0

        val direction = when (sortOption) {
            RecipeSortOption.POPULARITY, RecipeSortOption.HEALTHINESS -> "desc"
            else -> "asc"
        }

        val response = apiService.getRecipes(
            apiKey = apiKey,
            sort = sortOption.apiValue,
            sortDirection = direction,
            number = count,
            offset = currentOffset
        )

        val existingRecipes = recipeDao.getAllCachedRecipes().first().associateBy { it.id }
        val baseOrder = System.currentTimeMillis()

        val preparedRecipes = response.results.mapIndexed { index, recipe ->
            val existing = existingRecipes[recipe.id]
            recipe.prepareForCache(
                isAlreadySaved = existing?.isSaved == true,
                order = existing?.displayOrder ?: (baseOrder + index)
            )
        }

        recipeDao.insertAll(preparedRecipes)
        dataStore.edit {
            it[LOADED_OFFSET] = currentOffset + response.results.size
        }
    }
}