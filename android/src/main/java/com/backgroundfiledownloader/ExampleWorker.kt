package com.backgroundfiledownloader

import android.Manifest
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.util.Log
import androidx.annotation.RequiresPermission
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val TAG = "ExampleWorker"

class ExampleWorker(ctx: Context, params: WorkerParameters): CoroutineWorker(ctx, params) {
  val okHttpClient by lazy {
    OkHttpClient.Builder()
      .callTimeout(30, TimeUnit.SECONDS)
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .build()
  }

  @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
  override suspend fun doWork(): Result {
    makeStatusNotification("Start of work", applicationContext)

    return withContext(Dispatchers.IO) {
      val urls = inputData.getStringArray("urls")?.toList().orEmpty()
      if (urls.isEmpty()) return@withContext Result.failure(
        workDataOf("error" to "No URLs provided")
      )

      val baseDir = File(
        applicationContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
        "batch-${id}"
      ).apply { mkdirs() }

      val saved = mutableListOf<String>()
      val failed = mutableListOf<String>()

      urls.forEachIndexed { index, url ->
        ensureActive() // cooperative cancel

        setProgress(
          workDataOf(
            "current" to (index + 1),
            "total" to urls.size,
            "percent" to (((index).toFloat() / urls.size) * 100).toInt(),
            "lastUrl" to url
          )
        )

        try {
          val dst = File(baseDir, chooseFileName(url))
          downloadToFile(url, dst)
          saved += dst.absolutePath
        } catch (t: Throwable) {
          failed += url
        }
      }

      // final 100% progress
      setProgress(workDataOf("current" to urls.size, "total" to urls.size, "percent" to 100))

      when {
        failed.isEmpty() -> return@withContext Result.success(workDataOf("saved" to saved.toTypedArray()))
        saved.isEmpty()  -> return@withContext Result.failure(workDataOf("failed" to failed.toTypedArray()))
        else             -> return@withContext Result.success(
          workDataOf(
            "saved" to saved.toTypedArray(),
            "failed" to failed.toTypedArray()
          )
        )
      }
    }
  }

  private fun chooseFileName(url: String): String {
    return Uri.parse(url).lastPathSegment?.takeIf { it.isNotBlank() }
      ?: "file-${System.currentTimeMillis()}"
  }

  @Throws(IOException::class)
  private fun downloadToFile(url: String, outFile: File) {
    val req = Request.Builder().url(url).build()
    okHttpClient.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) throw IOException("HTTP ${resp.code} for $url")
      resp.body?.byteStream().use { byteStream ->
        FileOutputStream(outFile).use { out ->
          if (byteStream == null) throw IOException("Empty body for $url")
          byteStream.copyTo(out)
        }
      }
    }
  }
}
