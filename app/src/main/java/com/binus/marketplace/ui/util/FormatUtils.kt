package com.binus.marketplace.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.view.View
import android.widget.ImageView
import coil.load
import com.binus.marketplace.R
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.util.Locale

object FormatUtils {
    private val sampleDrawables = mapOf(
        "drawable://img_sample_calculator" to R.drawable.img_sample_calculator,
        "drawable://img_sample_backpack" to R.drawable.img_sample_backpack,
        "drawable://img_sample_mouse" to R.drawable.img_sample_mouse,
        "drawable://img_sample_keyboard" to R.drawable.img_sample_keyboard,
        "drawable://img_sample_headset" to R.drawable.img_sample_headset,
        "drawable://img_sample_stand" to R.drawable.img_sample_stand,
    )

    private val avatarDrawables = mapOf(
        "drawable://avatar_budi" to R.drawable.avatar_budi,
        "drawable://avatar_siti" to R.drawable.avatar_siti,
    )

    private val allBundledDrawables = sampleDrawables + avatarDrawables

    val sampleKeys: List<String> = sampleDrawables.keys.toList()

    fun formatRupiah(price: Long): String {
        val formatter = NumberFormat.getInstance(Locale("in", "ID"))
        return "Rp ${formatter.format(price)}"
    }

    fun formatShortDate(iso: String): String {
        val clean = iso.trim()
        if (clean.length < 10) return clean
        val date = clean.substring(0, 10)
        val time = if (clean.length >= 16) " ${clean.substring(11, 16)}" else ""
        return "$date$time"
    }

    fun loadProductImage(imageView: ImageView, imageData: String?) {
        if (imageData.isNullOrBlank()) {
            imageView.setImageResource(R.drawable.ic_image_placeholder)
            return
        }
        val drawableRes = allBundledDrawables[imageData]
        if (drawableRes != null) {
            imageView.setImageResource(drawableRes)
            return
        }
        if (imageData.startsWith("data:image")) {
            val bitmap = decodeBase64DataUri(imageData)
            if (bitmap != null) {
                imageView.setImageBitmap(bitmap)
                return
            }
        }
        imageView.load(imageData) {
            placeholder(R.drawable.ic_image_placeholder)
            error(R.drawable.ic_image_placeholder)
        }
    }

    fun loadAvatar(imageView: ImageView, imageData: String?, fallbackView: View? = null) {
        if (imageData.isNullOrBlank()) {
            imageView.visibility = View.GONE
            fallbackView?.visibility = View.VISIBLE
            return
        }
        imageView.visibility = View.VISIBLE
        fallbackView?.visibility = View.GONE
        loadProductImage(imageView, imageData)
    }

    fun decodeBase64DataUri(dataUri: String): Bitmap? = runCatching {
        val commaIndex = dataUri.indexOf(',')
        val encoded = if (commaIndex >= 0) dataUri.substring(commaIndex + 1) else dataUri
        val bytes = Base64.decode(encoded, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()

    fun uriToCompressedDataUri(context: Context, uri: Uri, maxDim: Int = 720): String? = runCatching {
        val stream = context.contentResolver.openInputStream(uri) ?: return null
        val original = stream.use { BitmapFactory.decodeStream(it) } ?: return null
        val scale = minOf(1f, maxDim.toFloat() / maxOf(original.width, original.height).coerceAtLeast(1))
        val targetW = (original.width * scale).toInt().coerceAtLeast(1)
        val targetH = (original.height * scale).toInt().coerceAtLeast(1)
        val resized = if (scale < 1f) Bitmap.createScaledBitmap(original, targetW, targetH, true) else original
        val out = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 78, out)
        val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        "data:image/jpeg;base64,$encoded"
    }.getOrNull()
}
