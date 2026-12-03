package com.cineasy.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Etichetta doppia: italiano sopra, cinese sotto. */
@Composable
fun Bi(label: String, zh: String, color: Color = Ancient.Ink) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = color)
        Text(zh, fontSize = 12.sp, color = color.copy(alpha = 0.85f))
    }
}

@Composable
fun BiButton(label: String, zh: String, modifier: Modifier = Modifier, enabled: Boolean = true,
             container: Color = MaterialTheme.colorScheme.primary, onClick: () -> Unit) {
    Button(
        onClick = onClick, modifier = modifier, enabled = enabled,
        shape = MaterialTheme.shapes.large,
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = Ancient.Paper),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    ) { Bi(label, zh, Ancient.Paper) }
}

@Composable
fun BiOutlined(label: String, zh: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)) { Bi(label, zh, Ancient.Ink) }
}

@Composable
fun SoftCard(modifier: Modifier = Modifier, color: Color = Ancient.Paper, content: @Composable () -> Unit) {
    Card(
        modifier = modifier, shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) { Column(Modifier.padding(18.dp)) { content() } }
}
