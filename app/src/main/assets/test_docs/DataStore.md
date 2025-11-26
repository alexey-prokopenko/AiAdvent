# Хранение данных с DataStore

## DataStore - современная замена SharedPreferences

Применимо для: Android API 14+

Библиотека: androidx.datastore:datastore-preferences:1.0.0

## Добавление зависимости

```gradle
dependencies {
    implementation "androidx.datastore:datastore-preferences:1.0.0"
}
```

## Создание DataStore

```kotlin
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

object PreferencesKeys {
    val USERNAME = stringPreferencesKey("username")
    val DARK_MODE = booleanPreferencesKey("dark_mode")
    val FONT_SIZE = intPreferencesKey("font_size")
}
```

## Сохранение данных (асинхронно)

```kotlin
suspend fun saveUserSettings(username: String, isDarkMode: Boolean, fontSize: Int) {
    dataStore.edit { preferences ->
        preferences[PreferencesKeys.USERNAME] = username
        preferences[PreferencesKeys.DARK_MODE] = isDarkMode
        preferences[PreferencesKeys.FONT_SIZE] = fontSize
    }
}

// Использование в корутине
lifecycleScope.launch {
    saveUserSettings("John", true, 16)
}
```

## Чтение данных (как Flow)

```kotlin
val userSettingsFlow: Flow<UserSettings> = dataStore.data
    .catch { exception ->
        if (exception is IOException) {
            emit(emptyPreferences())
        } else {
            throw exception
        }
    }
    .map { preferences ->
        UserSettings(
            username = preferences[PreferencesKeys.USERNAME] ?: "Guest",
            isDarkMode = preferences[PreferencesKeys.DARK_MODE] ?: false,
            fontSize = preferences[PreferencesKeys.FONT_SIZE] ?: 14
        )
    }

// Подписка на изменения
lifecycleScope.launch {
    userSettingsFlow.collect { settings ->
        updateUI(settings)
    }
}
```

## Удаление данных

```kotlin
suspend fun clearSettings() {
    dataStore.edit { preferences ->
        preferences.clear()
    }
}
```

## Ключевые отличия от SharedPreferences

✅ Полностью асинхронный - не блокирует UI thread
✅ Type-safe - строгая типизация через ключи
✅ Поддержка корутин и Flow - реактивные обновления
✅ Транзакционность - атомарные операции
✅ Обработка ошибок - встроенная поддержка

## Когда использовать

✅ Все случаи SharedPreferences (современная замена)
✅ Когда нужна реактивность (Flow)
✅ Асинхронное сохранение без блокировки UI
❌ Если проект не использует корутины (оставайтесь на SharedPreferences)

