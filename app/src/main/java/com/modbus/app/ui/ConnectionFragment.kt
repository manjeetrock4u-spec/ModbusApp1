package com.modbus.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.modbus.app.databinding.FragmentConnectionBinding
import com.modbus.app.model.ConnectionType
import com.modbus.app.model.ModbusConnection
import com.modbus.app.viewmodel.ConnectionState
import com.modbus.app.viewmodel.ModbusViewModel

class ConnectionFragment : Fragment() {

    private var _binding: FragmentConnectionBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ModbusViewModel

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentConnectionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[ModbusViewModel::class.java]

        // Protocol toggle
        binding.rgProtocol.setOnCheckedChangeListener { _, checkedId ->
            binding.layoutTcp.visibility = if (checkedId == com.modbus.app.R.id.rbTcp) View.VISIBLE else View.GONE
            binding.layoutRtu.visibility = if (checkedId == com.modbus.app.R.id.rbRtu) View.VISIBLE else View.GONE
        }
        binding.layoutTcp.visibility = View.VISIBLE
        binding.layoutRtu.visibility = View.GONE

        // Baud rate spinner
        val bauds = arrayOf("1200", "2400", "4800", "9600", "19200", "38400", "57600", "115200")
        binding.spinnerBaud.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, bauds).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerBaud.setSelection(3) // default 9600

        // Parity spinner
        val parities = arrayOf("None", "Odd", "Even")
        binding.spinnerParity.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, parities).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        binding.btnConnect.setOnClickListener { connectOrDisconnect() }

        viewModel.connectionState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is ConnectionState.Disconnected -> {
                    binding.btnConnect.text = "Connect"
                    binding.tvConnectionStatus.text = "Disconnected"
                    binding.tvConnectionStatus.setTextColor(resources.getColor(android.R.color.darker_gray, null))
                    binding.progressConnection.visibility = View.GONE
                }
                is ConnectionState.Connecting -> {
                    binding.btnConnect.text = "Cancel"
                    binding.tvConnectionStatus.text = "Connecting..."
                    binding.progressConnection.visibility = View.VISIBLE
                }
                is ConnectionState.Connected -> {
                    binding.btnConnect.text = "Disconnect"
                    binding.tvConnectionStatus.text = "✓ Connected"
                    binding.tvConnectionStatus.setTextColor(resources.getColor(android.R.color.holo_green_dark, null))
                    binding.progressConnection.visibility = View.GONE
                }
                is ConnectionState.Error -> {
                    binding.btnConnect.text = "Retry"
                    binding.tvConnectionStatus.text = "Error: ${state.message}"
                    binding.tvConnectionStatus.setTextColor(resources.getColor(android.R.color.holo_red_dark, null))
                    binding.progressConnection.visibility = View.GONE
                }
            }
        }
    }

    private fun connectOrDisconnect() {
        if (viewModel.connectionState.value is ConnectionState.Connected) {
            viewModel.disconnect()
            return
        }
        val isTcp = binding.rbTcp.isChecked
        val unitId = binding.etUnitId.text.toString().toIntOrNull() ?: 1

        if (isTcp) {
            val host = binding.etHost.text.toString().ifBlank { "192.168.1.1" }
            val port = binding.etPort.text.toString().toIntOrNull() ?: 502
            viewModel.connect(ModbusConnection(ConnectionType.TCP, host = host, port = port, unitId = unitId))
        } else {
            val baud = binding.spinnerBaud.selectedItem.toString().toInt()
            val parity = binding.spinnerParity.selectedItemPosition
            viewModel.connect(ModbusConnection(ConnectionType.RTU, baudRate = baud, parity = parity, unitId = unitId))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
