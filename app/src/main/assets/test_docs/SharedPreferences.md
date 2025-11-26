# Хранение данных с SharedPreferences

## SharedPreferences - простое key-value хранилище

Применимо для: Все версии Android

Подходит для: Небольших примитивных данных (настройки, флаги)

## Сохранение данных

```kotlin
fun saveUserSettings(username: String, isDarkMode: Boolean, fontSize: Int) {
    val sharedPref = getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
    
    with(sharedPref.edit()) {
        putString("username", username)
        putBoolean("dark_mode", isDarkMode)
        putInt("font_size", fontSize)
        apply() // асинхронно
        // или commit() - синхронно
    }
}
```

## Чтение данных

```kotlin
fun loadUserSettings(): UserSettings {
    val sharedPref = getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
    
    return UserSettings(
        username = sharedPref.getString("username", "Guest") ?: "Guest",
        isDarkMode = sharedPref.getBoolean("dark_mode", false),
        fontSize = sharedPref.getInt("font_size", 14)
    )
}
```

## Удаление данных

```kotlin
fun clearSettings() {
    val sharedPref = getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
    sharedPref.edit().clear().apply()
}
```

## Важные ограничения

- Максимальный размер: нет жесткого лимита, но рекомендуется < 1 MB
- Не подходит для: сложных объектов, списков, больших данных
- Не шифруется по умолчанию
- Работает синхронно в главном потоке при commit()

## Когда использовать

✅ Настройки приложения
✅ Флаги (первый запуск, показать туториал)
✅ Простые данные пользователя
❌ Пароли и токены (используйте EncryptedSharedPreferences)
❌ Большие объемы данных (используйте Room)

