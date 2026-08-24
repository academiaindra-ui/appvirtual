package com.example.telegramadmin.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.telegramadmin.TelegramAdminApp
import com.example.telegramadmin.databinding.FragmentHistoryBinding
import com.example.telegramadmin.ui.common.ViewModelFactory

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HistoryViewModel by viewModels {
        ViewModelFactory((requireActivity().application as TelegramAdminApp).repository)
    }

    private val adapter = HistoryAdapter()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerHistory.adapter = adapter

        binding.swipeRefresh.setOnRefreshListener {
            // El historial se actualiza solo mediante Flow/LiveData; el swipe
            // solo sirve como feedback visual de que los datos son recientes.
            binding.swipeRefresh.isRefreshing = false
        }

        viewModel.activity.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            binding.textEmptyHistory.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
