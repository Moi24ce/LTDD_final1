package com.example.cuoiki2.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.drawable.GradientDrawable
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.widget.ImageView
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import coil.load
import coil.transform.CircleCropTransformation
import com.example.cuoiki2.R
import java.io.ByteArrayOutputStream
import kotlin.math.min

fun Context.dpToPx(dp: Int) = (dp * resources.displayMetrics.density).toInt()

fun ImageView.loadUserAvatar(
    avatarUrl: String,
    defaultPaddingDp: Int = 18,
    @ColorRes defaultTintRes: Int? = R.color.tint_medium_gray
) {
    fun applyDefaultAvatar() {
        val pad = context.dpToPx(defaultPaddingDp)
        setPadding(pad, pad, pad, pad)
        imageTintList = defaultTintRes?.let { ContextCompat.getColorStateList(context, it) }
        setImageResource(R.drawable.ic_person)
    }

    val trimmed = avatarUrl.trim()
    if (trimmed.isBlank()) {
        applyDefaultAvatar()
        return
    }

    val data: Any = if (trimmed.startsWith("data:image", ignoreCase = true) && trimmed.contains("base64,")) {
        try {
            Base64.decode(trimmed.substringAfter("base64,"), Base64.DEFAULT)
        } catch (_: Exception) {
            applyDefaultAvatar()
            return
        }
    } else {
        trimmed
    }

    setPadding(0, 0, 0, 0)
    imageTintList = null
    load(data) {
        crossfade(true)
        transformations(CircleCropTransformation())
        placeholder(R.drawable.ic_person)
        error(R.drawable.ic_person)
        fallback(R.drawable.ic_person)
    }
}

fun Context.encodeAvatarToDataUri(
    uri: Uri,
    targetSizePx: Int = 256,
    jpegQuality: Int = 80
): String? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= targetSizePx &&
            bounds.outHeight / (sampleSize * 2) >= targetSizePx
        ) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val orientation = contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val oriented = rotateBitmapIfNeeded(decoded, orientation)
        if (oriented !== decoded) decoded.recycle()

        val side = min(oriented.width, oriented.height)
        val xOffset = (oriented.width - side) / 2
        val yOffset = (oriented.height - side) / 2
        val cropped = Bitmap.createBitmap(oriented, xOffset, yOffset, side, side)
        if (cropped !== oriented) oriented.recycle()

        val scaled = if (side != targetSizePx) {
            Bitmap.createScaledBitmap(cropped, targetSizePx, targetSizePx, true).also {
                if (it !== cropped) cropped.recycle()
            }
        } else {
            cropped
        }

        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, output)
        scaled.recycle()

        val base64 = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        "data:image/jpeg;base64,$base64"
    } catch (_: Exception) {
        null
    }
}

private fun rotateBitmapIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> return bitmap
    }
    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

fun ImageView.loadProductImage(imageUrl: String, colorHex: String = "#F0E8DC", cornerRadiusDp: Float = 12f) {
    val bgColor = try {
        Color.parseColor(colorHex.ifBlank { "#F0E8DC" })
    } catch (_: Exception) {
        Color.parseColor("#F0E8DC")
    }
    background = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = cornerRadiusDp * resources.displayMetrics.density
        setColor(bgColor)
    }
    clipToOutline = true

    if (imageUrl.isNotBlank()) {
        load(imageUrl.trim()) {
            crossfade(true)
            placeholder(R.drawable.bg_product_placeholder)
            error(R.drawable.bg_product_placeholder)
            fallback(R.drawable.bg_product_placeholder)
        }
    } else {
        setImageResource(R.drawable.bg_product_placeholder)
    }
}

fun orderStatusColors(status: String): Pair<String, String> = when (status) {
    "Chờ xác nhận" -> "#F59E0B" to "#FFF8E1"
    "Đã xác nhận"  -> "#1565C0" to "#E3F2FD"
    "Đang giao"    -> "#6A1B9A" to "#F3E5F5"
    "Đã giao"      -> "#2E7D32" to "#E8F5E9"
    "Đã hủy"       -> "#E53935" to "#FFEBEE"
    else           -> "#9E9E9E" to "#F5F5F5"
}
