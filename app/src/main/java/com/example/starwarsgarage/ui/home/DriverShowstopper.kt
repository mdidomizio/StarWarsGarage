package com.example.starwarsgarage.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starwarsgarage.R
import com.example.starwarsgarage.ui.GarageImage
import com.example.starwarsgarage.ui.theme.starJediFontFamily

@Composable
fun DriverShowstopper(
    modifier: Modifier = Modifier
) {
    BaseShowstopper(
        modifier = modifier,
        title = stringResource(id = R.string.showstopper_driver_title),
        imageContent = {
            GarageImage(
                name = stringResource(id = R.string.showstopper_driver_name),
                imageUrl = "https://lumiere-a.akamaihd.net/v1/images/han-solo-main_a4c8ff79.jpeg",
                modifier = Modifier
                    .size(150.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        },
        textContent = {
            Text(
                text = stringResource(id = R.string.showstopper_driver_name),
                fontSize = 20.sp,
                fontFamily = starJediFontFamily,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(
                    horizontal = 16.dp,
                    vertical = 8.dp
                )
            )
        }
    )
}
