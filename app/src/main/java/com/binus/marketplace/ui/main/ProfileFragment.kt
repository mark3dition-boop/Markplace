package com.binus.marketplace.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.binus.marketplace.BmartApp
import com.binus.marketplace.data.AppResult
import com.binus.marketplace.databinding.FragmentProfileBinding
import com.binus.marketplace.ui.util.FormatUtils
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val app by lazy { requireActivity().application as BmartApp }

    private var currentBod: String = "2004-05-17"
    private var currentGender: String = "Male"
    private var currentProfileImage: String? = null

    private val pickAvatarLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@registerForActivityResult
        val dataUri = FormatUtils.uriToCompressedDataUri(requireContext(), uri, maxDim = 320)
        if (dataUri != null) {
            currentProfileImage = dataUri
            FormatUtils.loadProductImage(binding.ivAvatar, dataUri)
        } else {
            Toast.makeText(requireContext(), "Gagal memuat foto profil.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val baseTop = view.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val statusTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            v.setPadding(v.paddingLeft, baseTop + statusTop, v.paddingRight, v.paddingBottom)
            insets
        }
        ViewCompat.requestApplyInsets(view)

        binding.switchRemoteApi.isChecked = app.session.useRemoteApi
        binding.etApiBaseUrl.setText(app.session.apiBaseUrl)

        binding.btnChangeAvatar.setOnClickListener { pickAvatarLauncher.launch("image/*") }
        binding.btnSaveProfile.setOnClickListener { saveProfile() }
        binding.btnChangePassword.setOnClickListener { updatePassword() }

        binding.switchRemoteApi.setOnCheckedChangeListener { _, isChecked ->
            app.session.useRemoteApi = isChecked
            (activity as? MainActivity)?.refreshModeBadge()
            Toast.makeText(
                requireContext(),
                if (isChecked) "Mode REST API aktif. Login ulang jika perlu token server." else "Mode Local SQLite aktif.",
                Toast.LENGTH_SHORT,
            ).show()
        }

        binding.btnSaveApiSettings.setOnClickListener {
            val url = binding.etApiBaseUrl.text?.toString()?.trim().orEmpty()
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                Toast.makeText(requireContext(), "URL harus diawali http:// atau https://", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            app.session.apiBaseUrl = url
            Toast.makeText(requireContext(), "API URL disimpan.", Toast.LENGTH_SHORT).show()
        }

        binding.btnTestApi.setOnClickListener {
            val url = binding.etApiBaseUrl.text?.toString()?.trim().orEmpty()
            binding.btnTestApi.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                val res = app.repository.testRemoteConnection(url)
                if (_binding == null) return@launch
                binding.btnTestApi.isEnabled = true
                val msg = when (res) {
                    is AppResult.Success -> "${res.message} (${res.data} produk tersedia)"
                    is AppResult.Error -> res.message
                }
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
            }
        }

        binding.btnLogout.setOnClickListener {
            (activity as? MainActivity)?.redirectToLogin()
        }
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            loadProfile()
        }
    }

    private fun loadProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            when (val res = app.repository.getMyProfile()) {
                is AppResult.Success -> {
                    if (_binding == null) return@launch
                    val u = res.data
                    binding.tvUsername.text = "@${u.username}"
                    binding.etFirstName.setText(u.firstName)
                    binding.etLastName.setText(u.lastName)
                    binding.etPhone.setText(u.phoneNumber)
                    binding.etAddress.setText(u.address)
                    currentBod = u.bod
                    currentGender = u.gender
                    currentProfileImage = u.profileImage
                    app.session.profileImage = u.profileImage
                    if (!u.profileImage.isNullOrBlank()) {
                        FormatUtils.loadProductImage(binding.ivAvatar, u.profileImage)
                    }
                }
                is AppResult.Error -> {
                    if (_binding != null) {
                        binding.tvUsername.text = "@${app.session.username}"
                    }
                }
            }
        }
    }

    private fun saveProfile() {
        binding.btnSaveProfile.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            val res = app.repository.updateProfile(
                firstName = binding.etFirstName.text?.toString().orEmpty(),
                lastName = binding.etLastName.text?.toString().orEmpty(),
                bod = currentBod,
                gender = currentGender,
                phoneNumber = binding.etPhone.text?.toString().orEmpty(),
                address = binding.etAddress.text?.toString().orEmpty(),
                profileImage = currentProfileImage,
            )
            if (_binding == null) return@launch
            binding.btnSaveProfile.isEnabled = true
            val msg = when (res) {
                is AppResult.Success -> {
                    app.session.profileImage = currentProfileImage
                    res.message ?: "Profil diperbarui!"
                }
                is AppResult.Error -> res.message
            }
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun updatePassword() {
        binding.btnChangePassword.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            val res = app.repository.changePassword(
                oldPassword = binding.etOldPassword.text?.toString().orEmpty(),
                newPassword = binding.etNewPassword.text?.toString().orEmpty(),
                confirmNewPassword = binding.etConfirmNewPassword.text?.toString().orEmpty(),
            )
            if (_binding == null) return@launch
            binding.btnChangePassword.isEnabled = true
            when (res) {
                is AppResult.Success -> {
                    binding.etOldPassword.setText("")
                    binding.etNewPassword.setText("")
                    binding.etConfirmNewPassword.setText("")
                    Toast.makeText(requireContext(), res.message ?: "Kata sandi diperbarui!", Toast.LENGTH_SHORT).show()
                }
                is AppResult.Error -> Toast.makeText(requireContext(), res.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
