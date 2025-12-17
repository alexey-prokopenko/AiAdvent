package com.example.aiadvent_1.ui.screens

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModelProvider
import com.example.aiadvent_1.chat.ChatHistoryDatabase
import com.example.aiadvent_1.profile.UserProfileRepository
import com.example.aiadvent_1.rag.indexing.DocumentDatabase
import com.example.aiadvent_1.rag.indexing.DocumentEntity
import com.example.aiadvent_1.viewmodels.UnifiedViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsTab(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val database = remember { DocumentDatabase.getDatabase(context) }
    val dao = remember { database.documentDao() }
    
    val documents by dao.getAllDocuments().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    
    var documentCount by remember { mutableStateOf(0) }
    var chunkCount by remember { mutableStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var isIndexing by remember { mutableStateOf(false) }
    
    LaunchedEffect(documents.size) {
        documentCount = dao.getDocumentCount()
        chunkCount = dao.getChunkCount()
    }
    
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("Документы", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "$documentCount документов • $chunkCount чанков",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, "Add Document")
            }
        }
    ) { paddingValues ->
        if (documents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Description,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Нет документов",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Добавьте документы для использования RAG",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(documents) { document ->
                    DocumentItem(
                        document = document,
                        onDelete = {
                            scope.launch {
                                dao.deleteDocumentWithChunks(document.id)
                                documentCount = dao.getDocumentCount()
                                chunkCount = dao.getChunkCount()
                            }
                        }
                    )
                }
            }
        }
    }
    
    if (showAddDialog) {
        AddDocumentDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { title, content ->
                scope.launch {
                    isIndexing = true
                    try {
                        val indexer = com.example.aiadvent_1.rag.indexing.DocumentIndexer(
                            context = context,
                            ollamaService = com.example.aiadvent_1.llm.OllamaService()
                        )
                        indexer.indexDocument(
                            title = title,
                            content = content,
                            source = "Добавлено вручную"
                        )
                        showAddDialog = false
                    } catch (e: Exception) {
                        android.util.Log.e("DocumentsTab", "Error indexing document", e)
                    } finally {
                        isIndexing = false
                    }
                }
            },
            isIndexing = isIndexing
        )
    }
}

@Composable
fun DocumentItem(
    document: DocumentEntity,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Description,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = document.source,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${document.content.length} символов",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun AddDocumentDialog(
    onDismiss: () -> Unit,
    onAdd: (title: String, content: String) -> Unit,
    isIndexing: Boolean
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var showExamples by remember { mutableStateOf(false) }
    
    Dialog(onDismissRequest = { if (!isIndexing) onDismiss() }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Добавить документ",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                
                if (!showExamples) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Название документа") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isIndexing,
                        singleLine = true
                    )
                    
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Содержимое") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 200.dp, max = 400.dp),
                        enabled = !isIndexing,
                        maxLines = 20
                    )
                    
                    TextButton(
                        onClick = { showExamples = true },
                        enabled = !isIndexing
                    ) {
                        Text("Показать примеры")
                    }
                } else {
                    ExampleDocuments(
                        onSelectExample = { exampleTitle, exampleContent ->
                            title = exampleTitle
                            content = exampleContent
                            showExamples = false
                        },
                        onBack = { showExamples = false }
                    )
                }
                
                if (isIndexing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text("Индексация документа...")
                    }
                } else if (!showExamples) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Отмена")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onAdd(title, content) },
                            enabled = title.isNotBlank() && content.isNotBlank()
                        ) {
                            Text("Добавить")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExampleDocuments(
    onSelectExample: (String, String) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 400.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Выберите пример:",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        
        ExampleCard(
            title = "Android разработка",
            preview = "Jetpack Compose - это современный инструментарий для создания нативного UI в Android...",
            onClick = {
                onSelectExample(
                    "Android разработка с Jetpack Compose",
                    """
                    Jetpack Compose - это современный инструментарий для создания нативного UI в Android.
                    
                    Основные преимущества:
                    - Декларативный подход к построению UI
                    - Меньше кода по сравнению с XML
                    - Мощная система состояний и реактивности
                    - Легкая интеграция с существующими приложениями
                    
                    Compose использует Kotlin и позволяет создавать UI с помощью composable функций.
                    State management осуществляется через remember, mutableStateOf и ViewModel.
                    
                    Примеры компонентов: Text, Button, TextField, LazyColumn, Scaffold.
                    """.trimIndent()
                )
            }
        )
        
        ExampleCard(
            title = "Kotlin корутины",
            preview = "Корутины в Kotlin - это легковесные потоки для асинхронного программирования...",
            onClick = {
                onSelectExample(
                    "Kotlin Coroutines",
                    """
                    Корутины в Kotlin - это легковесные потоки для асинхронного программирования.
                    
                    Основные концепции:
                    - suspend функции для асинхронных операций
                    - launch и async для запуска корутин
                    - withContext для переключения контекста
                    - Flow для реактивных потоков данных
                    
                    Диспетчеры:
                    - Dispatchers.Main - главный поток UI
                    - Dispatchers.IO - операции ввода/вывода
                    - Dispatchers.Default - вычислительные задачи
                    
                    Корутины автоматически управляют жизненным циклом и отменой.
                    """.trimIndent()
                )
            }
        )
        
        ExampleCard(
            title = "Machine Learning",
            preview = "Машинное обучение включает в себя различные методы и алгоритмы...",
            onClick = {
                onSelectExample(
                    "Введение в Machine Learning",
                    """
                    Машинное обучение (ML) - это раздел искусственного интеллекта.
                    
                    Типы обучения:
                    1. Supervised Learning (Обучение с учителем)
                       - Классификация
                       - Регрессия
                    
                    2. Unsupervised Learning (Обучение без учителя)
                       - Кластеризация
                       - Понижение размерности
                    
                    3. Reinforcement Learning (Обучение с подкреплением)
                       - Агенты и среды
                       - Награды и политики
                    
                    Популярные библиотеки: TensorFlow, PyTorch, scikit-learn.
                    LLM (Large Language Models) используют трансформерную архитектуру.
                    """.trimIndent()
                )
            }
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Назад к вводу")
        }
    }
}

@Composable
fun ExampleCard(
    title: String,
    preview: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = preview,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}
