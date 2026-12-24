package io.github.fabiannxt.kreuzwortraetsel.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fabiannxt.kreuzwortraetsel.R

@Composable
fun Kopf(titel: String, zurueck: (() -> Unit)?, knoepfe: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (zurueck != null) Bildknopf(R.drawable.ic_zurueck, "Zurück", zurueck)
        Text(
            titel, Modifier.weight(1f).padding(horizontal = if (zurueck == null) 16.dp else 4.dp).semantics { heading() },
            color = Farben.tinte, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
            fontSize = if (zurueck == null) 26.sp else 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        knoepfe()
    }
}

@Composable
fun Bildknopf(@DrawableRes bild: Int, text: String, aktion: () -> Unit) {
    IconButton(onClick = aktion) { Icon(painterResource(bild), contentDescription = text, tint = Farben.tinte) }
}

@Composable
fun InfoFenster(titel: String, text: String, zu: () -> Unit) {
    AlertDialog(
        onDismissRequest = zu,
        title = { Text(titel, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
        text = { Text(text, Modifier.verticalScroll(rememberScrollState()), fontSize = 15.sp, lineHeight = 21.sp) },
        confirmButton = { TextButton(onClick = zu) { Text("Alles klar") } },
    )
}
