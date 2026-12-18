package com.binus.marketplace.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.binus.marketplace.BmartApp
import com.binus.marketplace.data.AppResult
import com.binus.marketplace.databinding.ActivityLoginBinding
import com.binus.marketplace.ui.main.MainActivity
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private val app by lazy { application as BmartApp }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (app.session.isLoggedIn()) {
            openMain()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        lifecycleScope.launch {
            app.repository.ensureLocalSeed()
        }

        updateModeLabel()

        binding.btnLogin.setOnClickListener { performLogin() }
        binding.btnRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        binding.btnDemoBudi.setOnClickListener {
            binding.etUsername.setText("budi")
            binding.etPassword.setText("Secret123")
            performLogin()
        }
        binding.btnDemoSiti.setOnClickListener {
            binding.etUsername.setText("siti")
            binding.etPassword.setText("Secret123")
            performLogin()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::binding.isInitialized) {
            updateModeLabel()
        }
    }

    private fun updateModeLabel() {
        binding.tvModeBadge.text = if (app.session.useRemoteApi) {
            "Mode: Remote API (${app.session.apiBaseUrl})"
        } else {
            "Mode: Local SQLite (Room)"
        }
    }

    private fun performLogin() {
        val username = binding.etUsername.text?.toString().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        binding.tvError.visibility = View.GONE
        binding.btnLogin.isEnabled = false

        lifecycleScope.launch {
            when (val result = app.repository.login(username, password)) {
                is AppResult.Success -> {
                    Toast.makeText(this@LoginActivity, result.message ?: "Login berhasil!", Toast.LENGTH_SHORT).show()
                    openMain()
                }
                is AppResult.Error -> {
                    binding.btnLogin.isEnabled = true
                    binding.tvError.text = result.message
                    binding.tvError.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
