# Основы Kotlin

## Переменные
В Kotlin есть два типа переменных:
- `val` - неизменяемая переменная (read-only)
- `var` - изменяемая переменная

Пример:
```kotlin
val name = "Android"  // Нельзя изменить
var count = 0         // Можно изменить
```

## Null Safety
Kotlin имеет встроенную защиту от null:
- `String` - не может быть null
- `String?` - может быть null

Безопасный вызов: `text?.length`

## Функции
```kotlin
fun sum(a: Int, b: Int): Int {
    return a + b
}

// Короткая форма
fun multiply(a: Int, b: Int) = a * b
```

## Классы данных
```kotlin
data class User(
    val id: Long,
    val name: String,
    val email: String?
)
```

Data классы автоматически генерируют equals(), hashCode(), toString() и copy().

