package com.example.aiadvent_1.comparison

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aiadvent_1.ChatMessage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComparisonScreen(
    modifier: Modifier = Modifier,
    viewModel: ComparisonViewModel = viewModel()
) {
    val noFilterMessages by viewModel.noFilterMessages.collectAsState()
    val withFilterMessages by viewModel.withFilterMessages.collectAsState()
    val isNoFilterLoading by viewModel.isNoFilterLoading.collectAsState()
    val isWithFilterLoading by viewModel.isWithFilterLoading.collectAsState()
    val filterThreshold by viewModel.filterThreshold.collectAsState()
    
    val noFilterListState = rememberLazyListState()
    val withFilterListState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var showThresholdDialog by remember { mutableStateOf(false) }
    
    LaunchedEffect(noFilterMessages.size) {
        if (noFilterMessages.isNotEmpty()) {
            noFilterListState.animateScrollToItem(noFilterMessages.size - 1)
        }
    }
    
    LaunchedEffect(withFilterMessages.size) {
        if (withFilterMessages.isNotEmpty()) {
            withFilterListState.animateScrollToItem(withFilterMessages.size - 1)
        }
    }
    
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(
                            "Сравнение: Без фильтра vs С фильтром", 
                            fontSize = 16.sp, 
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Порог: ${String.format("%.2f", filterThreshold)}", 
                            fontSize = 12.sp
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showThresholdDialog = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Настройки порога фильтра")
                    }
                    IconButton(onClick = { viewModel.clearChats() }) {
                        Icon(Icons.Default.Clear, contentDescription = "Очистить чаты")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        bottomBar = {
            ComparisonInputField(
                value = inputText,
                onValueChange = { inputText = it },
                onSendClick = {
                    if (inputText.isNotBlank()) {
                        viewModel.sendMessage(inputText)
                        inputText = ""
                    }
                },
                isLoading = isNoFilterLoading || isWithFilterLoading
            )
        }
    ) { paddingValues ->
        // Два чата рядом
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
                // Чат без фильтра
                ChatColumn(
                    title = "Без фильтра",
                    messages = noFilterMessages,
                    isLoading = isNoFilterLoading,
                    listState = noFilterListState,
                    backgroundColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                
                // Чат с фильтром
                ChatColumn(
                    title = "С фильтром",
                    messages = withFilterMessages,
                    isLoading = isWithFilterLoading,
                    listState = withFilterListState,
                    backgroundColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
        
        // Диалог настройки порога фильтра
        if (showThresholdDialog) {
            ThresholdDialog(
                currentThreshold = filterThreshold,
                onThresholdChange = { newThreshold ->
                    viewModel.setFilterThreshold(newThreshold)
                    showThresholdDialog = false
                },
                onDismiss = { showThresholdDialog = false }
            )
        }
    }

@Composable
fun ThresholdDialog(
    currentThreshold: Float,
    onThresholdChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var thresholdText by remember { mutableStateOf(currentThreshold.toString()) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Настройка порога фильтра") },
        text = {
            Column {
                Text("Текущий порог: ${String.format("%.2f", currentThreshold)}")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { 
                        thresholdText = it
                    },
                    label = { Text("Порог (0.0 - 1.0)") },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Рекомендуемые значения:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("• 0.2 - Мягкий (больше результатов)", fontSize = 12.sp)
                Text("• 0.3 - Умеренный", fontSize = 12.sp)
                Text("• 0.45 - Строгий", fontSize = 12.sp)
                Text("• 0.55 - Очень строгий (по умолчанию)", fontSize = 12.sp)
                Text("• 0.6+ - Максимально строгий", fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val newThreshold = thresholdText.toFloatOrNull()
                    if (newThreshold != null && newThreshold in 0.0f..1.0f) {
                        onThresholdChange(newThreshold)
                    }
                }
            ) {
                Text("Применить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@Composable
fun ChatColumn(
    title: String,
    messages: List<ChatMessage>,
    isLoading: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(backgroundColor)
            .padding(8.dp)
    ) {
        // Заголовок чата с информацией
        Column(
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            // Показываем количество сообщений от AI
            val aiMessagesCount = messages.count { !it.isFromUser }
            if (aiMessagesCount > 0) {
                Text(
                    text = "Ответов: $aiMessagesCount",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        
        // Список сообщений
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { message ->
                ComparisonMessageBubble(message = message)
            }
            
            if (isLoading) {
                item {
                    LoadingIndicator()
                }
            }
        }
    }
}

@Composable
fun ComparisonMessageBubble(message: ChatMessage) {
    val alignment = if (message.isFromUser) Alignment.End else Alignment.Start
    val backgroundColor = if (message.isFromUser) 
        MaterialTheme.colorScheme.primary 
    else 
        MaterialTheme.colorScheme.surfaceVariant
    
    val textColor = if (message.isFromUser) 
        Color.White 
    else 
        MaterialTheme.colorScheme.onSurfaceVariant
    
    // Разделяем текст на основную часть и статистику
    val parts = if (!message.isFromUser && message.text.contains("📊 Статистика:")) {
        val statsIndex = message.text.indexOf("📊 Статистика:")
        message.text.substring(0, statsIndex).trim() to message.text.substring(statsIndex)
    } else {
        message.text to null
    }
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart = 12.dp,
                        topEnd = 12.dp,
                        bottomStart = if (message.isFromUser) 12.dp else 4.dp,
                        bottomEnd = if (message.isFromUser) 4.dp else 12.dp
                    )
                )
                .background(backgroundColor)
                .padding(10.dp)
                .widthIn(max = 240.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column {
                Text(
                    text = parts.first,
                    color = textColor,
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                )
                
                // Показываем статистику отдельно с меньшим шрифтом
                if (parts.second != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = parts.second!!,
                        color = textColor.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(2.dp))
        
        Text(
            text = if (message.isFromUser) "Вы" else "AI",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
fun LoadingIndicator() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComparisonInputField(
    value: String,
    onValueChange: (String) -> Unit,
    onSendClick: () -> Unit,
    isLoading: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .padding(bottom = 24.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text("Введите вопрос для сравнения...") },
            enabled = !isLoading,
            maxLines = 3,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
        
        Spacer(modifier = Modifier.width(8.dp))
        
        FloatingActionButton(
            onClick = {
                if (!isLoading) {
                    onSendClick()
                }
            },
            modifier = Modifier
                .size(52.dp)
                .then(
                    if (isLoading) {
                        Modifier.alpha(0.6f)
                    } else {
                        Modifier
                    }
                )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            } else {
                Icon(Icons.Default.Send, contentDescription = "Отправить")
            }
        }
    }
}

