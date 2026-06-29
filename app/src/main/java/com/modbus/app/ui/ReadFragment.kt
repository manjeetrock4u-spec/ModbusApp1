package com.modbus.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.modbus.app.databinding.FragmentReadBinding
import com.modbus.app.model.ModbusResult
import com.modbus.app.model.RegisterRequest
import com.modbus.app.model.RegisterType
import com.modbus.app.viewmodel.ModbusViewModel

class ReadFragment : Fragment() {

    private var _binding: FragmentReadBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ModbusViewModel
    private val adapter = RegisterAdapter()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentReadBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[ModbusViewModel::class.java]

        binding.rvRegisters.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRegisters.adapter = adapter

        val types = RegisterType.values().map { it.displayName }
        binding.spinnerRegType.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, types).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        binding.btnRead.setOnClickListener {
            val startAddr = binding.etStartAddr.text.toString().toIntOrNull() ?: 0
            val quantity = binding.etQuantity.text.toString().toIntOrNull() ?: 1
            val regType = RegisterType.values()[binding.spinnerRegType.selectedItemPosition]
            viewModel.readRegisters(RegisterRequest(startAddr, quantity, regType))
        }

        binding.btnStartPoll.setOnClickListener {
            val startAddr = binding.etStartAddr.text.toString().toIntOrNull() ?: 0
            val quantity = binding.etQuantity.text.toString().toIntOrNull() ?: 1
            val regType = RegisterType.values()[binding.spinnerRegType.selectedItemPosition]
            val interval = binding.etPollInterval.text.toString().toLongOrNull() ?: 1000L
            viewModel.startPolling(listOf(RegisterRequest(startAddr, quantity, regType)), interval)
            binding.btnStartPoll.text = "Polling..."
            binding.btnStopPoll.isEnabled = true
        }

        binding.btnStopPoll.setOnClickListener {
            viewModel.stopPolling()
            binding.btnStartPoll.text = "Start Poll"
            binding.btnStopPoll.isEnabled = false
        }

        viewModel.readResult.observe(viewLifecycleOwner) { result ->
            when (result) {
                is ModbusResult.Success -> adapter.submitList(result.registers)
                is ModbusResult.Error -> binding.tvReadError.text = result.message
            }
        }

        viewModel.liveRegisters.observe(viewLifecycleOwner) { registers ->
            adapter.submitList(registers)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
