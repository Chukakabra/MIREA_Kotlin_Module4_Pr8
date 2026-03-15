package com.example.module4_8

import android.content.Context
import androidx.work.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

data class PhotoData(
    val originalPath: String = "",
    val compressedPath: String = "",
    val watermarkedPath: String = "",
    val uploadedUrl: String = ""
)

class CompressWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    companion object {
        const val PROGRESS = "PROGRESS"
        const val STATUS = "STATUS"
    }

    override suspend fun doWork(): Result {
        return withContext(Dispatchers.IO) {
            try {
                for (i in 1..10) {
                    delay(300)
                    setProgress(workDataOf(
                        PROGRESS to i * 10,
                        STATUS to "Сжимаем фото..."
                    ))
                }

                val compressedPath = "/storage/compressed_${System.currentTimeMillis()}.jpg"

                val outputData = workDataOf(
                    "compressedPath" to compressedPath
                )

                Result.success(outputData)
            } catch (e: Exception) {
                Result.failure(workDataOf(
                    "error" to "Ошибка сжатия: ${e.message}"
                ))
            }
        }
    }
}

class WatermarkWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return withContext(Dispatchers.IO) {
            try {
                val compressedPath = inputData.getString("compressedPath") ?: return@withContext Result.failure(
                    workDataOf("error" to "Нет пути к сжатому фото")
                )

                for (i in 1..10) {
                    delay(250)
                    setProgress(workDataOf(
                        CompressWorker.PROGRESS to i * 10,
                        CompressWorker.STATUS to "Добавляем водяной знак..."
                    ))
                }

                val watermarkedPath = "/storage/watermarked_${System.currentTimeMillis()}.jpg"

                val outputData = workDataOf(
                    "watermarkedPath" to watermarkedPath
                )

                Result.success(outputData)
            } catch (e: Exception) {
                Result.failure(workDataOf(
                    "error" to "Ошибка добавления водяного знака: ${e.message}"
                ))
            }
        }
    }
}

class UploadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return withContext(Dispatchers.IO) {
            try {
                val watermarkedPath = inputData.getString("watermarkedPath") ?: return@withContext Result.failure(
                    workDataOf("error" to "Нет пути к фото с водяным знаком")
                )

                for (i in 1..10) {
                    delay(400)
                    setProgress(workDataOf(
                        CompressWorker.PROGRESS to i * 10,
                        CompressWorker.STATUS to "Загружаем фото в облако..."
                    ))
                }

                val uploadedUrl = "https://cloud.example.com/photos/photo_${System.currentTimeMillis()}.jpg"

                val outputData = workDataOf(
                    "uploadedUrl" to uploadedUrl,
                    "finalPath" to watermarkedPath
                )

                Result.success(outputData)
            } catch (e: Exception) {
                Result.failure(workDataOf(
                    "error" to "Ошибка загрузки: ${e.message}"
                ))
            }
        }
    }
}