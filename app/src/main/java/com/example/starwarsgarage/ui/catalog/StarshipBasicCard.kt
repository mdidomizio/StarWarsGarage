package com.example.starwarsgarage.ui.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.starwarsgarage.domain.model.Starship
import com.example.starwarsgarage.ui.GarageImage
import com.example.starwarsgarage.ui.theme.starJediFontFamily

@Composable
fun StarshipBasicCard(
    starship: Starship,
    isFavorite: Boolean,
    onToggleFavourite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .padding(8.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GarageImage(
                name = starship.name,
                imageUrl = starship.image,
                modifier = Modifier
                    .size(100.dp)
                    .clip(
                        RoundedCornerShape(
                            topEnd = 0.dp,
                            topStart = 12.dp,
                            bottomEnd = 0.dp,
                            bottomStart = 12.dp
                        )
                    )
            )
            Spacer(modifier = Modifier.width(16.dp))
            // Takes only the space that is left, so that a long name cannot run under the button.
            Text(
                text = starship.name.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = starJediFontFamily,
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            )
            FavoriteIconButton(
                isFavorite = isFavorite,
                onToggleFavourite = onToggleFavourite,
                modifier = Modifier
                    .align(Alignment.Top)
                    .padding(8.dp)
            )
        }
    }
}
