package com.modbus.app.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import com.modbus.app.databinding.FragmentDashboardBinding
import com.modbus.app.model.RegisterRequest
import com.modbus.app.model.RegisterType
import com.modbus.app.viewmodel.ModbusViewModel

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ModbusViewModel

    private val CHART_COLORS = intArrayOf(
        Color.rgb(33, 150, 243), Color.rgb(76, 175, 80),
        Color.rgb(255, 152, 0), Color.rgb(244, 67, 54),
        Color.rgb(156, 39, 176), Color.rgb(0, 188, 212)
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[ModbusViewModel::class.java]

        setupChart()

        val types = RegisterType.values().map { it.displayName }
        binding.spinnerDashRegType.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, types).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerDashRegType.setSelection(3) // Holding registers default

        binding.btnStartDash.setOnClickListener {
            val startAddr = binding.etDashStartAddr.text.toString().toIntOrNull() ?: 0
            val quantity = binding.etDashQuantity.text.toString().toIntOrNull() ?: 4
            val interval = binding.etDashInterval.text.toString().toLongOrNull() ?: 1000L
            val regType = RegisterType.values()[binding.spinnerDashRegType.selectedItemPosition]
            viewModel.startPolling(listOf(RegisterRequest(startAddr, quantity, regType)), interval)
        }

        binding.btnStopDash.setOnClickListener { viewModel.stopPolling() }

        viewModel.chartHistory.observe(viewLifecycleOwner) { historyMap ->
            updateChart(historyMap)
        }

        viewModel.liveRegisters.observe(viewLifecycleOwner) { registers ->
            val summary = registers.joinToString("\n") { reg ->
                "${reg.label}: ${reg.value} (0x${reg.value.toString(16).uppercase()})"
            }
            binding.tvLiveValues.text = summary
        }
    }

    private fun setupChart() {
        binding.lineChart.apply {
            description.isEnabled = false
            setTouchEnabled(true)
            isDragEnabled = true
            setScaleEnabled(true)
            setPinchZoom(true)
            setDrawGridBackground(false)
            xAxis.setDrawGridLines(true)
            axisLeft.setDrawGridLines(true)
            axisRight.isEnabled = false
            legend.form = Legend.LegendForm.LINE
            animateX(500)
        }
    }

    private fun updateChart(historyMap: Map<Int, List<Float>>) {
        if (historyMap.isEmpty()) return

        val dataSets = mutableListOf<ILineDataSet>()
        historyMap.entries.forEachIndexed { index, (address, values) ->
            val entries = values.mapIndexed { i, v -> Entry(i.toFloat(), v) }
            val color = CHART_COLORS[index % CHART_COLORS.size]
            val ds = LineDataSet(entries, "Addr $address").apply {
                this.color = color
                setCircleColor(color)
                lineWidth = 2f
                circleRadius = 2f
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
            }
            dataSets.add(ds)
        }

        binding.lineChart.data = LineData(dataSets)
        binding.lineChart.notifyDataSetChanged()
        binding.lineChart.invalidate()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
