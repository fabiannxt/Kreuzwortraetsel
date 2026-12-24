package io.github.fabiannxt.kreuzwortraetsel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import io.github.fabiannxt.kreuzwortraetsel.kern.Design
import io.github.fabiannxt.kreuzwortraetsel.ui.AppDesign
import io.github.fabiannxt.kreuzwortraetsel.ui.EinstellungenSeite
import io.github.fabiannxt.kreuzwortraetsel.ui.Farben
import io.github.fabiannxt.kreuzwortraetsel.ui.ListenSeite
import io.github.fabiannxt.kreuzwortraetsel.ui.SpielSeite

class MainActivity : ComponentActivity() {
    private val core: AppCore by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val dunkel = when (core.einstellungen.design) {
                Design.SYSTEM -> isSystemInDarkTheme()
                Design.HELL -> false
                Design.DUNKEL -> true
            }
            LaunchedEffect(dunkel) {
                val klar = android.graphics.Color.TRANSPARENT
                val stil = if (dunkel) SystemBarStyle.dark(klar) else SystemBarStyle.light(klar, klar)
                enableEdgeToEdge(stil, stil)
            }
            AppDesign(dunkel) {
                BackHandler(enabled = core.seite != Seite.LISTE) { core.zurueck() }
                Box(Modifier.fillMaxSize().background(Farben.papier)) {
                    Crossfade(core.seite, animationSpec = tween(180), label = "Seite") { seite ->
                        when (seite) {
                            Seite.LISTE -> ListenSeite(core)
                            Seite.SPIEL -> SpielSeite(core)
                            Seite.EINSTELLUNGEN -> EinstellungenSeite(core)
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        core.sichtbar(true)
    }

    override fun onStop() {
        super.onStop()
        core.sichtbar(false)
    }
}
