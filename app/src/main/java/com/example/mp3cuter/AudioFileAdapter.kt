package com.example.mp3cuter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AudioFileAdapter(
    private var audioFiles: List<AudioFile>,
    private val onItemClick: (AudioFile) -> Unit,
    private val onMoreOptionsClick: (AudioFile, View) -> Unit
) : RecyclerView.Adapter<AudioFileAdapter.AudioFileViewHolder>() {

    class AudioFileViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val iconBackground: View = itemView.findViewById(R.id.iconBackground)
        val iconImage: ImageView = itemView.findViewById(R.id.iconImage)
        val tvFileName: TextView = itemView.findViewById(R.id.tvFileName)
        val tvFileInfo: TextView = itemView.findViewById(R.id.tvFileInfo)
        val btnMoreOptions: ImageButton = itemView.findViewById(R.id.btnMoreOptions)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AudioFileViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_audio_file, parent, false)
        return AudioFileViewHolder(view)
    }

    override fun onBindViewHolder(holder: AudioFileViewHolder, position: Int) {
        val audioFile = audioFiles[position]
        
        // Set file name
        holder.tvFileName.text = audioFile.fileName
        
        // Set file info (artist and duration)
        holder.tvFileInfo.text = "${audioFile.artist} • ${audioFile.duration}"
        
        // Set icon and background
        holder.iconImage.setImageResource(AudioFileIconHelper.getIconResource(audioFile.iconType))
        holder.iconBackground.setBackgroundResource(AudioFileIconHelper.getIconBackground(audioFile.iconType))
        
        // Set click listeners
        holder.itemView.setOnClickListener {
            onItemClick(audioFile)
        }
        
        holder.btnMoreOptions.setOnClickListener { view ->
            onMoreOptionsClick(audioFile, view)
        }
    }

    override fun getItemCount(): Int = audioFiles.size

    fun updateAudioFiles(newAudioFiles: List<AudioFile>) {
        audioFiles = newAudioFiles
        notifyDataSetChanged()
    }

    fun removeItem(position: Int) {
        if (position >= 0 && position < audioFiles.size) {
            (audioFiles as MutableList).removeAt(position)
            notifyItemRemoved(position)
        }
    }

    fun getItem(position: Int): AudioFile? {
        return if (position >= 0 && position < audioFiles.size) {
            audioFiles[position]
        } else {
            null
        }
    }
}
