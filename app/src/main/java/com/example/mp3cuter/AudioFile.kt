package com.example.mp3cuter

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class AudioFile(
    val id: Long,
    val fileName: String,
    val artist: String,
    val duration: String,
    val filePath: String,
    val iconType: IconType = IconType.MUSIC
) : Parcelable

@Parcelize
enum class IconType : Parcelable {
    MUSIC,
    AUDIO_FILE,
    SHAPE,
    LIGHTS,
    RECORD
}

object AudioFileIconHelper {
    fun getIconResource(iconType: IconType): Int {
        return when (iconType) {
            IconType.MUSIC -> R.drawable.ic_music_note
            IconType.AUDIO_FILE -> R.drawable.ic_audio_file
            IconType.SHAPE -> R.drawable.ic_shape
            IconType.LIGHTS -> R.drawable.ic_lights
            IconType.RECORD -> R.drawable.ic_record
        }
    }

    fun getIconBackground(iconType: IconType): Int {
        return when (iconType) {
            IconType.MUSIC -> R.drawable.icon_background_blue
            IconType.AUDIO_FILE -> R.drawable.icon_background_yellow
            IconType.SHAPE -> R.drawable.icon_background_blue
            IconType.LIGHTS -> R.drawable.icon_background_orange
            IconType.RECORD -> R.drawable.icon_background_red
        }
    }
}
