package com.example.telegramadmin.ui.monitor

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.telegramadmin.engine.EngineEvent
import com.example.telegramadmin.engine.EngineDecision
import com.example.telegramadmin.engine.ExecutionResult
import com.example.telegramadmin.engine.ValidationResult
import com.example.telegramadmin.databinding.ItemEventBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Muestra los eventos del motor más recientes, del más nuevo al más antiguo. */
class EventAdapter : ListAdapter<EngineEvent, EventAdapter.EventViewHolder>(DIFF) {

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val binding = ItemEventBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return EventViewHolder(binding)
    }

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    /** La UI quiere ver los eventos más recientes primero, aunque la lista se guarde en orden cronológico. */
    fun submitEvents(events: List<EngineEvent>) = submitList(events.asReversed())

    inner class EventViewHolder(private val binding: ItemEventBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(event: EngineEvent) {
            binding.textEventLabel.text = labelFor(event)
            binding.textEventTime.text = timeFormat.format(Date(event.timestamp))
            binding.viewEventIndicator.setBackgroundColor(colorFor(event))
        }

        private fun labelFor(event: EngineEvent): String = when (event) {
            is EngineEvent.StateChanged -> "Estado: ${event.from.label} → ${event.to.label}"
            is EngineEvent.MessageDetected -> "Mensaje detectado" + (event.chatTitle?.let { " · $it" } ?: "")
            is EngineEvent.DecisionMade -> "Decisión: " + when (val d = event.decision) {
                is EngineDecision.Reply -> "responder con '${d.ruleName}'"
                is EngineDecision.Blocked -> "bloqueado (${d.reason})"
                EngineDecision.Ignore -> "ignorar"
            }
            is EngineEvent.ActionExecuted -> "Ejecutado: " + when (val r = event.result) {
                is ExecutionResult.Success -> r.detail
                is ExecutionResult.Failure -> "falló (${r.reason})"
            }
            is EngineEvent.ResultValidated -> "Verificado: " + when (val v = event.validation) {
                is ValidationResult.Valid -> v.detail
                is ValidationResult.Invalid -> "inválido (${v.reason})"
            }
            is EngineEvent.RecoveryAttempted -> "Reintentando (${event.attempt}/${event.maxAttempts}): ${event.reason}"
            is EngineEvent.WorkflowCompleted -> if (event.succeeded) "Flujo completado" else "Flujo con errores"
        }

        private fun colorFor(event: EngineEvent): Int = when (event) {
            is EngineEvent.ActionExecuted -> when (event.result) {
                is ExecutionResult.Success -> Color.parseColor("#43A047")
                is ExecutionResult.Failure -> Color.parseColor("#E53935")
            }
            is EngineEvent.ResultValidated -> when (event.validation) {
                is ValidationResult.Valid -> Color.parseColor("#43A047")
                is ValidationResult.Invalid -> Color.parseColor("#E53935")
            }
            is EngineEvent.RecoveryAttempted -> Color.parseColor("#FB8C00")
            is EngineEvent.DecisionMade -> Color.parseColor("#FB8C00")
            else -> Color.parseColor("#2AABEE")
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<EngineEvent>() {
            override fun areItemsTheSame(oldItem: EngineEvent, newItem: EngineEvent) =
                oldItem.timestamp == newItem.timestamp && oldItem == newItem

            override fun areContentsTheSame(oldItem: EngineEvent, newItem: EngineEvent) =
                oldItem == newItem
        }
    }
}
