package com.example.aiadvent.mcp.repository

/**
 * Информация о структуре кода репозитория
 */
data class CodeStructure(
    /**
     * Структура директорий (первые несколько уровней)
     * Формат: относительный путь -> список файлов/директорий
     */
    val directoryStructure: Map<String, List<String>>,
    
    /**
     * Статистика по языкам программирования
     * Формат: расширение -> количество файлов
     */
    val languageStats: Map<String, Int>,
    
    /**
     * Основной язык программирования (определяется по наибольшему количеству файлов)
     */
    val primaryLanguage: String?,
    
    /**
     * Общая структура проекта (описание организации кода)
     */
    val projectOrganization: String,
    
    /**
     * Основные модули/пакеты проекта
     */
    val mainModules: List<String>,
    
    /**
     * Общее количество файлов исходного кода
     */
    val totalCodeFiles: Int,
    
    /**
     * Глубина сканирования (сколько уровней вложенности было проанализировано)
     */
    val scanDepth: Int
)
