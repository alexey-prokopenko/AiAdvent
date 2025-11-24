# Android Architecture Components

## ViewModel
ViewModel хранит данные UI и переживает изменения конфигурации.
```kotlin
class MyViewModel : ViewModel() {
    private val _data = MutableStateFlow("")
    val data: StateFlow<String> = _data.asStateFlow()
    
    fun updateData(newData: String) {
        _data.value = newData
    }
}
```

## Room Database
Room - это ORM для SQLite на Android.

### Entity
```kotlin
@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val age: Int
)
```

### DAO
```kotlin
@Dao
interface UserDao {
    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<User>>
    
    @Insert
    suspend fun insertUser(user: User)
    
    @Delete
    suspend fun deleteUser(user: User)
}
```

### Database
```kotlin
@Database(entities = [User::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
}
```

## LiveData vs Flow
- LiveData - lifecycle-aware, для UI
- Flow - более гибкий, для асинхронных операций

