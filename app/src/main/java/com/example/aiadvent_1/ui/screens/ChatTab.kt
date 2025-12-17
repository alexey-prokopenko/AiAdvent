package com.example.aiadvent_1.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aiadvent_1.models.ChatMessage
import com.example.aiadvent_1.llm.LLMProvider
import com.example.aiadvent_1.viewmodels.UnifiedViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatTab(
    viewModel: UnifiedViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    val messages = viewModel.messages
    val isLoading by viewModel.isLoading
    val currentProvider by viewModel.currentProvider
    val tokenStats by viewModel.tokenStats
    val errorMessage by viewModel.errorMessage
    
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var showProviderMenu by remember { mutableStateOf(false) }
    
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }
    
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("AI Assistant", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${currentProvider.name} • Сессия: ${tokenStats.sessionTotalTokens} • Всего: ${tokenStats.totalTokensAllTime}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showProviderMenu = true }) {
                        Icon(Icons.Default.Settings, "Provider")
                    }
                    DropdownMenu(
                        expanded = showProviderMenu,
                        onDismissRequest = { showProviderMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("DeepSeek") },
                            onClick = {
                                viewModel.switchProvider(LLMProvider.DEEPSEEK)
                                showProviderMenu = false
                            },
                            leadingIcon = {
                                if (currentProvider == LLMProvider.DEEPSEEK) {
                                    Icon(Icons.Default.Check, null)
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Ollama (Local)") },
                            onClick = {
                                viewModel.switchProvider(LLMProvider.OLLAMA)
                                showProviderMenu = false
                            },
                            leadingIcon = {
                                if (currentProvider == LLMProvider.OLLAMA) {
                                    Icon(Icons.Default.Check, null)
                                }
                            }
                        )
                    }
                    
                    IconButton(onClick = { viewModel.clearHistory() }) {
                        Icon(Icons.Default.Delete, "Clear")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                errorMessage?.let {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            modifier = Modifier.padding(8.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 12.sp
                        )
                    }
                }
                
                InputField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    onSendClick = {
                        if (inputText.isNotBlank()) {
                            viewModel.sendMessage(inputText)
                            inputText = ""
                        }
                    },
                    onVoiceClick = {
                        // TODO: Implement speech recognition
                        // Will need to integrate SpeechRecognitionManager with ViewModel
                    },
                    isLoading = isLoading
                )
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { message ->
                MessageBubble(message)
            }
            
            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun MessageBubble(message: ChatMessage) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (message.isFromUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (message.isFromUser)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.secondaryContainer
                )
                .padding(12.dp)
        ) {
            Text(
                text = message.text,
                color = if (message.isFromUser)
                    MaterialTheme.colorScheme.onPrimaryContainer
                else
                    MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun InputField(
    value: String,
    onValueChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onVoiceClick: (() -> Unit)? = null,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text("Введите сообщение...") },
            enabled = !isLoading,
            maxLines = 4
        )
        
        if (onVoiceClick != null) {
            IconButton(
                onClick = onVoiceClick,
                enabled = !isLoading
            ) {
                Icon(Icons.Default.Mic, "Voice Input")
            }
        }
        
        IconButton(
            onClick = onSendClick,
            enabled = value.isNotBlank() && !isLoading
        ) {
            Icon(Icons.Default.Send, "Send")
        }
    }
}
