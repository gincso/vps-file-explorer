package com.vpsfile.explorer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.vpsfile.explorer.databinding.ItemFileBinding
import com.vpsfile.explorer.model.RemoteFile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FileListAdapter(
    private val onClick: (RemoteFile) -> Unit,
    private val onLongClick: (RemoteFile) -> Unit
) : ListAdapter<RemoteFile, FileListAdapter.ViewHolder>(DiffCallback()) {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemFileBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemFileBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(file: RemoteFile) {
            binding.fileName.text = file.name

            val info = buildString {
                if (file.isDirectory) {
                    append("Directory")
                } else {
                    append(file.sizeFormatted)
                }
                append("  |  ")
                append(dateFormat.format(Date(file.lastModified)))
            }
            binding.fileInfo.text = info

            binding.icon.setImageResource(
                if (file.isDirectory) R.drawable.ic_folder
                else R.drawable.ic_file
            )

            binding.root.setOnClickListener { onClick(file) }
            binding.root.setOnLongClickListener {
                onLongClick(file)
                true
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<RemoteFile>() {
        override fun areItemsTheSame(oldItem: RemoteFile, newItem: RemoteFile): Boolean =
            oldItem.path == newItem.path

        override fun areContentsTheSame(oldItem: RemoteFile, newItem: RemoteFile): Boolean =
            oldItem == newItem
    }
}
