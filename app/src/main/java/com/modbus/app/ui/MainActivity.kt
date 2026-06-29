package com.modbus.app.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.modbus.app.R
import com.modbus.app.databinding.ActivityMainBinding
import com.modbus.app.viewmodel.ModbusViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    lateinit var viewModel: ModbusViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[ModbusViewModel::class.java]

        val bottomNav = binding.bottomNavigation
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_connect -> showFragment(ConnectionFragment())
                R.id.nav_read -> showFragment(ReadFragment())
                R.id.nav_write -> showFragment(WriteFragment())
                R.id.nav_dashboard -> showFragment(DashboardFragment())
            }
            true
        }

        if (savedInstanceState == null) {
            showFragment(ConnectionFragment())
            bottomNav.selectedItemId = R.id.nav_connect
        }

        viewModel.statusMessage.observe(this) { msg ->
            binding.tvStatus.text = msg
        }
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}
