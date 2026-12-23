package lu.ios.vitral.gallery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import lu.ios.vitral.Appearance
import lu.ios.vitral.GlassEffects
import lu.ios.vitral.VitralTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // A script can open a page as it wants it: `am start … --es page Knobs --es look dark`.
            var appearance by rememberSaveable { mutableStateOf(Appearance.entries.firstOrNull { it.name.equals(intent.getStringExtra("look"), true) } ?: Appearance.System) }
            val effects = GlassEffects.entries.firstOrNull { it.name.equals(intent.getStringExtra("effects"), true) } ?: GlassEffects.Best
            val isDark = appearance.isDark(isSystemInDarkTheme())
            LaunchedEffect(isDark) {
                val bars = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { isDark }
                enableEdgeToEdge(bars, bars)
            }
            VitralTheme(isDark, glassEffects = effects) {
                Gallery(
                    appearance = appearance,
                    onAppearanceChange = { appearance = it },
                    firstPage = GalleryPage.entries.firstOrNull { it.name.equals(intent.getStringExtra("page"), true) },
                    firstScroll = intent.getIntExtra("scroll", 0),
                )
            }
        }
    }
}
