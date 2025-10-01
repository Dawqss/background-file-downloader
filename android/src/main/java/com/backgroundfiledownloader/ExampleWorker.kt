package com.backgroundfiledownloader

import android.Manifest
import android.content.Context
import android.util.Log
import androidx.annotation.RequiresPermission
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

private const val TAG = "ExampleWorker"

class ExampleWorker(ctx: Context, params: WorkerParameters): CoroutineWorker(ctx, params) {
  val okHttpClient = OkHttpClient()

  @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
  override suspend fun doWork(): Result {
    makeStatusNotification("Start of work", applicationContext)

    return withContext(Dispatchers.IO) {
      val request = Request.Builder()
        .url("https://publicobject.com/helloworld.txt")
        .build()

      okHttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) throw IOException("Unexpected code $response")

        for ((name, value) in response.headers) {
          Log.d(TAG, "$name: $value")
        }

        Log.d(TAG, response.body!!.string())
      }

      return@withContext try {
        Result.success();
      } catch (throwable: Throwable) {
        Result.failure()
      }
    }
  }
}
