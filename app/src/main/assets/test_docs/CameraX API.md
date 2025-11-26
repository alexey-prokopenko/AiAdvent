# Работа с CameraX API (современный подход)

## Использование CameraX API (рекомендуется)

Применимо для: Android API 21+

Библиотека: androidx.camera:camera-camera2:1.3.0

## Добавление зависимостей

```gradle
dependencies {
    def camerax_version = "1.3.0"
    implementation "androidx.camera:camera-core:${camerax_version}"
    implementation "androidx.camera:camera-camera2:${camerax_version}"
    implementation "androidx.camera:camera-lifecycle:${camerax_version}"
}
```

## Инициализация камеры

```kotlin
private lateinit var cameraProvider: ProcessCameraProvider
private var imageCapture: ImageCapture? = null

fun startCamera() {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
    
    cameraProviderFuture.addListener({
        cameraProvider = cameraProviderFuture.get()
        
        // Preview use case
        val preview = Preview.Builder().build()
        
        // ImageCapture use case
        imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setFlashMode(ImageCapture.FLASH_MODE_AUTO)
            .build()
        
        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
        
        try {
            // ВАЖНО: сначала unbind, потом bind
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                this, 
                cameraSelector, 
                preview, 
                imageCapture
            )
            
            preview.setSurfaceProvider(previewView.surfaceProvider)
            
        } catch(e: Exception) {
            Log.e("CameraX", "Binding failed", e)
        }
        
    }, ContextCompat.getMainExecutor(this))
}
```

## Захват фото

```kotlin
fun takePhoto() {
    val imageCapture = imageCapture ?: return
    
    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
    
    imageCapture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(this),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                Log.d("CameraX", "Photo saved: ${output.savedUri}")
            }
            
            override fun onError(exception: ImageCaptureException) {
                Log.e("CameraX", "Photo capture failed: ${exception.message}", exception)
            }
        }
    )
}
```

## Освобождение ресурсов

НЕ ТРЕБУЕТСЯ вручную - CameraX автоматически управляется через Lifecycle

## Разрешения

```xml
<uses-permission android:name="android.permission.CAMERA" />
```

ВАЖНО: Требуется runtime permissions для API >= 23:

```kotlin
if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) 
    != PackageManager.PERMISSION_GRANTED) {
    ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 100)
}
```

