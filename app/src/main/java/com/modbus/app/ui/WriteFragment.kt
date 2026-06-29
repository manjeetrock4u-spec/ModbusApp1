package com.modbus.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.modbus.app.databinding.FragmentWriteBinding
import com.modbus.app.model.WriteResult
import com.modbus.app.viewmodel.ModbusViewModel

class WriteFragment : Fragment() {

    private var _binding: FragmentWriteBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ModbusViewModel

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentWriteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[ModbusViewModel::class.java]

        binding.btnWriteRegister.setOnClickListener {
            val address = binding.etWriteAddress.text.toString().toIntOrNull() ?: return@setOnClickListener
            val value = binding.etWriteValue.text.toString().toIntOrNull() ?: return@setOnClickListener
            viewModel.writeSingleRegister(address, value)
        }

        binding.btnWriteCoil.setOnClickListener {
            val address = binding.etCoilAddress.text.toString().toIntOrNull() ?: return@setOnClickListener
            val value = binding.switchCoilValue.isChecked
            viewModel.writeSingleCoil(address, value)
        }

        viewModel.writeResult.observe(viewLifecycleOwner) { result ->
            binding.tvWriteResult.text = when (result) {
                is WriteResult.Success -> "✓ Write successful"
                is WriteResult.Error -> "✗ ${result.message}"
            }
            binding.tvWriteResult.setTextColor(
                resources.getColor(
                    if (result is WriteResult.Success) android.R.color.holo_green_dark else android.R.color.holo_red_dark,
                    null
                )
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
