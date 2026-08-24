package com.example.telegramadmin.ui.rules

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.telegramadmin.R
import com.example.telegramadmin.TelegramAdminApp
import com.example.telegramadmin.databinding.FragmentRulesBinding
import com.example.telegramadmin.ui.common.ViewModelFactory

class RulesFragment : Fragment() {

    private var _binding: FragmentRulesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: RulesViewModel by activityViewModels {
        ViewModelFactory((requireActivity().application as TelegramAdminApp).repository)
    }

    private lateinit var adapter: RuleAdapter

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            requireContext().contentResolver.openOutputStream(it)?.use { stream ->
                stream.write(viewModel.exportConfig().toByteArray())
            }
            Toast.makeText(requireContext(), getString(R.string.export_success), Toast.LENGTH_SHORT).show()
        }
    }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val json = requireContext().contentResolver.openInputStream(it)
                ?.bufferedReader()?.use { reader -> reader.readText() }
            if (json != null) viewModel.importConfig(json)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRulesBinding.inflate(inflater, container, false)
        setHasOptionsMenu(true)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = RuleAdapter(
            onToggleActive = { rule, checked ->
                viewModel.saveRule(
                    id = rule.id, name = rule.name, trigger = rule.trigger,
                    response = rule.response,
                    matchType = com.example.telegramadmin.data.local.entity.RuleEntity.MatchType.valueOf(rule.matchType),
                    allowedChatIds = rule.allowedChatIds, isActive = checked
                )
            },
            onDelete = { rule -> viewModel.deleteRule(rule) },
            onClick = { rule -> AddEditRuleDialogFragment(rule).show(childFragmentManager, "edit_rule") }
        )
        binding.recyclerRules.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerRules.adapter = adapter

        binding.fabAddRule.setOnClickListener {
            AddEditRuleDialogFragment().show(childFragmentManager, "add_rule")
        }

        viewModel.rules.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            binding.textEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.events.observe(viewLifecycleOwner) { event ->
            when (event) {
                "IMPORT_SUCCESS" -> Toast.makeText(requireContext(), getString(R.string.import_success), Toast.LENGTH_SHORT).show()
                "IMPORT_ERROR" -> Toast.makeText(requireContext(), getString(R.string.import_error), Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.rules_menu, menu)
        super.onCreateOptionsMenu(menu, inflater)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_export -> {
                exportLauncher.launch("telegram-admin-config.json")
                true
            }
            R.id.action_import -> {
                importLauncher.launch(arrayOf("application/json"))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
