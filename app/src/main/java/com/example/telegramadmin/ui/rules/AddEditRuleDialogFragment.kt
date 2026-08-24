package com.example.telegramadmin.ui.rules

import android.app.Dialog
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.example.telegramadmin.data.local.entity.RuleEntity
import com.example.telegramadmin.databinding.DialogAddEditRuleBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Diálogo modal para crear una regla nueva o editar una existente.
 * Si [existingRule] es null, crea una regla nueva (id = 0).
 */
class AddEditRuleDialogFragment(
    private val existingRule: RuleEntity? = null
) : DialogFragment() {

    private val viewModel: RulesViewModel by activityViewModels()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogAddEditRuleBinding.inflate(layoutInflater)

        existingRule?.let { rule ->
            binding.inputName.setText(rule.name)
            binding.inputTrigger.setText(rule.trigger)
            binding.inputResponse.setText(rule.response)
            binding.inputChatIds.setText(rule.allowedChatIds)
            when (RuleEntity.MatchType.valueOf(rule.matchType)) {
                RuleEntity.MatchType.EQUALS -> binding.chipEquals.isChecked = true
                RuleEntity.MatchType.STARTS_WITH -> binding.chipStartsWith.isChecked = true
                RuleEntity.MatchType.CONTAINS -> binding.chipContains.isChecked = true
            }
        }

        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existingRule == null) "Nueva regla" else "Editar regla")
            .setView(binding.root)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar") { _, _ ->
                val matchType = when (binding.chipGroupMatchType.checkedChipId) {
                    binding.chipEquals.id -> RuleEntity.MatchType.EQUALS
                    binding.chipStartsWith.id -> RuleEntity.MatchType.STARTS_WITH
                    else -> RuleEntity.MatchType.CONTAINS
                }
                viewModel.saveRule(
                    id = existingRule?.id ?: 0,
                    name = binding.inputName.text?.toString()?.trim().orEmpty().ifBlank { "Regla sin nombre" },
                    trigger = binding.inputTrigger.text?.toString()?.trim().orEmpty(),
                    response = binding.inputResponse.text?.toString()?.trim().orEmpty(),
                    matchType = matchType,
                    allowedChatIds = binding.inputChatIds.text?.toString()?.trim().orEmpty(),
                    isActive = existingRule?.isActive ?: true
                )
            }
            .create()
    }
}
