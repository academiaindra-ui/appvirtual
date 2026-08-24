package com.example.telegramadmin.ui.main

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.telegramadmin.TelegramAdminApp
import com.example.telegramadmin.databinding.FragmentDashboardBinding
import com.example.telegramadmin.ui.common.ViewModelFactory
import com.example.telegramadmin.worker.BotForegroundService

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DashboardViewModel by viewModels {
        ViewModelFactory((requireActivity().application as TelegramAdminApp).repository)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.switchAutoReply.isChecked = viewModel.autoReplyEnabled
        binding.switchAutoReply.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setAutoReply(isChecked)
        }

        binding.btnConnect.setOnClickListener {
            val token = binding.inputToken.text?.toString()?.trim().orEmpty()
            viewModel.connect(token)
        }

        viewModel.connectionState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is ConnectionUiState.Disconnected -> renderDisconnected()
                is ConnectionUiState.Connecting -> renderConnecting()
                is ConnectionUiState.Connected -> renderConnected(state.bot.username ?: state.bot.firstName)
                is ConnectionUiState.Error -> {
                    renderDisconnected()
                    Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun renderDisconnected() {
        binding.progressConnecting.visibility = View.GONE
        binding.textStatus.setText(com.example.telegramadmin.R.string.status_disconnected)
        binding.btnConnect.isEnabled = true
        binding.btnConnect.setText(com.example.telegramadmin.R.string.btn_connect)
    }

    private fun renderConnecting() {
        binding.progressConnecting.visibility = View.VISIBLE
        binding.btnConnect.isEnabled = false
    }

    private fun renderConnected(username: String) {
        binding.progressConnecting.visibility = View.GONE
        binding.textStatus.text = getString(com.example.telegramadmin.R.string.status_connected, username)
        binding.btnConnect.isEnabled = true
        binding.btnConnect.setText(com.example.telegramadmin.R.string.btn_disconnect)
        binding.btnConnect.setOnClickListener {
            viewModel.disconnect()
            requireContext().stopService(Intent(requireContext(), BotForegroundService::class.java))
        }
        startBotService()
    }

    private fun startBotService() {
        val intent = Intent(requireContext(), BotForegroundService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            requireContext().startForegroundService(intent)
        } else {
            requireContext().startService(intent)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
