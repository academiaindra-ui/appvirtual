package com.example.telegramadmin.ui.rules

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.telegramadmin.data.local.entity.RuleEntity
import com.example.telegramadmin.databinding.ItemRuleBinding

class RuleAdapter(
    private val onToggleActive: (RuleEntity, Boolean) -> Unit,
    private val onDelete: (RuleEntity) -> Unit,
    private val onClick: (RuleEntity) -> Unit
) : ListAdapter<RuleEntity, RuleAdapter.RuleViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RuleViewHolder {
        val binding = ItemRuleBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RuleViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RuleViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class RuleViewHolder(private val binding: ItemRuleBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(rule: RuleEntity) {
            binding.textRuleName.text = rule.name
            binding.textRuleTrigger.text = "Si ${matchLabel(rule.matchType)}: ${rule.trigger}"

            binding.switchRuleActive.setOnCheckedChangeListener(null)
            binding.switchRuleActive.isChecked = rule.isActive
            binding.switchRuleActive.setOnCheckedChangeListener { _, checked ->
                onToggleActive(rule, checked)
            }

            binding.btnDeleteRule.setOnClickListener { onDelete(rule) }
            binding.root.setOnClickListener { onClick(rule) }
        }

        private fun matchLabel(matchType: String) = when (matchType) {
            RuleEntity.MatchType.EQUALS.name -> "es igual a"
            RuleEntity.MatchType.STARTS_WITH.name -> "empieza con"
            else -> "contiene"
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<RuleEntity>() {
            override fun areItemsTheSame(oldItem: RuleEntity, newItem: RuleEntity) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: RuleEntity, newItem: RuleEntity) =
                oldItem == newItem
        }
    }
}
