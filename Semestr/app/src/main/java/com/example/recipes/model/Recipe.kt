package com.example.recipes.model

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import androidx.annotation.StringRes
import com.example.recipes.R

@Serializable
@Entity(tableName = "recipes")
data class Recipe(
    @PrimaryKey
    val id: Int,
    val title: String,
    val image: String? = null,
    val readyInMinutes: Int = 0,
    val servings: Int = 0,
    val summary: String = "",
    val instructions: String? = null,

    @Ignore
    val extendedIngredients: List<IngredientItem> = emptyList(),

    @Ignore
    val analyzedInstructions: List<AnalyzedInstructionItem> = emptyList(),

    @Transient
    val savedIngredientsText: String = "",

    @Transient
    val savedInstructionsText: String = "",

    @Transient
    val isSaved: Boolean = false,

    @Transient
    val displayOrder: Long = 0L
) {
    constructor(
        id: Int,
        title: String,
        image: String?,
        readyInMinutes: Int,
        servings: Int,
        summary: String,
        instructions: String?,
        savedIngredientsText: String,
        savedInstructionsText: String,
        isSaved: Boolean,
        displayOrder: Long
    ) : this(
        id = id,
        title = title,
        image = image,
        readyInMinutes = readyInMinutes,
        servings = servings,
        summary = summary,
        instructions = instructions,
        extendedIngredients = emptyList(),
        analyzedInstructions = emptyList(),
        savedIngredientsText = savedIngredientsText,
        savedInstructionsText = savedInstructionsText,
        isSaved = isSaved,
        displayOrder = displayOrder
    )

    val cleanSummary: String
        get() = summary.replace(Regex("<.*?>"), "")

    val formattedIngredients: String
        get() = savedIngredientsText.ifEmpty {
            if (extendedIngredients.isNotEmpty()) {
                extendedIngredients.joinToString("\n") { "• ${it.original}" }
            } else {
                "Ингредиенты не указаны"
            }
        }

    val formattedInstructions: String
        get() = savedInstructionsText.ifEmpty {
            analyzedInstructions
                .firstOrNull()
                ?.steps
                ?.joinToString("\n\n") { "${it.number}. ${it.step}" }
                ?.takeIf { it.isNotBlank() }
                ?: instructions?.takeIf { it.isNotBlank() }
                ?: "Инструкция отсутствует"
        }

    fun prepareForBookmark(): Recipe = copy(
        savedIngredientsText = formattedIngredients,
        savedInstructionsText = formattedInstructions,
        isSaved = true
    )

    fun prepareForCache(isAlreadySaved: Boolean, order: Long): Recipe = copy(
        savedIngredientsText = formattedIngredients,
        savedInstructionsText = formattedInstructions,
        isSaved = isAlreadySaved,
        displayOrder = order
    )
}

@Serializable
data class RecipesResponse(
    val results: List<Recipe>
)

@Serializable
data class IngredientItem(
    val original: String
)

@Serializable
data class AnalyzedInstructionItem(
    val steps: List<StepItem> = emptyList()
)

@Serializable
data class StepItem(
    val number: Int,
    val step: String
)

enum class RecipeSortOption(@StringRes val labelRes: Int, val apiValue: String) {
    RANDOM(R.string.sort_random, "random"),
    POPULARITY(R.string.sort_popularity, "popularity"),
    TIME(R.string.sort_time, "time"),
    HEALTHINESS(R.string.sort_healthiness, "healthiness"),
    CALORIES(R.string.sort_calories, "calories")
}