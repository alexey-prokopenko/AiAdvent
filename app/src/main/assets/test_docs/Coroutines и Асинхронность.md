# Coroutines и Асинхронность в Kotlin

## Введение в Coroutines
Kotlin Coroutines - это легковесные потоки, которые позволяют писать асинхронный код в синхронном стиле. Coroutines упрощают работу с асинхронными операциями и делают код более читаемым и поддерживаемым.

## Основные концепции

### Suspend функции
Suspend функции - это функции, которые могут быть приостановлены и возобновлены позже без блокировки потока:

```kotlin
suspend fun fetchData(): String {
    delay(1000)  // Не блокирует поток
    return "Data loaded"
}

suspend fun processData(data: String): String {
    delay(500)
    return "Processed: $data"
}
```

### Coroutine Scope
Coroutine Scope определяет область действия корутин:

```kotlin
// GlobalScope - живет пока приложение работает
GlobalScope.launch {
    println("Running in GlobalScope")
}

// CoroutineScope - создается вручную
val scope = CoroutineScope(Dispatchers.Default)
scope.launch {
    println("Running in custom scope")
}
scope.cancel()  // Отменяет все корутины в scope
```

### Dispatchers
Dispatchers определяют, на каком потоке выполняется корутина:

```kotlin
// Dispatchers.Main - главный поток (UI)
launch(Dispatchers.Main) {
    updateUI()
}

// Dispatchers.IO - для I/O операций
launch(Dispatchers.IO) {
    val data = readFile()
}

// Dispatchers.Default - для CPU-интенсивных задач
launch(Dispatchers.Default) {
    val result = heavyComputation()
}

// Dispatchers.Unconfined - не привязан к потоку
launch(Dispatchers.Unconfined) {
    println("Unconfined coroutine")
}
```

## Запуск корутин

### launch
`launch` запускает корутину, которая не возвращает результат:

```kotlin
fun main() = runBlocking {
    launch {
        delay(1000)
        println("World")
    }
    println("Hello")
}
// Вывод: Hello, затем через 1 секунду: World
```

### async
`async` запускает корутину, которая возвращает результат:

```kotlin
fun main() = runBlocking {
    val deferred1 = async { fetchData1() }
    val deferred2 = async { fetchData2() }
    
    val result1 = deferred1.await()
    val result2 = deferred2.await()
    
    println("Results: $result1, $result2")
}
```

### runBlocking
`runBlocking` блокирует текущий поток до завершения корутины:

```kotlin
fun main() {
    runBlocking {
        delay(1000)
        println("Blocked for 1 second")
    }
    println("After runBlocking")
}
```

## Отмена корутин

### Базовая отмена
```kotlin
val job = launch {
    repeat(1000) { i ->
        println("Job: I'm sleeping $i ...")
        delay(500L)
    }
}
delay(1300L)
job.cancel()
job.join()
```

### Проверка отмены
```kotlin
val job = launch {
    repeat(1000) { i ->
        if (!isActive) return@launch
        println("Job: I'm sleeping $i ...")
        delay(500L)
    }
}
```

### Отмена с обработкой исключений
```kotlin
val job = launch {
    try {
        repeat(1000) { i ->
            println("Job: I'm sleeping $i ...")
            delay(500L)
        }
    } catch (e: CancellationException) {
        println("Job was cancelled")
        throw e
    }
}
```

## Flow

### Что такое Flow?
Flow - это асинхронный поток данных, похожий на RxJava Observable:

```kotlin
fun numbers(): Flow<Int> = flow {
    for (i in 1..5) {
        delay(100)
        emit(i)
    }
}

fun main() = runBlocking {
    numbers().collect { value ->
        println(value)
    }
}
```

### Операторы Flow
```kotlin
flowOf(1, 2, 3, 4, 5)
    .filter { it % 2 == 0 }
    .map { it * it }
    .collect { println(it) }  // 4, 16

flowOf(1, 2, 3)
    .transform { value ->
        emit(value)
        emit(value * 10)
    }
    .collect { println(it) }  // 1, 10, 2, 20, 3, 30
```

### StateFlow и SharedFlow
```kotlin
// StateFlow - хранит текущее значение
val stateFlow = MutableStateFlow(0)
stateFlow.value = 1
stateFlow.collect { value ->
    println("Current value: $value")
}

// SharedFlow - не хранит значение, только эмитит события
val sharedFlow = MutableSharedFlow<Int>()
sharedFlow.emit(1)
sharedFlow.collect { value ->
    println("Received: $value")
}
```

## Channel

### Базовое использование
Channel - это способ передачи данных между корутинами:

```kotlin
val channel = Channel<Int>()

launch {
    for (x in 1..5) channel.send(x)
    channel.close()
}

launch {
    for (value in channel) {
        println(value)
    }
}
```

### Типы Channel
```kotlin
// Rendezvous channel (по умолчанию)
val channel1 = Channel<Int>()

// Buffered channel
val channel2 = Channel<Int>(10)

// Conflated channel (хранит только последнее значение)
val channel3 = Channel<Int>(Channel.CONFLATED)

// Unlimited channel
val channel4 = Channel<Int>(Channel.UNLIMITED)
```

## Исключения в корутинах

### Обработка исключений
```kotlin
val handler = CoroutineExceptionHandler { _, exception ->
    println("Caught $exception")
}

val job = GlobalScope.launch(handler) {
    throw AssertionError()
}
```

### SupervisorJob
SupervisorJob позволяет дочерним корутинам завершаться независимо:

```kotlin
val supervisor = SupervisorJob()
with(CoroutineScope(coroutineContext + supervisor)) {
    val firstChild = launch {
        throw AssertionError("First child failed")
    }
    val secondChild = launch {
        delay(100)
        println("Second child completed")
    }
}
```

## Практические примеры

### Параллельная загрузка данных
```kotlin
suspend fun loadUserData(userId: String): UserData {
    return coroutineScope {
        val userDeferred = async { fetchUser(userId) }
        val postsDeferred = async { fetchPosts(userId) }
        val friendsDeferred = async { fetchFriends(userId) }
        
        UserData(
            user = userDeferred.await(),
            posts = postsDeferred.await(),
            friends = friendsDeferred.await()
        )
    }
}
```

### Таймауты
```kotlin
val result = withTimeoutOrNull(1300L) {
    repeat(1000) { i ->
        println("I'm sleeping $i ...")
        delay(500L)
    }
    "Done"
}
println("Result is $result")
```

### Retry механизм
```kotlin
suspend fun <T> retry(
    times: Int = 3,
    delay: Long = 1000L,
    block: suspend () -> T
): T {
    repeat(times - 1) {
        try {
            return block()
        } catch (e: Exception) {
            delay(delay)
        }
    }
    return block()
}
```

## Интеграция с Android

### ViewModelScope
```kotlin
class MyViewModel : ViewModel() {
    fun loadData() {
        viewModelScope.launch {
            val data = repository.getData()
            _uiState.value = UiState.Success(data)
        }
    }
}
```

### LifecycleScope
```kotlin
class MyActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    updateUI(state)
                }
            }
        }
    }
}
```

## Производительность

### Структурированный параллелизм
Всегда используйте структурированный параллелизм:

```kotlin
// Плохо
GlobalScope.launch {
    // Корутина может пережить родителя
}

// Хорошо
coroutineScope {
    launch {
        // Корутина отменяется вместе с scope
    }
}
```

### Избегайте блокирующих операций
```kotlin
// Плохо
suspend fun badExample() {
    Thread.sleep(1000)  // Блокирует поток
}

// Хорошо
suspend fun goodExample() {
    delay(1000)  // Не блокирует поток
}
```

## Заключение
Kotlin Coroutines предоставляют мощные инструменты для работы с асинхронным кодом. Они делают код более читаемым, эффективным и легким в поддержке. Использование корутин в Android приложениях значительно упрощает работу с асинхронными операциями и улучшает производительность приложения.

