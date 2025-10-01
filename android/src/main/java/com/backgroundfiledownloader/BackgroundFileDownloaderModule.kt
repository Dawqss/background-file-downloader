package com.backgroundfiledownloader

import androidx.work.OneTimeWorkRequest
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.module.annotations.ReactModule

import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest

@ReactModule(name = BackgroundFileDownloaderModule.NAME)
class BackgroundFileDownloaderModule(reactContext: ReactApplicationContext) :
  NativeBackgroundFileDownloaderSpec(reactContext) {

  override fun getName(): String {
    return NAME
  }

  // Example method
  // See https://reactnative.dev/docs/native-modules-android
  override fun multiply(a: Double, b: Double): Double {
    val req = OneTimeWorkRequestBuilder<ExampleWorker>().build()
    WorkManager.getInstance(reactApplicationContext).enqueue(req)

    return a * b
  }

  companion object {
    const val NAME = "BackgroundFileDownloader"
  }
}
