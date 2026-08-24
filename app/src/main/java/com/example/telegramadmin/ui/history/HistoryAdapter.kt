package com.example.telegramadmin.ui.history

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.telegramadmin.data.local.entity.ActivityLogEntity
import com.example.telegramadmin.databinding.ItemActivityLogBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryAdapter : ListAdapter<ActivityLogEntity, HistoryAdapter.LogViewHolder>(DIFF) {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LogViewHolder {
        val binding = ItemActivityLogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return LogViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LogViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class LogViewHolder(private val binding: ItemActivityLogBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: ActivityLogEntity) {
            val header = buildString {
                append(entry.type)
                entry.chatTitle?.let { append(" · $it") }
            }
            binding.textLogHeader.text = header
            binding.textLogMessage.text = entry.message
            binding.textLogTime.text = dateFormat.format(Date(entry.timestamp))
            binding.viewTypeIndicator.setBackgroundColor(colorFor(entry))
        }

        private fun colorFor(entry: ActivityLogEntity): Int = when {
            entry.isError -> Color.parseColor("#E53935")
            entry.type == "OUTGOING" -> Color.parseColor("#43A047")
            entry.type == "RULE_TRIGGERED" -> Color.parseColor("#FB8C00")
            else -> Color.parseColor("#2AABEE")
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ActivityLogEntity>() {
            override fun areItemsTheSame(oldItem: ActivityLogEntity, newItem: ActivityLogEntity) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: ActivityLogEntity, newItem: ActivityLogEntity) =
                oldItem == newItem
        }
    }
}
