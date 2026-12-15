package com.example.nutrimate.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import android.widget.ImageView
import android.widget.TextView
import com.example.nutrimate.data.entity.FoodEntity
import com.example.nutrimate.data.entity.UserEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Helper untuk menyimpan foto pilihan pengguna ke penyimpanan internal
 * dan menampilkannya tanpa library tambahan.
 *
 * Decode bitmap dilakukan di background thread + cache agar tidak memblokir UI
 * (penyebab umum "System UI isn't responding" saat scroll/masuk layar).
 */
object ImageUtils {

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Cache kecil berbasis memori (sekitar 1/16 memori yang tersedia).
    private val cache: LruCache<String, Bitmap> by lazy {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
        val cacheKb = (maxKb / 16).coerceAtLeast(4 * 1024)
        object : LruCache<String, Bitmap>(cacheKb) {
            override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
        }
    }

    fun copyToInternalStorage(context: Context, uri: Uri): String? {
        return runCatching {
            val folder = File(context.filesDir, "images")
            if (!folder.exists()) folder.mkdirs()

            val target = File(folder, "img_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            }
            target.absolutePath
        }.getOrNull()
    }

    fun loadBitmap(path: String, maxSize: Int = 1000): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) {
            sample *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return runCatching { BitmapFactory.decodeFile(path, options) }.getOrNull()
    }

    /** Load a drawable resource as a Bitmap by its name (e.g. "food_nasi_ayam"). */
    fun loadDrawableBitmap(context: Context, resName: String, maxSize: Int = 1000): Bitmap? {
        if (resName.isBlank()) return null
        val resId = context.resources.getIdentifier(resName, "drawable", context.packageName)
        if (resId == 0) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return runCatching { BitmapFactory.decodeResource(context.resources, resId, options) }.getOrNull()
    }

    private fun cacheKey(path: String, maxSize: Int): String = "$path@$maxSize"

    private fun getCached(key: String): Bitmap? = synchronized(cache) { cache.get(key) }
    private fun putCached(key: String, bmp: Bitmap) { synchronized(cache) { cache.put(key, bmp) } }

    fun bindFoodImage(imageView: ImageView, emojiView: TextView, food: FoodEntity) {
        val path = food.imagePath
        val key = cacheKey("food:$path", 720)
        imageView.tag = key

        // Fast path: cached
        val cached = getCached(key)
        if (cached != null) {
            imageView.setImageBitmap(cached)
            imageView.visibility = ImageView.VISIBLE
            emojiView.visibility = TextView.GONE
            return
        }

        // Show placeholder while loading to avoid flicker/empty flash
        imageView.setImageDrawable(null)
        imageView.visibility = ImageView.GONE
        emojiView.visibility = TextView.VISIBLE
        emojiView.text = food.emoji

        if (path.isBlank()) return

        val appContext = imageView.context.applicationContext
        ioScope.launch {
            val bitmap = runCatching {
                loadBitmap(path, 720) ?: loadDrawableBitmap(appContext, path, 720)
            }.getOrNull()
            if (bitmap != null) putCached(key, bitmap)
            withContext(Dispatchers.Main) {
                if (imageView.tag != key) return@withContext
                if (bitmap != null) {
                    imageView.setImageBitmap(bitmap)
                    imageView.visibility = ImageView.VISIBLE
                    emojiView.visibility = TextView.GONE
                } else {
                    imageView.setImageDrawable(null)
                    imageView.visibility = ImageView.GONE
                    emojiView.visibility = TextView.VISIBLE
                    emojiView.text = food.emoji
                }
            }
        }
    }

    fun bindAvatar(
        imageView: ImageView,
        initialView: TextView,
        user: UserEntity?
    ) {
        val path = user?.photoPath.orEmpty()
        val key = cacheKey("avatar:$path", 400)
        imageView.tag = key

        val initial = user?.fullName?.trim()?.firstOrNull()?.uppercaseChar() ?: 'N'
        val cached = if (path.isNotBlank()) getCached(key) else null
        if (cached != null) {
            imageView.setImageBitmap(cached)
            imageView.visibility = ImageView.VISIBLE
            initialView.visibility = TextView.GONE
            return
        }

        // Placeholder
        imageView.setImageDrawable(null)
        imageView.visibility = ImageView.GONE
        initialView.visibility = TextView.VISIBLE
        initialView.text = initial.toString()

        if (path.isBlank()) return
        ioScope.launch {
            val bitmap = loadBitmap(path, 400)
            if (bitmap != null) putCached(key, bitmap)
            withContext(Dispatchers.Main) {
                if (imageView.tag != key) return@withContext
                if (bitmap != null) {
                    imageView.setImageBitmap(bitmap)
                    imageView.visibility = ImageView.VISIBLE
                    initialView.visibility = TextView.GONE
                } else {
                    imageView.setImageDrawable(null)
                    imageView.visibility = ImageView.GONE
                    initialView.visibility = TextView.VISIBLE
                    initialView.text = initial.toString()
                }
            }
        }
    }
}
