package app.p3rl

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.p3rl.model.*
import app.p3rl.ui.Palette
import app.p3rl.ui.Sfx
import app.p3rl.ui.StatsUpScreen
import app.p3rl.ui.rememberFonts

/** A few sample activities so the Stats Up screen can be tried out. */
val SampleActivities = listOf(
    Activity("Read a chapter", mapOf(Stat.Academics to 1)),
    Activity("Spoke up in class", mapOf(Stat.Courage to 2)),
    Activity("Went to the gym", mapOf(Stat.Charm to 1, Stat.Courage to 2)),
    Activity("Finished a project", mapOf(Stat.Charm to 3, Stat.Courage to 1, Stat.Academics to 3)),
)

/**
 * First milestone of the port: a bare home screen to log activities, and the Stats Up screen.
 * State is in memory only for now.
 */
@Composable
fun App(sfx: Sfx = Sfx.None) {
    var stats by remember { mutableStateOf(Stats(mapOf(Stat.Charm to 4, Stat.Courage to 12, Stat.Academics to 27))) }
    var playing by remember { mutableStateOf<StatsUpEvent?>(null) }
    val fonts = rememberFonts()

    Box(Modifier.fillMaxSize().background(Palette.Ink)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 48.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BasicText("SOCIAL STATS", style = TextStyle(fontFamily = fonts.display, fontSize = 28.sp, color = Color.White))
            for (s in Stat.entries) {
                val p = stats[s]
                BasicText(
                    "${s.label}  ·  Rank ${rankOf(p)} ${s.titles[rankOf(p) - 1]}  ·  $p pts",
                    style = TextStyle(fontFamily = fonts.body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Palette.of(s)),
                )
            }
            Spacer(Modifier.height(16.dp))
            for (a in SampleActivities) {
                Box(
                    Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                        .clickable(enabled = playing == null) {
                            val after = stats.plus(a)
                            playing = StatsUpEvent(stats, after, a)
                            stats = after
                        }
                        .padding(14.dp),
                ) {
                    BasicText(
                        a.name + "   " + a.points.entries.joinToString(" ") { "+${it.value} ${it.key.label}" },
                        style = TextStyle(fontFamily = fonts.bodyItalic, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color.White),
                    )
                }
            }
        }
        playing?.let { e -> StatsUpScreen(e, onDone = { playing = null }, sfx = sfx) }
    }
}
