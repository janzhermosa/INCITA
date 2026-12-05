package app.p3rl

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import app.p3rl.model.*
import app.p3rl.ui.StatsUpScreen
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

/**
 * Renders the Stats Up screen offscreen at 60 fps and writes every frame as a PNG, for screenshots and for checking
 * the motion frame by frame. Usage: renderStatsUp <outDir>
 */
fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "frames").apply { mkdirs() }
    val scenarios = mapOf(
        "rankup" to Activity("Finished a project", mapOf(Stat.Charm to 3, Stat.Courage to 1, Stat.Academics to 3)),
        "statsup" to Activity("Went to the gym", mapOf(Stat.Charm to 1, Stat.Courage to 2)),
    )
    val start = Stats(mapOf(Stat.Charm to 4, Stat.Courage to 12, Stat.Academics to 27))
    for ((name, act) in scenarios) {
        val dir = File(out, name).apply { mkdirs() }
        val event = StatsUpEvent(start, start.plus(act), act)
        val scene = ImageComposeScene(390 * 2, 844 * 2, Density(2f)) {
            StatsUpScreen(event, onDone = {})
        }
        try {
            val frameNs = 1_000_000_000L / 60
            for (f in 0..(60 * 5)) {
                val img = scene.render(f * frameNs)
                val png = img.encodeToData(EncodedImageFormat.PNG) ?: continue
                File(dir, "f%04d.png".format(f)).writeBytes(png.bytes)
            }
        } finally {
            scene.close()
        }
        println("wrote ${dir.absolutePath}")
    }
}
