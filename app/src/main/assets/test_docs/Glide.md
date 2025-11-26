# Загрузка изображений с Glide

## Glide - популярная библиотека для загрузки изображений

Применимо для: Android API 14+

Библиотека: com.github.bumptech.glide:glide:4.16.0

## Добавление зависимости

```gradle
dependencies {
    implementation 'com.github.bumptech.glide:glide:4.16.0'
    annotationProcessor 'com.github.bumptech.glide:compiler:4.16.0'
    // Для Kotlin используйте kapt вместо annotationProcessor
}
```

## Базовая загрузка

```kotlin
Glide.with(context)
    .load(imageUrl)
    .into(imageView)
```

## Загрузка с настройками

```kotlin
Glide.with(context)
    .load(imageUrl)
    .placeholder(R.drawable.placeholder) // показать пока грузится
    .error(R.drawable.error_image)       // показать при ошибке
    .centerCrop()                         // масштабирование
    .into(imageView)
```

## Продвинутые опции

```kotlin
Glide.with(context)
    .load(imageUrl)
    .apply(
        RequestOptions()
            .placeholder(R.drawable.placeholder)
            .error(R.drawable.error_image)
            .diskCacheStrategy(DiskCacheStrategy.ALL) // кешировать все
            .timeout(10000) // таймаут 10 сек
            .override(500, 500) // изменить размер
    )
    .transition(DrawableTransitionOptions.withCrossFade()) // плавный переход
    .into(imageView)
```

## Загрузка в круглый ImageView

```kotlin
Glide.with(context)
    .load(imageUrl)
    .circleCrop() // ВАЖНО: используйте circleCrop(), а не centerCrop()
    .into(imageView)
```

## Предзагрузка изображений

```kotlin
fun preloadImages(urls: List<String>) {
    urls.forEach { url ->
        Glide.with(context)
            .load(url)
            .preload()
    }
}
```

## Очистка кеша

```kotlin
// Очистка кеша в памяти (вызывать в UI потоке)
Glide.get(context).clearMemory()

// Очистка дискового кеша (вызывать в background потоке)
GlobalScope.launch(Dispatchers.IO) {
    Glide.get(context).clearDiskCache()
}
```

## Отмена загрузки

```kotlin
Glide.with(context).clear(imageView)
```

## Ключевые особенности Glide

✅ Автоматическое управление памятью по lifecycle
✅ Многоуровневое кеширование (память + диск)
✅ Поддержка GIF и видео
✅ Thumbnail support - сначала низкое качество, потом полное
✅ Трансформации из коробки
⚠️ Больший размер библиотеки (~500KB)

