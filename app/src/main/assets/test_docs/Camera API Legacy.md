# Работа с Camera API (Legacy Camera API)

## Использование Camera API (устаревший подход)

Применимо для: Android API 21-27

Класс: android.hardware.Camera (deprecated)

## Инициализация камеры

```kotlin
private var camera: Camera? = null

fun openCamera() {
    try {
        camera = Camera.open(0) // 0 - задняя камера
        val parameters = camera?.parameters
        
        // Установка размера preview
        parameters?.setPreviewSize(1920, 1080)
        
        // Установка focus mode
        parameters?.focusMode = Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE
        
        // Установка flash mode
        parameters?.flashMode = Camera.Parameters.FLASH_MODE_AUTO
        
        camera?.parameters = parameters
        camera?.setPreviewDisplay(surfaceHolder)
        camera?.startPreview()
        
    } catch (e: Exception) {
        Log.e("Camera", "Error opening camera: ${e.message}")
    }
}
```

## Захват фото

```kotlin
fun takePicture() {
    camera?.takePicture(
        null, // shutter callback
        null, // raw callback
        { data, _ ->
            // data - byte array с JPEG
            val bitmap = BitmapFactory.decodeByteArray(data, 0, data.size)
            saveBitmap(bitmap)
        }
    )
}
```

## Освобождение ресурсов

ВАЖНО: Всегда вызывайте в onPause():

```kotlin
override fun onPause() {
    super.onPause()
    camera?.stopPreview()
    camera?.release()
    camera = null
}
```

## Разрешения в манифесте

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-feature android:name="android.hardware.camera" />
```

Примечание: Не требует runtime permissions для API < 23

