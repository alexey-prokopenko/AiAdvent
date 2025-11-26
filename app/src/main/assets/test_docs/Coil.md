# Загрузка изображений с Coil

## Coil - современная Kotlin-first библиотека

Применимо для: Android API 21+

Библиотека: io.coil-kt:coil:2.5.0

## Добавление зависимости

```gradle
dependencies {
    implementation 'io.coil-kt:coil:2.5.0'
}
```

## Базовая загрузка (extension function)

```kotlin
imageView.load(imageUrl)
```

## Загрузка с настройками

```kotlin
imageView.load(imageUrl) {
    placeholder(R.drawable.placeholder)
    error(R.drawable.error_image)
    crossfade(true)                    // плавный переход
    crossfade(300)                     // длительность в мс
    transformations(CircleCropTransformation())
}
```

## Продвинутые опции

```kotlin
imageView.load(imageUrl) {
    placeholder(R.drawable.placeholder)
    error(R.drawable.error_image)
    memoryCachePolicy(CachePolicy.ENABLED)
    diskCachePolicy(CachePolicy.ENABLED)
    networkCachePolicy(CachePolicy.ENABLED)
    size(500, 500)                     // изменить размер
    scale(Scale.FILL)
}
```

## Загрузка в круглый ImageView

```kotlin
imageView.load(imageUrl) {
    transformations(CircleCropTransformation()) // ВАЖНО: через transformations
}
```

## Suspend функции для корутин

```kotlin
suspend fun loadBitmap(url: String): Bitmap? {
    val request = ImageRequest.Builder(context)
        .data(url)
        .build()
    
    val result = context.imageLoader.execute(request)
    return (result.drawable as? BitmapDrawable)?.bitmap
}

// Использование
lifecycleScope.launch {
    val bitmap = loadBitmap(imageUrl)
    // делаем что-то с bitmap
}
```

## Предзагрузка изображений

```kotlin
fun preloadImages(urls: List<String>) {
    urls.forEach { url ->
        val request = ImageRequest.Builder(context)
            .data(url)
            .build()
        context.imageLoader.enqueue(request)
    }
}
```

## Очистка кеша

```kotlin
// Очистка кеша в памяти
imageLoader.memoryCache?.clear()

// Очистка дискового кеша
lifecycleScope.launch(Dispatchers.IO) {
    imageLoader.diskCache?.clear()
}
```

## Отмена загрузки

```kotlin
imageView.clear() // extension для ImageView
```

## Ключевые особенности Coil

✅ Kotlin-first - корутины, extension функции
✅ Легковесная (~200KB меньше чем Glide)
✅ Современный API - более лаконичный
✅ Поддержка suspend функций
✅ Автоматическое управление lifecycle
⚠️ Только для Kotlin проектов
⚠️ Требует API 21+ (Glide поддерживает API 14+)

