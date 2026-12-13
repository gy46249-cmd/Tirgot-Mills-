package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object AppShareHelper {
  suspend fun shareInstalledAppApk(
    context: Context,
    playerName: String,
    roomCode: String? = null,
  ): Result<Unit> {
    return runCatching {
      val apkFile =
        withContext(Dispatchers.IO) {
          val sourcePath = context.applicationInfo?.sourceDir
            ?: error("App package file unavailable on this device.")
          val sourceFile = File(sourcePath)
          if (!sourceFile.exists() || !sourceFile.canRead()) {
            error("Unable to read installed app APK.")
          }
          val shareDir = File(context.cacheDir, "share").apply { mkdirs() }
          val targetFile = File(shareDir, "Mills.apk")
          sourceFile.inputStream().use { input ->
            targetFile.outputStream().use { output ->
              input.copyTo(output)
            }
          }
          targetFile
        }

      val uri =
        FileProvider.getUriForFile(
          context,
          "${context.packageName}.fileprovider",
          apkFile,
        )

      val cleanName = playerName.trim().ifBlank { "Player" }
      val note =
        if (!roomCode.isNullOrBlank()) {
          "Install Mills and join $cleanName's match with Room Code: $roomCode"
        } else {
          "Install Mills to play Nine Men's Morris together with $cleanName!"
        }

      val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "application/vnd.android.package-archive"
          putExtra(Intent.EXTRA_STREAM, uri)
          putExtra(Intent.EXTRA_SUBJECT, "Mills Game APK")
          putExtra(Intent.EXTRA_TEXT, note)
          clipData = ClipData.newRawUri("Mills.apk", uri)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      val chooser = Intent.createChooser(shareIntent, "Send Mills App APK")
      chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
      context.startActivity(chooser)
    }
  }
}
