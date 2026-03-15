package com.example.module4_8

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.LifecycleOwner
import androidx.work.*
import java.util.*

class MainActivity : ComponentActivity() {

    private val workManager = WorkManager.getInstance(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                PhotoProcessingScreen(workManager, LocalLifecycleOwner.current)
            }
        }
    }
}

@Composable
fun PhotoProcessingScreen(
    workManager: WorkManager,
    lifecycleOwner: LifecycleOwner
) {
    var isProcessing by remember { mutableStateOf(false) }
    var currentStatus by remember { mutableStateOf("") }
    var currentProgress by remember { mutableStateOf(0f) } // 0f до 1f
    var resultText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }

    val workInfo = remember { mutableStateOf<WorkInfo?>(null) }

    LaunchedEffect(isProcessing) {
        if (isProcessing) {
            workManager.getWorkInfosForUniqueWorkLiveData("photo_processing")
                .observe(lifecycleOwner) { workInfos ->
                    workInfos?.lastOrNull()?.let { info ->
                        workInfo.value = info

                        val progress = info.progress
                        currentStatus = progress.getString(CompressWorker.STATUS) ?: ""
                        currentProgress = (progress.getInt(CompressWorker.PROGRESS, 0) / 100f)

                        when (info.state) {
                            WorkInfo.State.SUCCEEDED -> {
                                isProcessing = false
                                val url = info.outputData.getString("uploadedUrl") ?: ""
                                val path = info.outputData.getString("finalPath") ?: ""
                                resultText = "Готово! Фото загружено\nURL: $url\nПуть: $path"
                                errorText = ""
                            }
                            WorkInfo.State.FAILED -> {
                                isProcessing = false
                                errorText = info.outputData.getString("error") ?: "Неизвестная ошибка"
                                resultText = ""
                            }
                            WorkInfo.State.CANCELLED -> {
                                isProcessing = false
                                errorText = "Работа отменена"
                                resultText = ""
                            }
                            else -> {}
                        }
                    }
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Обработка фото",
            fontSize = 28.sp,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isProcessing) {
                    Text(
                        text = currentStatus.ifEmpty { "Подготовка..." },
                        fontSize = 18.sp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    LinearProgressIndicator(
                        progress = currentProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )

                    Text(
                        text = "${(currentProgress * 100).toInt()}%",
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                } else if (resultText.isNotEmpty()) {
                    Text(
                        text = "✅ Успешно!",
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        text = resultText,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                } else if (errorText.isNotEmpty()) {
                    Text(
                        text = "❌ Ошибка",
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        text = errorText,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(8.dp)
                    )
                } else {
                    Text(
                        text = "Готов к обработке",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                isProcessing = true
                resultText = ""
                errorText = ""
                startPhotoProcessing(workManager)
            },
            enabled = !isProcessing,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = if (isProcessing) "Обработка..." else "Начать обработку и загрузку",
                fontSize = 16.sp
            )
        }
    }
}

private fun startPhotoProcessing(workManager: WorkManager) {
    val compressWork = OneTimeWorkRequestBuilder<CompressWorker>()
        .setConstraints(
            Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()
        )
        .addTag("compress")
        .build()

    val watermarkWork = OneTimeWorkRequestBuilder<WatermarkWorker>()
        .addTag("watermark")
        .build()

    val uploadWork = OneTimeWorkRequestBuilder<UploadWorker>()
        .addTag("upload")
        .build()

    workManager
        .beginUniqueWork(
            "photo_processing",
            ExistingWorkPolicy.REPLACE,
            compressWork
        )
        .then(watermarkWork)
        .then(uploadWork)
        .enqueue()
}