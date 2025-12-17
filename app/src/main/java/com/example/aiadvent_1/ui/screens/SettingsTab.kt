package com.example.aiadvent_1.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aiadvent_1.llm.LLMProvider
import com.example.aiadvent_1.profile.UserProfile
import com.example.aiadvent_1.viewmodels.UnifiedViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTab(
    viewModel: UnifiedViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    val currentProvider by viewModel.currentProvider
    val userProfile by viewModel.userProfile
    val tokenStats by viewModel.tokenStats
    val mcpToolsAvailable by viewModel.mcpToolsAvailable
    val ragEnabled by viewModel.ragEnabled
    
    val scope = rememberCoroutineScope()
    var showProfileDialog by remember { mutableStateOf(false) }
    
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Настройки", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // LLM Provider Section
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "LLM Провайдер",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = currentProvider == LLMProvider.DEEPSEEK,
                            onClick = { viewModel.switchProvider(LLMProvider.DEEPSEEK) },
                            label = { Text("DeepSeek") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = currentProvider == LLMProvider.OLLAMA,
                            onClick = { viewModel.switchProvider(LLMProvider.OLLAMA) },
                            label = { Text("Ollama") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            
            // User Profile Section
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Профиль пользователя",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            userProfile?.let { profile ->
                                if (profile.name.isNotEmpty()) {
                                    Text(
                                        profile.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { showProfileDialog = true }) {
                            Icon(Icons.Default.Edit, "Edit Profile")
                        }
                    }
                    
                    userProfile?.let { profile ->
                        if (profile.name.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Интересы: ${profile.interests.joinToString(", ")}", 
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            
            // Features Section
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Функции",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("RAG (Поиск по документам)")
                            Text(
                                "Использовать документы для ответов",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = ragEnabled,
                            onCheckedChange = { viewModel.enableRag(it) }
                        )
                    }
                    
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("MCP Инструменты")
                            Text(
                                if (mcpToolsAvailable) "${viewModel.activeTools.size} активных"
                                else "Не подключены",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            if (mcpToolsAvailable) Icons.Default.CheckCircle else Icons.Default.Info,
                            contentDescription = null,
                            tint = if (mcpToolsAvailable) 
                                MaterialTheme.colorScheme.primary 
                            else 
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            // Statistics Section
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Use key to force recomposition when tokenStats changes
                key(tokenStats.sessionTotalTokens, tokenStats.totalTokensAllTime) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Статистика токенов",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatItem("Сессия", "${tokenStats.sessionTotalTokens}")
                            StatItem("Входные", "${tokenStats.sessionPromptTokens}")
                            StatItem("Выходные", "${tokenStats.sessionCompletionTokens}")
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        Divider()
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            "Всего токенов: ${tokenStats.totalTokensAllTime}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            
            // Data Management
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Управление данными",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    OutlinedButton(
                        onClick = { viewModel.clearHistory() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Очистить историю чатов")
                    }
                }
            }
        }
    }
    
    if (showProfileDialog) {
        ProfileEditDialog(
            profile = userProfile,
            onDismiss = { showProfileDialog = false },
            onSave = { newProfile ->
                scope.launch {
                    viewModel.updateUserProfile(newProfile)
                    showProfileDialog = false
                }
            }
        )
    }
}

@Composable
fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ProfileEditDialog(
    profile: UserProfile?,
    onDismiss: () -> Unit,
    onSave: (UserProfile) -> Unit
) {
    var name by remember { mutableStateOf(profile?.name ?: "") }
    var interests by remember { mutableStateOf(profile?.interests?.joinToString(", ") ?: "") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Редактировать профиль") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Имя") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = interests,
                    onValueChange = { interests = it },
                    label = { Text("Интересы (через запятую)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val interestsList = interests.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                onSave(
                    UserProfile(
                        name = name,
                        interests = interestsList,
                        habits = profile?.habits ?: emptyList(),
                        dailyRoutine = profile?.dailyRoutine ?: com.example.aiadvent_1.profile.DailyRoutine(),
                        preferences = profile?.preferences ?: com.example.aiadvent_1.profile.Preferences()
                    )
                )
            }) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
