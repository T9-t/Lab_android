package com.example.recipes.ui.screens.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.text.HtmlCompat
import coil.compose.AsyncImage
import com.example.recipes.R

@Composable
fun DetailsScreen(
    uiState: DetailsUiState,
    modifier: Modifier = Modifier
) {
    val recipe = uiState.recipe ?: return

    val cleanSummary = remember(recipe.summary) {
        HtmlCompat.fromHtml(recipe.summary, HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()
    }
    val cleanInstructions = remember(recipe.formattedInstructions) {
        HtmlCompat.fromHtml(recipe.formattedInstructions, HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AsyncImage(
            model = recipe.image,
            contentDescription = recipe.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(16.dp))
        )
        Text(
            text = recipe.title,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(R.string.recipe_details_info, recipe.readyInMinutes, recipe.servings),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        if (cleanSummary.isNotBlank()) {
            Text(text = stringResource(R.string.section_summary), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(text = cleanSummary, fontSize = 14.sp)
        }
        Text(text = stringResource(R.string.section_ingredients), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(text = recipe.formattedIngredients, fontSize = 14.sp)
        Text(text = stringResource(R.string.section_instructions), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(text = cleanInstructions, fontSize = 14.sp)
    }
}