package app.p3rl.ui

/** Sound cues the Stats Up screen fires. Platforms plug in their own players; the default is silent. */
fun interface Sfx {
    enum class Cue { Hit, RankUp, Close }

    fun play(cue: Cue)

    companion object {
        val None = Sfx { }
    }
}
