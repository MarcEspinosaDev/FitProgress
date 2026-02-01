package com.marc.fitactivity

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Photo(val uri: Uri, val timestamp: Long)

class PhotoAdapter(private val photos: List<Photo>) :
    RecyclerView.Adapter<PhotoAdapter.PhotoViewHolder>(){
    class PhotoViewHolder(view: View) : RecyclerView.ViewHolder(view){
        val imageView: ImageView = view.findViewById(R.id.ivPhoto)
        val dateTextView: TextView = view.findViewById(R.id.tvDate)
    }

    override fun onCreateViewHolder(parent: ViewGroup,
                                          viewType: Int): PhotoViewHolder{
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_photo, parent, false)
        return PhotoViewHolder(view)
    }

    override fun onBindViewHolder(holder: PhotoViewHolder,
        position: Int) {
        val photo = photos[position]
        holder.imageView.load(photo.uri){
            crossfade(true)
            placeholder(android.R.drawable.ic_menu_gallery)
        }
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        holder.dateTextView.text = dateFormat.format(Date(photo.timestamp))
    }

    override fun getItemCount() = photos.size
}