# Jetpack Compose

## Что такое Compose?
Jetpack Compose - это современный декларативный UI фреймворк для Android.

## Основные концепции

### Composable функции
```kotlin
@Composable
fun Greeting(name: String) {
    Text(text = "Hello, $name!")
}
```

### State и Recomposition
```kotlin
@Composable
fun Counter() {
    var count by remember { mutableStateOf(0) }
    
    Column {
        Text("Count: $count")
        Button(onClick = { count++ }) {
            Text("Increment")
        }
    }
}
```

### Модификаторы
```kotlin
Text(
    text = "Styled Text",
    modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
        .background(Color.Blue)
)
```

## Material 3
Compose поддерживает Material Design 3:
- Material Theme
- Dynamic Colors
- Adaptive layouts

## LazyColumn для списков
```kotlin
@Composable
fun UserList(users: List<User>) {
    LazyColumn {
        items(users) { user ->
            Text(user.name)
        }
    }
}
```

Compose автоматически оптимизирует рендеринг и переиспользует view.

