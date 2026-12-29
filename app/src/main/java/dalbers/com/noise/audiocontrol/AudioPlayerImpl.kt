package dalbers.com.noise.audiocontrol

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.RawRes
import javax.inject.Inject
import kotlin.math.PI
import kotlin.math.sin

const val PLAY_PAUSE_FADE_MILLIS = 1000L

const val CROSSFADE_MILLIS = PLAY_PAUSE_FADE_MILLIS

const val FADE_STEP_MILLIS = 20L

/** Stops a fade from jumping ahead to catch up after the main thread stalls. */
private const val MAX_FADE_STEP_MILLIS = 50L

interface AudioPlayer {
    fun setFile(
        @RawRes resource: Int,
    )

    fun play()

    fun pause(fade: Boolean = true)

    /** False as soon as [pause] is called, even though a fade out can still be heard. */
    fun isPlaying(): Boolean

    fun setVolume(
        volume: Float,
        fade: Boolean = false,
    )
}

class AudioPlayerImpl @Inject constructor(
    private val trackFactory: LoopingTrackFactory,
    looper: Looper,
) : AudioPlayer {
    private class Sound(
        val resource: Int,
        val track: LoopingTrack,
        val crossfade: Ramp,
    ) {
        /** Equal power curve. If this was linear, loudness would dip midway through a crossfade. */
        val crossfadeGain: Float get() = sin(crossfade.value * PI / 2).toFloat()
    }

    /** The selected sound is last. Any others are on their way out. */
    private val sounds = mutableListOf<Sound>()
    private var playing = false
    private val playPauseFade = Ramp(0f)
    private val volume = Ramp(1f)
    private var requestedVolume = 1f

    private val handler = Handler(looper)
    private var stepping = false
    private var lastStepAt = 0L
    private val stepRunnable =
        object : Runnable {
            override fun run() {
                val now = SystemClock.uptimeMillis()
                step((now - lastStepAt).coerceAtMost(MAX_FADE_STEP_MILLIS))
                lastStepAt = now
                stepping = isFading
                if (stepping) handler.postDelayed(this, FADE_STEP_MILLIS)
            }
        }

    private val isAudible get() = playing || playPauseFade.value > 0f

    private val isFading
        get() = playPauseFade.isMoving || volume.isMoving || (playing && sounds.any { it.crossfade.isMoving })

    override fun setFile(
        @RawRes resource: Int,
    ) {
        if (sounds.lastOrNull()?.resource == resource) return
        val stillFadingOut = sounds.firstOrNull { it.resource == resource }
        val sound = stillFadingOut ?: Sound(resource, trackFactory.create(resource), Ramp(0f))
        sounds.remove(sound)
        sounds.forEach { it.crossfade.moveTo(0f, CROSSFADE_MILLIS, distance = 1f) }
        sounds.add(sound)
        sound.crossfade.moveTo(1f, CROSSFADE_MILLIS, distance = 1f)
        if (!isAudible) finishCrossfade()
        applyVolumes()
        if (playing) {
            sound.track.play()
            startStepping()
        }
    }

    override fun play() {
        if (playing) return
        playing = true
        playPauseFade.moveTo(1f, PLAY_PAUSE_FADE_MILLIS, distance = 1f)
        volume.moveTo(requestedVolume, PLAY_PAUSE_FADE_MILLIS)
        applyVolumes()
        sounds.forEach { it.track.play() }
        startStepping()
    }

    override fun pause(fade: Boolean) {
        playing = false
        volume.stop()
        if (fade && isAudible) {
            playPauseFade.moveTo(0f, PLAY_PAUSE_FADE_MILLIS, distance = 1f)
            startStepping()
        } else {
            playPauseFade.snapTo(0f)
            finishPause()
        }
    }

    override fun isPlaying(): Boolean = playing

    override fun setVolume(
        volume: Float,
        fade: Boolean,
    ) {
        requestedVolume = volume
        when {
            !isAudible -> this.volume.snapTo(volume)
            !playing -> return // play() or finishPause() will apply it
            fade -> this.volume.moveTo(volume, PLAY_PAUSE_FADE_MILLIS)
            this.volume.isMoving -> this.volume.retarget(volume, PLAY_PAUSE_FADE_MILLIS)
            else -> this.volume.snapTo(volume)
        }
        applyVolumes()
        if (isFading) startStepping()
    }

    private fun startStepping() {
        if (stepping) return
        stepping = true
        lastStepAt = SystemClock.uptimeMillis()
        handler.postDelayed(stepRunnable, FADE_STEP_MILLIS)
    }

    private fun step(millis: Long) {
        playPauseFade.advance(millis)
        volume.advance(millis)
        if (playing) {
            sounds.forEach { it.crossfade.advance(millis) }
            releaseSounds { it !== sounds.last() && !it.crossfade.isMoving }
        }
        if (isAudible) applyVolumes() else finishPause()
    }

    private fun finishPause() {
        sounds.forEach { it.track.pause() }
        finishCrossfade()
        volume.snapTo(requestedVolume)
        applyVolumes()
    }

    private fun finishCrossfade() {
        releaseSounds { it !== sounds.last() }
        sounds.lastOrNull()?.crossfade?.snapTo(1f)
    }

    private fun releaseSounds(shouldRelease: (Sound) -> Boolean) {
        val released = sounds.filter(shouldRelease)
        sounds.removeAll(released)
        released.forEach { it.track.release() }
    }

    private fun applyVolumes() {
        sounds.forEach { it.track.setVolume(volume.value * playPauseFade.value * it.crossfadeGain) }
    }
}
