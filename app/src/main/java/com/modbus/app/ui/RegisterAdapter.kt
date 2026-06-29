package com.modbus.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.modbus.app.databinding.ItemRegisterBinding
import com.modbus.app.model.ModbusRegister
import java.text.SimpleDateFormat
import java.util.*

class RegisterAdapter : ListAdapter<ModbusRegister, RegisterAdapter.ViewHolder>(DIFF) {

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<ModbusRegister>() {
            override fun areItemsTheSame(a: ModbusRegister, b: ModbusRegister) =
                a.address == b.address && a.registerType == b.registerType
            override fun areContentsTheSame(a: ModbusRegister, b: ModbusRegister) = a == b
        }
        val TIME_FMT = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    }

    inner class ViewHolder(val binding: ItemRegisterBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemRegisterBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val reg = getItem(position)
        holder.binding.tvAddress.text = "Addr: ${reg.address}"
        holder.binding.tvLabel.text = reg.label
        holder.binding.tvValue.text = "Dec: ${reg.value}  Hex: 0x${reg.value.toString(16).uppercase().padStart(4, '0')}"
        holder.binding.tvTimestamp.text = TIME_FMT.format(Date(reg.timestamp))
        holder.binding.tvType.text = reg.registerType.displayName
    }
}
