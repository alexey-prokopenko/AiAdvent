# Android Architecture Components

## Введение
Android Architecture Components - это набор библиотек, которые помогают создавать надежные, тестируемые и поддерживаемые Android приложения. Они были разработаны Google для решения общих проблем архитектуры Android приложений.

## ViewModel

### Что такое ViewModel?
ViewModel - это класс, предназначенный для хранения и управления данными, связанными с UI, таким образом, чтобы данные переживали изменения конфигурации, такие как поворот экрана. ViewModel автоматически сохраняется и восстанавливается при изменении конфигурации.

### Базовое использование
```kotlin
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MyViewModel : ViewModel() {
    private val _data = MutableStateFlow("")
    val data: StateFlow<String> = _data.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    fun updateData(newData: String) {
        _data.value = newData
    }
    
    fun loadData() {
        _isLoading.value = true
        // Симуляция загрузки данных
        viewModelScope.launch {
            delay(2000)
            _data.value = "Loaded data"
            _isLoading.value = false
        }
    }
}
```

### ViewModel с параметрами
```kotlin
class UserViewModel(private val userId: String) : ViewModel() {
    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()
    
    init {
        loadUser()
    }
    
    private fun loadUser() {
        viewModelScope.launch {
            _user.value = repository.getUser(userId)
        }
    }
}

// Factory для создания ViewModel с параметрами
class UserViewModelFactory(private val userId: String) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(UserViewModel::class.java)) {
            return UserViewModel(userId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
```

### ViewModel в Compose
```kotlin
@Composable
fun UserScreen(viewModel: UserViewModel = viewModel()) {
    val user by viewModel.user.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    
    if (isLoading) {
        CircularProgressIndicator()
    } else {
        user?.let {
            Text("User: ${it.name}")
        }
    }
}
```

## LiveData

### Что такое LiveData?
LiveData - это observable data holder class, который является lifecycle-aware. Это означает, что LiveData уважает жизненный цикл других компонентов приложения, таких как Activity, Fragment или Service.

### Использование LiveData
```kotlin
class MyViewModel : ViewModel() {
    private val _data = MutableLiveData<String>()
    val data: LiveData<String> = _data
    
    fun updateData(newData: String) {
        _data.value = newData  // В главном потоке
        // или
        _data.postValue(newData)  // В фоновом потоке
    }
}

// В Activity или Fragment
viewModel.data.observe(this) { data ->
    textView.text = data
}
```

### Преобразование LiveData
```kotlin
val userLiveData: LiveData<User> = ...
val userNameLiveData: LiveData<String> = Transformations.map(userLiveData) { user ->
    user.name
}

val userListLiveData: LiveData<List<User>> = ...
val userCountLiveData: LiveData<Int> = Transformations.map(userListLiveData) { users ->
    users.size
}
```

### LiveData vs Flow
- **LiveData**: lifecycle-aware, простой в использовании, но ограниченный функционал
- **Flow**: более гибкий, поддерживает сложные операции, но требует управления lifecycle

```kotlin
// LiveData
val data: LiveData<String> = ...

// Flow (более современный подход)
val data: Flow<String> = flow {
    emit("Data 1")
    delay(1000)
    emit("Data 2")
}
```

## Room Database

### Что такое Room?
Room - это библиотека персистентности, которая предоставляет абстракцию над SQLite. Room упрощает работу с базой данных и обеспечивает проверку SQL запросов во время компиляции.

### Entity (Сущность)
Entity представляет таблицу в базе данных:
```kotlin
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val age: Int,
    val email: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "posts")
data class Post(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val content: String,
    val authorId: Long,
    @ForeignKey(
        entity = User::class,
        parentColumns = ["id"],
        childColumns = ["authorId"],
        onDelete = ForeignKey.CASCADE
    )
    val createdAt: Long = System.currentTimeMillis()
)
```

### DAO (Data Access Object)
DAO определяет методы доступа к данным:
```kotlin
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<User>>
    
    @Query("SELECT * FROM users WHERE id = :userId")
    suspend fun getUserById(userId: Long): User?
    
    @Query("SELECT * FROM users WHERE name LIKE :name")
    suspend fun findUsersByName(name: String): List<User>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User): Long
    
    @Insert
    suspend fun insertUsers(users: List<User>)
    
    @Update
    suspend fun updateUser(user: User)
    
    @Delete
    suspend fun deleteUser(user: User)
    
    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: Long)
    
    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int
}
```

### Database
Database класс связывает все компоненты вместе:
```kotlin
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context

@Database(
    entities = [User::class, Post::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun postDao(): PostDao
    
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "app_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
```

### Миграции базы данных
```kotlin
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE users ADD COLUMN phone_number TEXT")
    }
}

Room.databaseBuilder(context, AppDatabase::class.java, "app_database")
    .addMigrations(MIGRATION_1_2)
    .build()
```

## Repository Pattern

### Что такое Repository?
Repository - это паттерн, который абстрагирует источники данных и предоставляет единый API для доступа к данным. Это позволяет легко переключаться между различными источниками данных.

```kotlin
class UserRepository(
    private val userDao: UserDao,
    private val apiService: ApiService
) {
    fun getUser(userId: Long): Flow<User> {
        return flow {
            // Сначала получаем из локальной БД
            val localUser = userDao.getUserById(userId)
            emit(localUser)
            
            // Затем обновляем из сети
            try {
                val remoteUser = apiService.getUser(userId)
                userDao.insertUser(remoteUser)
                emit(remoteUser)
            } catch (e: Exception) {
                // Обработка ошибок
            }
        }
    }
    
    suspend fun refreshUser(userId: Long) {
        try {
            val user = apiService.getUser(userId)
            userDao.insertUser(user)
        } catch (e: Exception) {
            // Обработка ошибок
        }
    }
}
```

## WorkManager

### Что такое WorkManager?
WorkManager - это библиотека для управления фоновыми задачами, которые должны выполняться надежно, даже если приложение закрыто или устройство перезагружается.

### Создание Worker
```kotlin
import androidx.work.Worker
import androidx.work.WorkerParameters

class MyWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {
    
    override fun doWork(): Result {
        return try {
            // Выполнение фоновой задачи
            performTask()
            Result.success()
        } catch (e: Exception) {
            Result.retry()  // или Result.failure()
        }
    }
    
    private fun performTask() {
        // Ваша логика здесь
    }
}
```

### Запуск WorkManager
```kotlin
val workRequest = OneTimeWorkRequestBuilder<MyWorker>()
    .setConstraints(
        Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresCharging(false)
            .build()
    )
    .build()

WorkManager.getInstance(context).enqueue(workRequest)
```

## DataBinding и ViewBinding

### ViewBinding
ViewBinding позволяет легко обращаться к views без findViewById:
```kotlin
// В Activity
private lateinit var binding: ActivityMainBinding

override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    binding = ActivityMainBinding.inflate(layoutInflater)
    setContentView(binding.root)
    
    binding.textView.text = "Hello"
    binding.button.setOnClickListener { ... }
}
```

### DataBinding
DataBinding позволяет связывать UI компоненты с данными:
```xml
<layout>
    <data>
        <variable
            name="user"
            type="com.example.User" />
    </data>
    <TextView
        android:text="@{user.name}" />
</layout>
```

## Navigation Component

### Настройка Navigation
```kotlin
// В build.gradle
dependencies {
    implementation "androidx.navigation:navigation-fragment-ktx:$nav_version"
    implementation "androidx.navigation:navigation-ui-ktx:$nav_version"
}

// navigation_graph.xml
<navigation xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/nav_graph"
    app:startDestination="@id/homeFragment">
    
    <fragment
        android:id="@+id/homeFragment"
        android:name="com.example.HomeFragment"
        android:label="Home">
        <action
            android:id="@+id/action_home_to_detail"
            app:destination="@id/detailFragment" />
    </fragment>
    
    <fragment
        android:id="@+id/detailFragment"
        android:name="com.example.DetailFragment"
        android:label="Detail" />
</navigation>
```

### Использование Navigation
```kotlin
// В Fragment
findNavController().navigate(R.id.action_home_to_detail)

// С аргументами
val action = HomeFragmentDirections.actionHomeToDetail(userId = "123")
findNavController().navigate(action)

// С безопасными аргументами
val bundle = bundleOf("userId" to "123")
findNavController().navigate(R.id.detailFragment, bundle)
```

## Paging Library

### Настройка Paging
```kotlin
@Dao
interface UserDao {
    @Query("SELECT * FROM users")
    fun getUsers(): PagingSource<Int, User>
}

class UserRepository(private val dao: UserDao) {
    fun getUsers(): Flow<PagingData<User>> {
        return Pager(
            config = PagingConfig(pageSize = 20),
            pagingSourceFactory = { dao.getUsers() }
        ).flow
    }
}
```

### Использование в UI
```kotlin
@Composable
fun UserList(viewModel: UserViewModel) {
    val users = viewModel.users.collectAsLazyPagingItems()
    
    LazyColumn {
        items(users.itemCount) { index ->
            users[index]?.let { user ->
                UserItem(user = user)
            }
        }
    }
}
```

## DataStore

### Preferences DataStore
```kotlin
val dataStore: DataStore<Preferences> = context.createDataStore(name = "settings")

suspend fun saveTheme(theme: String) {
    dataStore.edit { preferences ->
        preferences[stringPreferencesKey("theme")] = theme
    }
}

val themeFlow: Flow<String> = dataStore.data
    .map { preferences ->
        preferences[stringPreferencesKey("theme")] ?: "light"
    }
```

### Proto DataStore
```kotlin
object UserPreferencesSerializer : Serializer<UserPreferences> {
    override val defaultValue: UserPreferences = UserPreferences.getDefaultInstance()
    
    override suspend fun readFrom(input: InputStream): UserPreferences {
        return UserPreferences.parseFrom(input)
    }
    
    override suspend fun writeTo(t: UserPreferences, output: OutputStream) {
        t.writeTo(output)
    }
}

val userPreferencesStore: DataStore<UserPreferences> = context.createDataStore(
    fileName = "user_prefs.pb",
    serializer = UserPreferencesSerializer
)
```

## Hilt (Dependency Injection)

### Настройка Hilt
```kotlin
// Application класс
@HiltAndroidApp
class MyApplication : Application()

// В Activity/Fragment
@AndroidEntryPoint
class MainActivity : AppCompatActivity() { }

// Модули
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "app_db").build()
    }
}
```

### Использование
```kotlin
@AndroidEntryPoint
class MyViewModel @Inject constructor(
    private val repository: UserRepository
) : ViewModel() { }
```

## Заключение
Android Architecture Components предоставляют мощные инструменты для создания хорошо структурированных, тестируемых и поддерживаемых Android приложений. Использование ViewModel, LiveData/Flow, Room, Navigation, Paging, DataStore и Hilt помогает создавать приложения, которые легко тестировать и поддерживать. Каждый компонент решает специфические задачи и вместе они образуют комплексную архитектуру современного Android приложения.
