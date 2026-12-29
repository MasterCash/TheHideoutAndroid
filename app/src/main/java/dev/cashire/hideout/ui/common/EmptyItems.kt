package dev.cashire.hideout.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import dev.cashire.hideout.compose.theme.White

@Composable
fun EmptyText(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier.fillMaxSize()
    ) {

        Text(text = text, modifier = Modifier.align(Alignment.Center), style = MaterialTheme.typography.caption, textAlign = TextAlign.Center, color = White)
    }
}