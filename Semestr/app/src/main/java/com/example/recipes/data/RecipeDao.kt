package com.example.recipes.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.recipes.model.Recipe
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recipe: Recipe)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(recipes: List<Recipe>)

    @Query("SELECT * FROM recipes ORDER BY displayOrder ASC")
    fun getAllCachedRecipes(): Flow<List<Recipe>>

    @Query("SELECT * FROM recipes WHERE isSaved = 1 ORDER BY displayOrder ASC")
    fun getBookmarkedRecipes(): Flow<List<Recipe>>

    @Query("SELECT * FROM recipes WHERE id = :id")
    fun getRecipe(id: Int): Flow<Recipe?>

    @Query("UPDATE recipes SET isSaved = 0 WHERE id = :id")
    suspend fun removeBookmark(id: Int)

    @Query("DELETE FROM recipes WHERE isSaved = 0")
    suspend fun clearUnbookmarkedCache()

    @Transaction
    suspend fun updateNetworkCache(freshRecipes: List<Recipe>) {
        clearUnbookmarkedCache()
        insertAll(freshRecipes)
    }
}