package com.binus.marketplace.ui.product

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.binus.marketplace.BmartApp
import com.binus.marketplace.data.AppResult
import com.binus.marketplace.databinding.ActivityCreateEditProductBinding
import com.binus.marketplace.ui.adapters.PhotoPickerAdapter
import com.binus.marketplace.ui.util.AppleMotion
import com.binus.marketplace.ui.util.FormatUtils
import kotlinx.coroutines.launch

class CreateEditProductActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCreateEditProductBinding
    private val app by lazy { application as BmartApp }

    private val selectedPhotos = mutableListOf<String>()
    private lateinit var photoAdapter: PhotoPickerAdapter
    private var editProductId: Int = -1
    private var sampleCursor: Int = 0

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@registerForActivityResult
        if (selectedPhotos.size >= 10) {
            Toast.makeText(this, "Maksimal 10 foto.", Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        val dataUri = FormatUtils.uriToCompressedDataUri(this, uri)
        if (dataUri != null) {
            selectedPhotos.add(dataUri)
            refreshPhotos()
        } else {
            Toast.makeText(this, "Gagal membaca gambar.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppleMotion.registerIosModalTransitions(this)
        binding = ActivityCreateEditProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        editProductId = intent.getIntExtra(EXTRA_PRODUCT_ID, -1)

        photoAdapter = PhotoPickerAdapter { index ->
            if (index in selectedPhotos.indices) {
                selectedPhotos.removeAt(index)
                refreshPhotos()
            }
        }
        binding.rvPhotos.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvPhotos.adapter = photoAdapter

        binding.btnBack.setOnClickListener { finish() }
        binding.btnPickPhoto.setOnClickListener { pickImageLauncher.launch("image/*") }
        binding.btnAddSamplePhoto.setOnClickListener {
            if (selectedPhotos.size >= 10) {
                Toast.makeText(this, "Maksimal 10 foto.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val key = FormatUtils.sampleKeys[sampleCursor % FormatUtils.sampleKeys.size]
            sampleCursor++
            selectedPhotos.add(key)
            refreshPhotos()
        }
        binding.btnSubmit.setOnClickListener { submit() }

        if (editProductId > 0) {
            binding.tvHeaderTitle.text = "Edit Product"
            binding.btnSubmit.text = "Save Changes"
            loadExistingProduct(editProductId)
        } else {
            refreshPhotos()
        }
    }

    override fun finish() {
        super.finish()
        AppleMotion.applyIosModalExit(this)
    }

    private fun loadExistingProduct(id: Int) {
        lifecycleScope.launch {
            when (val res = app.repository.getProductDetail(id)) {
                is AppResult.Success -> {
                    val p = res.data
                    binding.etItemName.setText(p.itemName)
                    binding.etPrice.setText(p.price.toString())
                    binding.etDescription.setText(p.description)
                    selectedPhotos.clear()
                    selectedPhotos.addAll(p.images.map { it.imageData })
                    refreshPhotos()
                }
                is AppResult.Error -> {
                    Toast.makeText(this@CreateEditProductActivity, res.message, Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
    }

    private fun refreshPhotos() {
        binding.tvPhotosLabel.text = "Photos (${selectedPhotos.size}/10)"
        photoAdapter.submitList(selectedPhotos.toList())
    }

    private fun submit() {
        val name = binding.etItemName.text?.toString().orEmpty()
        val price = binding.etPrice.text?.toString()?.toLongOrNull() ?: 0L
        val description = binding.etDescription.text?.toString().orEmpty()

        binding.tvError.visibility = View.GONE
        binding.btnSubmit.isEnabled = false

        lifecycleScope.launch {
            val res = if (editProductId > 0) {
                app.repository.updateProduct(editProductId, name, price, description, selectedPhotos.toList())
            } else {
                app.repository.createProduct(name, price, description, selectedPhotos.toList())
            }

            when (res) {
                is AppResult.Success -> {
                    Toast.makeText(this@CreateEditProductActivity, res.message ?: "Berhasil disimpan!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                is AppResult.Error -> {
                    binding.btnSubmit.isEnabled = true
                    binding.tvError.text = res.message
                    binding.tvError.visibility = View.VISIBLE
                }
            }
        }
    }

    companion object {
        const val EXTRA_PRODUCT_ID = "extra_product_id"
    }
}
