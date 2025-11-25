package com.example.aiadvent_1

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.example.aiadvent_1.comparison.ComparisonScreen
import com.example.aiadvent_1.indexing.DocumentIndexer
import com.example.aiadvent_1.indexing.IndexingTest
import com.example.aiadvent_1.ui.theme.AiAdvent_1Theme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        setContent {
            AiAdvent_1Theme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    ComparisonScreen()
                }
            }
        }
        // Запускаем тест индексации RTF документов
        lifecycleScope.launch {
            val indexingTest = IndexingTest(this@MainActivity)
            indexingTest.testRtfDocuments()
        }
    }


}