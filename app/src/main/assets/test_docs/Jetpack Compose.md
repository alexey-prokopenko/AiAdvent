# Jetpack Compose

## Введение в Jetpack Compose
Jetpack Compose - это современный декларативный UI toolkit для Android, который упрощает и ускоряет разработку пользовательского интерфейса. Compose позволяет описывать UI в виде функций, которые автоматически обновляются при изменении данных.

## Основные концепции

### Composable функции
Composable функции - это функции, помеченные аннотацией `@Composable`, которые описывают часть UI:
```kotlin
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Greeting(name: String) {
    Text(
        text = "Hello, $name!",
        style = MaterialTheme.typography.headlineMedium
    )
}

@Composable
fun UserCard(user: User) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = user.name,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = user.email,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
```

### State и Recomposition
Recomposition - это процесс перерисовки UI при изменении состояния:
```kotlin
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*

@Composable
fun Counter() {
    var count by remember { mutableStateOf(0) }
    
    Column(
        modifier = Modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Count: $count",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = { count++ }) {
                Text("Increment")
            }
            Button(onClick = { count-- }) {
                Text("Decrement")
            }
            Button(onClick = { count = 0 }) {
                Text("Reset")
            }
        }
    }
}
```

### Remember и RememberSaveable
```kotlin
// remember - сохраняет значение только во время recomposition
var value by remember { mutableStateOf(0) }

// rememberSaveable - сохраняет значение при изменении конфигурации
var savedValue by rememberSaveable { mutableStateOf("") }

// rememberSaveable с ключом
var keyedValue by rememberSaveable(key = "my_key") {
    mutableStateOf(0)
}
```

### State Hoisting
State Hoisting - это практика поднятия состояния вверх по иерархии компонентов:
```kotlin
@Composable
fun ParentComponent() {
    var text by remember { mutableStateOf("") }
    
    Column {
        ChildComponent(
            value = text,
            onValueChange = { text = it }
        )
        Text("You typed: $text")
    }
}

@Composable
fun ChildComponent(
    value: String,
    onValueChange: (String) -> Unit
) {
    TextField(
        value = value,
        onValueChange = onValueChange
    )
}
```

## Модификаторы

### Основные модификаторы
Модификаторы позволяют изменять внешний вид и поведение компонентов:
```kotlin
Text(
    text = "Styled Text",
    modifier = Modifier
        .fillMaxWidth()           // Занимает всю ширину
        .fillMaxHeight()          // Занимает всю высоту
        .width(200.dp)            // Фиксированная ширина
        .height(100.dp)           // Фиксированная высота
        .padding(16.dp)           // Внутренние отступы
        .margin(8.dp)             // Внешние отступы
        .background(Color.Blue)   // Фон
        .clip(RoundedCornerShape(8.dp))  // Скругление углов
        .clickable { }            // Обработка клика
        .weight(1f)               // Вес в Row/Column
)
```

### Цепочки модификаторов
Порядок модификаторов важен:
```kotlin
// padding применяется перед background
Box(
    modifier = Modifier
        .padding(16.dp)        // Внешний отступ
        .background(Color.Red) // Фон применяется к содержимому с padding
)

// background применяется перед padding
Box(
    modifier = Modifier
        .background(Color.Red) // Фон применяется к исходному размеру
        .padding(16.dp)        // Внутренний отступ
)
```

## Layout компоненты

### Column и Row
```kotlin
// Column - вертикальное расположение
Column(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.SpaceEvenly,
    horizontalAlignment = Alignment.CenterHorizontally
) {
    Text("Item 1")
    Text("Item 2")
    Text("Item 3")
}

// Row - горизонтальное расположение
Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
) {
    Text("Left")
    Text("Center")
    Text("Right")
}
```

### Box
Box позволяет накладывать элементы друг на друга:
```kotlin
Box(
    modifier = Modifier
        .size(200.dp)
        .background(Color.Gray)
) {
    Text(
        text = "Background",
        modifier = Modifier.align(Alignment.Center)
    )
    Button(
        onClick = { },
        modifier = Modifier.align(Alignment.BottomEnd)
    ) {
        Text("Button")
    }
}
```

### ConstraintLayout
ConstraintLayout позволяет создавать сложные layouts:
```kotlin
ConstraintLayout(
    modifier = Modifier.fillMaxSize()
) {
    val (button, text) = createRefs()
    
    Button(
        onClick = { },
        modifier = Modifier.constrainAs(button) {
            top.linkTo(parent.top)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
        }
    ) {
        Text("Button")
    }
    
    Text(
        text = "Text",
        modifier = Modifier.constrainAs(text) {
            top.linkTo(button.bottom, margin = 16.dp)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
        }
    )
}
```

## Material 3

### Material Theme
```kotlin
MaterialTheme(
    colorScheme = lightColorScheme(
        primary = Color(0xFF6200EE),
        secondary = Color(0xFF03DAC6),
        // ... другие цвета
    ),
    typography = Typography(
        bodyLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp
        )
    )
) {
    // Ваш контент
}
```

### Material компоненты
```kotlin
// Button
Button(
    onClick = { },
    enabled = true,
    colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary
    )
) {
    Text("Click me")
}

// Card
Card(
    modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Card Title")
        Text("Card Content")
    }
}

// TextField
var text by remember { mutableStateOf("") }
TextField(
    value = text,
    onValueChange = { text = it },
    label = { Text("Label") },
    placeholder = { Text("Placeholder") },
    leadingIcon = { Icon(Icons.Default.Email, null) }
)
```

## LazyColumn и LazyRow

### LazyColumn для списков
LazyColumn автоматически оптимизирует рендеринг и переиспользует элементы:
```kotlin
@Composable
fun UserList(users: List<User>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(
            items = users,
            key = { it.id }  // Ключ для оптимизации
        ) { user ->
            UserCard(user = user)
        }
    }
}

// LazyColumn с индексами
LazyColumn {
    itemsIndexed(items = users) { index, user ->
        Text("$index: ${user.name}")
    }
}
```

### LazyRow для горизонтальных списков
```kotlin
LazyRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(horizontal = 16.dp)
) {
    items(items = items) { item ->
        ItemCard(item = item)
    }
}
```

### Sticky Headers
```kotlin
val sections = listOf("A", "B", "C")
LazyColumn {
    sections.forEach { section ->
        stickyHeader {
            Text(
                text = section,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Gray)
                    .padding(16.dp)
            )
        }
        items(getItemsForSection(section)) { item ->
            ItemRow(item = item)
        }
    }
}
```

## Навигация

### Navigation Component
```kotlin
val navController = rememberNavController()

NavHost(
    navController = navController,
    startDestination = "home"
) {
    composable("home") {
        HomeScreen(
            onNavigateToProfile = {
                navController.navigate("profile")
            }
        )
    }
    composable("profile") {
        ProfileScreen(
            onNavigateBack = {
                navController.popBackStack()
            }
        )
    }
}
```

## Анимации

### Анимация значений
```kotlin
var isVisible by remember { mutableStateOf(false) }
val alpha by animateFloatAsState(
    targetValue = if (isVisible) 1f else 0f,
    animationSpec = tween(durationMillis = 300)
)

Box(
    modifier = Modifier.alpha(alpha)
) {
    Text("Animated Text")
}
```

### Transition анимации
```kotlin
var expanded by remember { mutableStateOf(false) }
val transition = updateTransition(expanded, label = "expansion")

val height by transition.animateDp(
    transitionSpec = { spring() },
    label = "height"
) { if (it) 200.dp else 100.dp }

Box(
    modifier = Modifier
        .height(height)
        .background(Color.Blue)
)
```

## Производительность

### Оптимизация recomposition
```kotlin
// Используйте ключи для стабильной идентификации
LazyColumn {
    items(
        items = users,
        key = { it.id }  // Стабильный ключ
    ) { user ->
        UserCard(user)
    }
}

// Разделяйте на мелкие composable функции
@Composable
fun ComplexScreen() {
    Header()      // Перерисовывается отдельно
    Content()     // Перерисовывается отдельно
    Footer()      // Перерисовывается отдельно
}
```

### Side Effects
```kotlin
// LaunchedEffect - для одноразовых операций
LaunchedEffect(key1 = userId) {
    viewModel.loadUser(userId)
}

// DisposableEffect - для очистки ресурсов
DisposableEffect(key1 = resource) {
    val subscription = resource.subscribe()
    onDispose {
        subscription.unsubscribe()
    }
}

// SideEffect - для синхронизации с внешним миром
SideEffect {
    SystemBarColor.setStatusBarColor(Color.Transparent)
}
```

## Canvas и Custom Drawing

### Рисование на Canvas
```kotlin
@Composable
fun CustomCanvas() {
    Canvas(modifier = Modifier.size(200.dp)) {
        drawCircle(
            color = Color.Red,
            radius = 50.dp.toPx(),
            center = center
        )
        drawLine(
            color = Color.Blue,
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height),
            strokeWidth = 5f
        )
    }
}
```

## Gesture Detection

### Обработка жестов
```kotlin
@Composable
fun GestureBox() {
    var offset by remember { mutableStateOf(Offset.Zero) }
    
    Box(
        modifier = Modifier
            .offset { IntOffset(offset.x.toInt(), offset.y.toInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offset += dragAmount
                }
            }
            .size(100.dp)
            .background(Color.Blue)
    )
}
```

## Animation

### Анимация значений
```kotlin
@Composable
fun AnimatedBox() {
    var enabled by remember { mutableStateOf(true) }
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.5f,
        animationSpec = tween(durationMillis = 300)
    )
    
    Box(
        modifier = Modifier
            .alpha(alpha)
            .size(100.dp)
            .background(Color.Blue)
            .clickable { enabled = !enabled }
    )
}
```

### Transition анимации
```kotlin
@Composable
fun AnimatedContent() {
    var count by remember { mutableStateOf(0) }
    
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            fadeIn() with fadeOut()
        }
    ) { targetCount ->
        Text("Count: $targetCount")
    }
    
    Button(onClick = { count++ }) {
        Text("Increment")
    }
}
```

## Testing Compose

### Тестирование Composable
```kotlin
@Test
fun testGreeting() {
    composeTestRule.setContent {
        Greeting("Android")
    }
    
    composeTestRule.onNodeWithText("Hello, Android!")
        .assertIsDisplayed()
}

@Test
fun testButtonClick() {
    composeTestRule.setContent {
        Counter()
    }
    
    composeTestRule.onNodeWithText("Increment")
        .performClick()
    
    composeTestRule.onNodeWithText("Count: 1")
        .assertExists()
}
```

## Performance Optimization

### Remember и ключи
```kotlin
@Composable
fun OptimizedList(items: List<Item>) {
    LazyColumn {
        items(
            items = items,
            key = { it.id }  // Стабильный ключ для оптимизации
        ) { item ->
            ItemRow(item = item)
        }
    }
}
```

### DerivedStateOf
```kotlin
@Composable
fun FilteredList(items: List<String>, filter: String) {
    val filteredItems by remember {
        derivedStateOf {
            items.filter { it.contains(filter, ignoreCase = true) }
        }
    }
    
    LazyColumn {
        items(filteredItems) { item ->
            Text(item)
        }
    }
}
```

## Accessibility

### Поддержка доступности
```kotlin
@Composable
fun AccessibleButton() {
    Button(
        onClick = { },
        modifier = Modifier
            .semantics {
                contentDescription = "Save button"
                role = Role.Button
            }
    ) {
        Text("Save")
    }
}
```

## Заключение
Jetpack Compose революционизирует разработку UI для Android, делая код более декларативным, читаемым и поддерживаемым. Использование Compose позволяет создавать современные, отзывчивые и красивые пользовательские интерфейсы с меньшим количеством кода. Canvas, жесты, анимации, тестирование и оптимизация производительности - все это делает Compose полноценным инструментом для создания профессиональных Android приложений.
