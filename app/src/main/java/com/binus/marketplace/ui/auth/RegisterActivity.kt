package com.binus.marketplace.ui.auth

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.binus.marketplace.BmartApp
import com.binus.marketplace.data.AppResult
import com.binus.marketplace.databinding.ActivityRegisterBinding
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding
    private val app by lazy { application as BmartApp }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.etBod.setText("2004-05-17")
        binding.etBod.setOnClickListener { openDatePicker() }
        binding.btnBackLogin.setOnClickListener { finish() }
        binding.btnSubmit.setOnClickListener { submitRegistration() }
    }

    private fun openDatePicker() {
        val cal = Calendar.getInstance()
        val current = binding.etBod.text?.toString().orEmpty().split("-")
        val year = current.getOrNull(0)?.toIntOrNull() ?: 2004
        val month = (current.getOrNull(1)?.toIntOrNull() ?: 5) - 1
        val day = current.getOrNull(2)?.toIntOrNull() ?: 17

        DatePickerDialog(this, { _, y, m, d ->
            binding.etBod.setText(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d))
        }, year, month, day).apply {
            datePicker.maxDate = cal.timeInMillis
            show()
        }
    }

    private fun submitRegistration() {
        binding.tvError.visibility = View.GONE
        binding.btnSubmit.isEnabled = false

        val gender = if (binding.rbFemale.isChecked) "Female" else "Male"

        lifecycleScope.launch {
            val result = app.repository.register(
                username = binding.etUsername.text?.toString().orEmpty(),
                firstName = binding.etFirstName.text?.toString().orEmpty(),
                lastName = binding.etLastName.text?.toString().orEmpty(),
                password = binding.etPassword.text?.toString().orEmpty(),
                confirmPassword = binding.etConfirmPassword.text?.toString().orEmpty(),
                bod = binding.etBod.text?.toString().orEmpty(),
                gender = gender,
                phoneNumber = binding.etPhone.text?.toString().orEmpty(),
                address = binding.etAddress.text?.toString().orEmpty(),
            )

            when (result) {
                is AppResult.Success -> {
                    Toast.makeText(this@RegisterActivity, result.message ?: "Registrasi berhasil!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                is AppResult.Error -> {
                    binding.btnSubmit.isEnabled = true
                    binding.tvError.text = result.message
                    binding.tvError.visibility = View.VISIBLE
                }
            }
        }
    }
}
