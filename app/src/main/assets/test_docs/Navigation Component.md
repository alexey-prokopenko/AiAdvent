# Навигация с Navigation Component (Single Activity)

## Navigation Component - современная навигация

Применимо для: Android API 14+

Библиотека: androidx.navigation:navigation-fragment-ktx:2.7.0

## Добавление зависимостей

```gradle
dependencies {
    def nav_version = "2.7.0"
    implementation "androidx.navigation:navigation-fragment-ktx:$nav_version"
    implementation "androidx.navigation:navigation-ui-ktx:$nav_version"
}
```

## Структура navigation graph (res/navigation/nav_graph.xml)

```xml
<navigation xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/nav_graph"
    app:startDestination="@id/homeFragment">
    
    <fragment
        android:id="@+id/homeFragment"
        android:name="com.example.HomeFragment"
        android:label="Home">
        <action
            android:id="@+id/action_home_to_details"
            app:destination="@id/detailsFragment"
            app:enterAnim="@anim/slide_in_right"
            app:exitAnim="@anim/slide_out_left" />
    </fragment>
    
    <fragment
        android:id="@+id/detailsFragment"
        android:name="com.example.DetailsFragment"
        android:label="Details">
        <argument
            android:name="itemId"
            app:argType="integer"
            android:defaultValue="0" />
    </fragment>
</navigation>
```

## Настройка Activity

```kotlin
class MainActivity : AppCompatActivity() {
    private lateinit var navController: NavController
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController
        
        // Интеграция с ActionBar
        setupActionBarWithNavController(navController)
    }
    
    override fun onSupportNavigateUp(): Boolean {
        return navController.navigateUp() || super.onSupportNavigateUp()
    }
}
```

## Навигация между фрагментами

```kotlin
// В HomeFragment
fun navigateToDetails(itemId: Int) {
    val action = HomeFragmentDirections.actionHomeToDetails(itemId)
    findNavController().navigate(action)
}

// Или через ID
fun navigateToDetailsById(itemId: Int) {
    val bundle = bundleOf("itemId" to itemId)
    findNavController().navigate(R.id.action_home_to_details, bundle)
}
```

## Получение аргументов

```kotlin
class DetailsFragment : Fragment() {
    private val args: DetailsFragmentArgs by navArgs()
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val itemId = args.itemId
        loadDetails(itemId)
    }
}
```

## Навигация назад

```kotlin
// Простой возврат
findNavController().navigateUp()

// Возврат с результатом
findNavController().previousBackStackEntry
    ?.savedStateHandle
    ?.set("result_key", resultData)
findNavController().navigateUp()
```

## Ключевые преимущества

✅ Single Activity архитектура - один Activity, много фрагментов
✅ Type-safe аргументы через Safe Args плагин
✅ Визуальный редактор навигации в Android Studio
✅ Deep links из коробки
✅ Интеграция с BottomNavigationView, NavigationDrawer

