# Навигация с множеством Activity (классический подход)

## Навигация через Intent - классический подход

Применимо для: Все версии Android

Подход: Multi-Activity архитектура

## Создание Intent и навигация

```kotlin
// В HomeActivity
fun navigateToDetails(itemId: Int) {
    val intent = Intent(this, DetailsActivity::class.java)
    intent.putExtra("ITEM_ID", itemId)
    intent.putExtra("ITEM_NAME", "Product")
    intent.putExtra("IS_PREMIUM", true)
    startActivity(intent)
}

// С анимацией
fun navigateWithAnimation(itemId: Int) {
    val intent = Intent(this, DetailsActivity::class.java)
    intent.putExtra("ITEM_ID", itemId)
    startActivity(intent)
    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
}
```

## Получение данных в целевой Activity

```kotlin
class DetailsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_details)
        
        val itemId = intent.getIntExtra("ITEM_ID", 0)
        val itemName = intent.getStringExtra("ITEM_NAME") ?: ""
        val isPremium = intent.getBooleanExtra("IS_PREMIUM", false)
        
        loadDetails(itemId, itemName, isPremium)
    }
}
```

## Возврат с результатом (старый способ, deprecated)

```kotlin
// В вызывающей Activity
fun openDetailsForResult() {
    val intent = Intent(this, DetailsActivity::class.java)
    startActivityForResult(intent, REQUEST_CODE_DETAILS)
}

override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    super.onActivityResult(requestCode, resultCode, data)
    if (requestCode == REQUEST_CODE_DETAILS && resultCode == RESULT_OK) {
        val result = data?.getStringExtra("RESULT_DATA")
        handleResult(result)
    }
}

// В DetailsActivity
fun returnResult() {
    val resultIntent = Intent()
    resultIntent.putExtra("RESULT_DATA", "Some data")
    setResult(RESULT_OK, resultIntent)
    finish()
}
```

## Возврат с результатом (новый способ через Activity Result API)

```kotlin
// В вызывающей Activity
private val detailsLauncher = registerForActivityResult(
    ActivityResultContracts.StartActivityForResult()
) { result ->
    if (result.resultCode == RESULT_OK) {
        val data = result.data?.getStringExtra("RESULT_DATA")
        handleResult(data)
    }
}

fun openDetails() {
    val intent = Intent(this, DetailsActivity::class.java)
    detailsLauncher.launch(intent)
}
```

## Навигация назад

```kotlin
// Простой возврат
finish()

// Возврат с очисткой стека
fun backToHome() {
    val intent = Intent(this, HomeActivity::class.java)
    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    startActivity(intent)
    finish()
}
```

## Ключевые особенности

⚠️ Отдельный Activity для каждого экрана - больше памяти
⚠️ Ручное управление состоянием через savedInstanceState
⚠️ Сложнее передача данных - только примитивы и Parcelable
⚠️ Нет type-safety при передаче данных
✅ Простота для новичков
✅ Изоляция - каждый экран независим

