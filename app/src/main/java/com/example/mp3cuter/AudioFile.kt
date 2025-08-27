package com.example.mp3cuter

data class AudioFile(
    val id: Long,
    val fileName: String,
    val artist: String,
    val duration: String,
    val filePath: String,
    val iconType: IconType = IconType.MUSIC
)

enum class IconType {
    MUSIC,
    AUDIO_FILE,
    SHAPE,
    LIGHTS
}

object AudioFileIconHelper {
    fun getIconResource(iconType: IconType): Int {
        return when (iconType) {
            IconType.MUSIC -> R.drawable.ic_music_note
            IconType.AUDIO_FILE -> R.drawable.ic_audio_file
            IconType.SHAPE -> R.drawable.ic_shape
            IconType.LIGHTS -> R.drawable.ic_lights
        }
    }

    fun getIconBackground(iconType: IconType): Int {
        return when (iconType) {
            IconType.MUSIC -> R.drawable.icon_background_blue
            IconType.AUDIO_FILE -> R.drawable.icon_background_yellow
            IconType.SHAPE -> R.drawable.icon_background_blue
            IconType.LIGHTS -> R.drawable.icon_background_orange
        }
    }
}
