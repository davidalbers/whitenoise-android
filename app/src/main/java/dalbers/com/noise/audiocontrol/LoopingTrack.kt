package dalbers.com.noise.audiocontrol

import android.content.Context
import androidx.annotation.RawRes
import com.google.android.exoplayer2.C.CONTENT_TYPE_MUSIC
import com.google.android.exoplayer2.C.USAGE_MEDIA
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.SimpleExoPlayer
import com.google.android.exoplayer2.audio.AudioAttributes
import com.google.android.exoplayer2.source.ProgressiveMediaSource
import com.google.android.exoplayer2.upstream.DefaultDataSourceFactory
import com.google.android.exoplayer2.upstream.RawResourceDataSource
import com.google.android.exoplayer2.util.Util
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

interface LoopingTrack {
    fun play()

    fun pause()

    fun setVolume(volume: Float)

    fun release()
}

interface LoopingTrackFactory {
    fun create(
        @RawRes resource: Int,
    ): LoopingTrack
}

class ExoLoopingTrackFactory @Inject constructor(
    @ApplicationContext private val context: Context,
) : LoopingTrackFactory {
    override fun create(
        @RawRes resource: Int,
    ): LoopingTrack = ExoLoopingTrack(context, resource)
}

private class ExoLoopingTrack(
    context: Context,
    @RawRes resource: Int,
) : LoopingTrack {
    private val player: SimpleExoPlayer = SimpleExoPlayer.Builder(context).build()

    init {
        val mediaSource =
            Util.getUserAgent(context, context.packageName).let { userAgent ->
                ProgressiveMediaSource
                    .Factory(DefaultDataSourceFactory(context, userAgent))
                    .createMediaSource(RawResourceDataSource.buildRawResourceUri(resource))
            }

        player.audioAttributes =
            AudioAttributes
                .Builder()
                .setContentType(CONTENT_TYPE_MUSIC)
                .setUsage(USAGE_MEDIA)
                .build()
        player.repeatMode = Player.REPEAT_MODE_ALL
        player.prepare(mediaSource)
    }

    override fun play() {
        player.playWhenReady = true
    }

    override fun pause() {
        player.playWhenReady = false
    }

    override fun setVolume(volume: Float) {
        player.volume = volume
    }

    override fun release() = player.release()
}
