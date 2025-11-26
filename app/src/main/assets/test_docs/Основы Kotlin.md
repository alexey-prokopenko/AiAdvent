# Основы Kotlin

## Введение в Kotlin
Kotlin - это современный статически типизированный язык программирования, который работает на JVM и может компилироваться в JavaScript или нативный код. Он был разработан компанией JetBrains и официально поддерживается Google для разработки Android приложений.

## Переменные и типы данных

### Переменные
В Kotlin есть два типа переменных:
- `val` - неизменяемая переменная (read-only), похожа на `final` в Java
- `var` - изменяемая переменная, может быть переприсвоена

Примеры использования:
```kotlin
val name = "Android"  // Нельзя изменить после инициализации
var count = 0         // Можно изменить в любое время
count = 10            // Это допустимо
// name = "New Name"  // Это вызовет ошибку компиляции
```

### Типы данных
Kotlin имеет богатую систему типов:
- Числовые типы: `Int`, `Long`, `Short`, `Byte`, `Double`, `Float`
- Символьный тип: `Char`
- Логический тип: `Boolean`
- Строковый тип: `String`
- Массивы: `Array<T>`, `IntArray`, `DoubleArray` и т.д.

```kotlin
val number: Int = 42
val pi: Double = 3.14159
val letter: Char = 'A'
val isActive: Boolean = true
val message: String = "Hello, Kotlin!"
```

### Выведение типов
Kotlin может автоматически определять тип переменной:
```kotlin
val x = 10        // Int
val y = 3.14      // Double
val text = "Hi"   // String
```

## Null Safety
Kotlin имеет встроенную защиту от null, что помогает избежать NullPointerException:

### Nullable и Non-nullable типы
- `String` - не может быть null (non-nullable)
- `String?` - может быть null (nullable)

```kotlin
var nonNullString: String = "Hello"  // Не может быть null
var nullableString: String? = null   // Может быть null

// nonNullString = null  // Ошибка компиляции!
nullableString = "World" // Это допустимо
```

### Безопасные операции
```kotlin
val length: Int? = text?.length  // Безопасный вызов, возвращает Int?
val lengthOrZero = text?.length ?: 0  // Elvis оператор
val lengthNotNull = text!!.length  // Not-null assertion (опасно!)
```

### Безопасное приведение типов
```kotlin
val obj: Any = "String"
val str: String? = obj as? String  // Безопасное приведение
```

## Функции

### Обычные функции
```kotlin
fun sum(a: Int, b: Int): Int {
    return a + b
}

// Короткая форма (single expression)
fun multiply(a: Int, b: Int) = a * b

// Функция без возвращаемого значения
fun printSum(a: Int, b: Int): Unit {
    println("Sum: ${a + b}")
}
// Unit можно опустить
fun printSum(a: Int, b: Int) {
    println("Sum: ${a + b}")
}
```

### Параметры по умолчанию
```kotlin
fun greet(name: String = "Guest", greeting: String = "Hello") {
    println("$greeting, $name!")
}

greet()                    // Hello, Guest!
greet("Alice")             // Hello, Alice!
greet("Bob", "Hi")         // Hi, Bob!
greet(greeting = "Hey")    // Hey, Guest! (именованные параметры)
```

### Функции высшего порядка
```kotlin
fun operation(x: Int, y: Int, op: (Int, Int) -> Int): Int {
    return op(x, y)
}

val result = operation(5, 3) { a, b -> a + b }  // 8
```

### Lambda выражения
```kotlin
val numbers = listOf(1, 2, 3, 4, 5)
val doubled = numbers.map { it * 2 }  // [2, 4, 6, 8, 10]
val evens = numbers.filter { it % 2 == 0 }  // [2, 4]
val sum = numbers.reduce { acc, n -> acc + n }  // 15
```

## Классы и объекты

### Обычные классы
```kotlin
class Person(val name: String, var age: Int) {
    fun introduce() {
        println("Hi, I'm $name and I'm $age years old")
    }
}

val person = Person("Alice", 30)
person.introduce()
person.age = 31  // Можно изменить, так как age - var
```

### Data классы
Data классы автоматически генерируют полезные методы:
- `equals()` и `hashCode()`
- `toString()`
- `copy()`
- `componentN()` функции для деструктуризации

```kotlin
data class User(
    val id: Long,
    val name: String,
    val email: String?
)

val user1 = User(1, "Alice", "alice@example.com")
val user2 = user1.copy(id = 2, name = "Bob")
println(user1)  // User(id=1, name=Alice, email=alice@example.com)

// Деструктуризация
val (id, name, email) = user1
println("ID: $id, Name: $name")
```

### Sealed классы
Sealed классы ограничивают иерархию наследования:
```kotlin
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val message: String) : Result<Nothing>()
}

fun handleResult(result: Result<String>) {
    when (result) {
        is Result.Success -> println("Success: ${result.data}")
        is Result.Error -> println("Error: ${result.message}")
    }
}
```

### Object (Singleton)
```kotlin
object DatabaseManager {
    fun connect() {
        println("Connecting to database...")
    }
}

DatabaseManager.connect()  // Использование singleton
```

### Companion Object
```kotlin
class MyClass {
    companion object {
        const val CONSTANT = "Constant value"
        fun create(): MyClass = MyClass()
    }
}

val instance = MyClass.create()
println(MyClass.CONSTANT)
```

## Коллекции

### Списки (Lists)
```kotlin
val immutableList = listOf(1, 2, 3, 4, 5)
val mutableList = mutableListOf(1, 2, 3)
mutableList.add(4)
mutableList.remove(1)

// Операции с коллекциями
val doubled = immutableList.map { it * 2 }
val evens = immutableList.filter { it % 2 == 0 }
val sum = immutableList.sum()
val max = immutableList.maxOrNull()
```

### Множества (Sets)
```kotlin
val set = setOf(1, 2, 3, 3, 4)  // [1, 2, 3, 4] - дубликаты удалены
val mutableSet = mutableSetOf(1, 2, 3)
mutableSet.add(4)
mutableSet.remove(2)
```

### Ассоциативные массивы (Maps)
```kotlin
val map = mapOf(
    "Alice" to 25,
    "Bob" to 30,
    "Charlie" to 35
)

val mutableMap = mutableMapOf<String, Int>()
mutableMap["David"] = 28
mutableMap.put("Eve", 32)

// Итерация
for ((name, age) in map) {
    println("$name is $age years old")
}
```

## Управляющие конструкции

### Условные выражения
```kotlin
// if-else как выражение
val max = if (a > b) a else b

// when (аналог switch)
when (x) {
    1 -> println("One")
    2, 3 -> println("Two or Three")
    in 4..10 -> println("Between 4 and 10")
    is String -> println("It's a string")
    else -> println("Something else")
}

// when как выражение
val description = when {
    x > 0 -> "Positive"
    x < 0 -> "Negative"
    else -> "Zero"
}
```

### Циклы
```kotlin
// for цикл
for (i in 1..5) {
    println(i)  // 1, 2, 3, 4, 5
}

for (i in 1 until 5) {
    println(i)  // 1, 2, 3, 4
}

for (i in 5 downTo 1 step 2) {
    println(i)  // 5, 3, 1
}

// while цикл
var i = 0
while (i < 5) {
    println(i)
    i++
}

// do-while цикл
do {
    println(i)
    i--
} while (i > 0)
```

## Расширения (Extensions)
Kotlin позволяет добавлять новые функции к существующим классам:
```kotlin
fun String.removeSpaces(): String {
    return this.replace(" ", "")
}

val text = "Hello World"
println(text.removeSpaces())  // "HelloWorld"

// Extension properties
val String.lastChar: Char
    get() = this[length - 1]

println("Kotlin".lastChar)  // 'n'
```

## Корутины (Coroutines)
Корутины позволяют писать асинхронный код в синхронном стиле:
```kotlin
import kotlinx.coroutines.*

suspend fun fetchData(): String {
    delay(1000)  // Симуляция сетевого запроса
    return "Data loaded"
}

fun main() = runBlocking {
    val data = async { fetchData() }
    println("Loading...")
    println(data.await())  // "Data loaded"
}
```

## Исключения
```kotlin
try {
    val result = 10 / 0
} catch (e: ArithmeticException) {
    println("Division by zero!")
} finally {
    println("This always executes")
}

// try-catch как выражение
val result = try {
    10 / 2
} catch (e: Exception) {
    0
}
```

## Делегаты (Delegates)

### Lazy делегат
```kotlin
val lazyValue: String by lazy {
    println("Computed!")
    "Hello"
}

println(lazyValue)  // Computed! Hello
println(lazyValue)  // Hello (не вычисляется повторно)
```

### Observable делегат
```kotlin
var name: String by Delegates.observable("Initial") { prop, old, new ->
    println("$old -> $new")
}

name = "First"   // Initial -> First
name = "Second"  // First -> Second
```

### Vetoable делегат
```kotlin
var value: Int by Delegates.vetoable(0) { prop, old, new ->
    new > old  // Разрешает изменение только если новое значение больше
}

value = 5   // OK
value = 3   // Игнорируется, остается 5
```

## Рефлексия

### Базовое использование
```kotlin
import kotlin.reflect.full.*

class MyClass(val name: String, var age: Int) {
    fun greet() = "Hello, $name!"
}

val obj = MyClass("Alice", 30)
val kClass = obj::class

// Получение свойств
val properties = kClass.memberProperties
properties.forEach { prop ->
    println("${prop.name} = ${prop.get(obj)}")
}

// Вызов функции
val greet = kClass.functions.find { it.name == "greet" }
println(greet?.call(obj))
```

## Аннотации

### Создание аннотаций
```kotlin
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class MyAnnotation(val value: String)

@MyAnnotation("test")
class MyClass
```

### Использование аннотаций
```kotlin
@Deprecated("Use newFunction instead", ReplaceWith("newFunction()"))
fun oldFunction() { }

@JvmStatic
fun staticFunction() { }

@JvmOverloads
fun functionWithDefaults(x: Int = 0, y: Int = 0) { }
```

## Инфиксные функции

Инфиксные функции позволяют вызывать функции без точки и скобок:

```kotlin
infix fun Int.times(str: String) = str.repeat(this)
println(2 times "Bye ")  // Bye Bye

infix fun String.onto(other: String) = Pair(this, other)
val myPair = "McLaren" onto "Lucas"
```

## Операторы перегрузки

```kotlin
data class Point(val x: Int, val y: Int) {
    operator fun plus(other: Point) = Point(x + other.x, y + other.y)
    operator fun minus(other: Point) = Point(x - other.x, y - other.y)
    operator fun times(factor: Int) = Point(x * factor, y * factor)
}

val p1 = Point(10, 20)
val p2 = Point(5, 5)
println(p1 + p2)      // Point(x=15, y=25)
println(p1 - p2)      // Point(x=5, y=15)
println(p1 * 2)       // Point(x=20, y=40)
```

## Inline функции

Inline функции уменьшают overhead вызова функции:

```kotlin
inline fun <T> measureTime(block: () -> T): T {
    val start = System.currentTimeMillis()
    val result = block()
    val end = System.currentTimeMillis()
    println("Time: ${end - start}ms")
    return result
}

val result = measureTime {
    // Ваш код
}
```

## Reified типы

Reified позволяет получить доступ к типу во время выполнения:

```kotlin
inline fun <reified T> isInstanceOf(value: Any): Boolean {
    return value is T
}

println(isInstanceOf<String>("hello"))  // true
println(isInstanceOf<Int>("hello"))     // false
```

## Заключение
Kotlin - это мощный и выразительный язык, который делает разработку более приятной и безопасной. Его null-safety, data классы, расширения и корутины делают код более читаемым и менее подверженным ошибкам. Делегаты, рефлексия, аннотации и другие продвинутые возможности делают Kotlin гибким инструментом для решения самых разных задач.
