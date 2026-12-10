package com.example.recipes.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.example.recipes.BuildConfig
import com.example.recipes.network.RecipesApiService
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "recipe_settings")

interface AppContainer {
    val recipesRepository: RecipesRepository
}

class AppDataContainer(private val context: Context) : AppContainer {
    private val baseUrl = "https://api.spoonacular.com/"
    private val apiKey = BuildConfig.SPOONACULAR_API_KEY

    private val json = Json {
        ignoreUnknownKeys = true
    }
    private val retrofit = Retrofit.Builder()
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .baseUrl(baseUrl)
        .build()
    private val retrofitService: RecipesApiService by lazy {
        retrofit.create(RecipesApiService::class.java)
    }
    override val recipesRepository: RecipesRepository by lazy {
        DefaultRecipesRepository(
            apiService = retrofitService,
            recipeDao = RecipeDatabase.getDatabase(context).recipeDao(),
            dataStore = context.dataStore,
            apiKey = apiKey
        )
    }
}