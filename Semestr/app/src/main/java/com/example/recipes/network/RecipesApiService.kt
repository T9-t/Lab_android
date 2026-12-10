package com.example.recipes.network

import com.example.recipes.model.RecipesResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface RecipesApiService {
    @GET("recipes/complexSearch")
    suspend fun getRecipes(
        @Query("apiKey") apiKey: String,
        @Query("sort") sort: String,
        @Query("sortDirection") sortDirection: String = "asc",
        @Query("number") number: Int = 5,
        @Query("offset") offset: Int = 0,
        @Query("addRecipeInformation") addRecipeInformation: Boolean = true,
        @Query("fillIngredients") fillIngredients: Boolean = true,
        @Query("instructionsRequired") instructionsRequired: Boolean = true
    ): RecipesResponse
}