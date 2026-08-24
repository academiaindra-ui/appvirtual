package com.example.telegramadmin.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.activity.result.contract.ActivityResultContracts
import com.example.telegramadmin.R
import com.example.telegramadmin.TelegramAdminApp
import com.example.telegramadmin.databinding.FragmentSettingsBinding
import com.example.telegramadmin.util.SecurePrefs
import kotlinx.coroutines.launch

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SettingsViewModel by viewModels {
        val app = requireActivity().application as TelegramAdminApp
        SettingsViewModelFactory(app.repository, app.configurationManager)
    }

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            lifecycleScope.launch {
                val json = viewModel.exportFullConfig()
                requireContext().contentResolver.openOutputStream(it)?.use { stream ->
                    stream.write(json.toByteArray())
                }
                Toast.makeText(requireContext(), getString(R.string.export_success), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val json = requireContext().contentResolver.openInputStream(it)
                ?.bufferedReader()?.use { reader -> reader.readText() }
            if (json != null) viewModel.importFullConfig(json)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setThemeChip(viewModel.themeMode)
        binding.chipGroupTheme.setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val mode = when (id) {
                binding.chipThemeLight.id -> SecurePrefs.THEME_LIGHT
                binding.chipThemeDark.id -> SecurePrefs.THEME_DARK
                else -> SecurePrefs.THEME_SYSTEM
            }
            applyTheme(mode)
        }

        binding.btnSaveSettings.setOnClickListener { saveEngineSettings() }
        binding.btnExportFull.setOnClickListener { exportLauncher.launch("telegram-admin-config-completa.json") }
        binding.btnImportFull.setOnClickListener { importLauncher.launch(arrayOf("application/json")) }
        binding.btnResetDefaults.setOnClickListener { viewModel.resetToDefaults() }

        viewModel.engineConfig.observe(viewLifecycleOwner) { config ->
            binding.inputPollInterval.setText(config.pollIntervalSeconds.toString())
            binding.inputMaxHistory.setText(config.maxHistoryEntries.toString())
            binding.inputMaxRetries.setText(config.maxRetries.toString())
            binding.inputRetryBackoff.setText(config.retryBackoffMs.toString())
            binding.switchFirstMatchOnly.isChecked = config.firstMatchOnly
            binding.switchVerboseLogging.isChecked = config.verboseLogging
        }

        viewModel.events.observe(viewLifecycleOwner) { event ->
            when (event) {
                SettingsEvent.Saved ->
                    Toast.makeText(requireContext(), getString(R.string.settings_saved), Toast.LENGTH_SHORT).show()
                SettingsEvent.ResetDone ->
                    Toast.makeText(requireContext(), getString(R.string.settings_reset_done), Toast.LENGTH_SHORT).show()
                SettingsEvent.ImportSuccess -> {
                    Toast.makeText(requireContext(), getString(R.string.import_success), Toast.LENGTH_SHORT).show()
                    setThemeChip(viewModel.themeMode)
                }
                is SettingsEvent.ImportError ->
                    Toast.makeText(requireContext(), getString(R.string.import_error), Toast.LENGTH_SHORT).show()
                SettingsEvent.ExportSuccess -> Unit
            }
        }
    }

    private fun saveEngineSettings() {
        val poll = binding.inputPollInterval.text?.toString()?.toIntOrNull() ?: return
        val maxHistory = binding.inputMaxHistory.text?.toString()?.toIntOrNull() ?: return
        val maxRetries = binding.inputMaxRetries.text?.toString()?.toIntOrNull() ?: return
        val backoff = binding.inputRetryBackoff.text?.toString()?.toLongOrNull() ?: return
        viewModel.saveEngineSettings(
            pollIntervalSeconds = poll,
            maxHistoryEntries = maxHistory,
            firstMatchOnly = binding.switchFirstMatchOnly.isChecked,
            maxRetries = maxRetries,
            retryBackoffMs = backoff,
            verboseLogging = binding.switchVerboseLogging.isChecked
        )
    }

    private fun setThemeChip(mode: String) {
        val chipId = when (mode) {
            SecurePrefs.THEME_LIGHT -> binding.chipThemeLight.id
            SecurePrefs.THEME_DARK -> binding.chipThemeDark.id
            else -> binding.chipThemeSystem.id
        }
        binding.chipGroupTheme.check(chipId)
    }

    private fun applyTheme(mode: String) {
        viewModel.themeMode = mode
        val nightMode = when (mode) {
            SecurePrefs.THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            SecurePrefs.THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
