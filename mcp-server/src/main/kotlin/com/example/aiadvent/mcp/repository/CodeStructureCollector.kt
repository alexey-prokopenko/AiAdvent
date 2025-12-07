package com.example.aiadvent.mcp.repository

import java.io.File

object CodeStructureCollector {
    // Максимальная глубина сканирования
    private const val MAX_DEPTH = 4
    
    // Расширения файлов для определения языков программирования
    private val languageExtensions = mapOf(
        "kt" to "Kotlin",
        "java" to "Java",
        "js" to "JavaScript",
        "ts" to "TypeScript",
        "py" to "Python",
        "go" to "Go",
        "rs" to "Rust",
        "cpp" to "C++",
        "c" to "C",
        "cs" to "C#",
        "php" to "PHP",
        "rb" to "Ruby",
        "swift" to "Swift",
        "dart" to "Dart",
        "scala" to "Scala",
        "clj" to "Clojure",
        "hs" to "Haskell",
        "ml" to "OCaml",
        "erl" to "Erlang",
        "ex" to "Elixir",
        "sh" to "Shell",
        "sql" to "SQL",
        "xml" to "XML",
        "json" to "JSON",
        "yaml" to "YAML",
        "yml" to "YAML",
        "md" to "Markdown",
        "html" to "HTML",
        "css" to "CSS",
        "scss" to "SCSS",
        "sass" to "SASS",
        "vue" to "Vue",
        "jsx" to "React/JSX",
        "tsx" to "React/TSX"
    )
    
    // Служебные директории для исключения
    private val ignoredDirectories = setOf(
        ".git", ".svn", ".hg",
        "node_modules", "bower_components",
        "build", "target", "dist", "out", "bin",
        ".idea", ".vscode", ".eclipse",
        ".gradle", ".mvn",
        "vendor", "__pycache__", ".pytest_cache",
        ".next", ".nuxt", ".cache",
        "coverage", ".nyc_output",
        "tmp", "temp", ".tmp",
        "logs", "log"
    )
    
    // Расширения файлов с исходным кодом (не конфигурации)
    private val codeFileExtensions = setOf(
        "kt", "java", "js", "ts", "py", "go", "rs", "cpp", "c", "cs",
        "php", "rb", "swift", "dart", "scala", "clj", "hs", "ml", "erl", "ex",
        "jsx", "tsx", "vue"
    )
    
    /**
     * Собирает информацию о структуре кода проекта
     */
    fun collectCodeStructure(projectRoot: File): CodeStructure {
        val directoryStructure = mutableMapOf<String, List<String>>()
        val languageStats = mutableMapOf<String, Int>()
        var totalCodeFiles = 0
        
        // Обход директорий
        scanDirectory(projectRoot, "", 0, directoryStructure, languageStats)
        
        // Подсчет общего количества файлов кода
        totalCodeFiles = languageStats.values.sum()
        
        // Определение основного языка
        val primaryLanguage = languageStats.maxByOrNull { it.value }?.let { 
            languageExtensions[it.key] ?: it.key
        }
        
        // Определение основных модулей
        val mainModules = extractMainModules(directoryStructure)
        
        // Описание организации проекта
        val projectOrganization = describeProjectOrganization(directoryStructure, languageStats)
        
        return CodeStructure(
            directoryStructure = directoryStructure,
            languageStats = languageStats.mapKeys { languageExtensions[it.key] ?: it.key },
            primaryLanguage = primaryLanguage,
            projectOrganization = projectOrganization,
            mainModules = mainModules,
            totalCodeFiles = totalCodeFiles,
            scanDepth = MAX_DEPTH
        )
    }
    
    /**
     * Рекурсивно сканирует директорию
     */
    private fun scanDirectory(
        dir: File,
        relativePath: String,
        currentDepth: Int,
        directoryStructure: MutableMap<String, List<String>>,
        languageStats: MutableMap<String, Int>
    ) {
        if (!dir.exists() || !dir.isDirectory) return
        if (currentDepth > MAX_DEPTH) return
        
        // Пропускаем служебные директории
        if (ignoredDirectories.contains(dir.name)) return
        
        val children = mutableListOf<String>()
        val files = dir.listFiles() ?: return
        
        for (file in files) {
            if (file.isDirectory) {
                // Рекурсивно сканируем поддиректории
                if (!ignoredDirectories.contains(file.name) && currentDepth < MAX_DEPTH) {
                    val childPath = if (relativePath.isEmpty()) file.name else "$relativePath/${file.name}"
                    scanDirectory(file, childPath, currentDepth + 1, directoryStructure, languageStats)
                    children.add("${file.name}/")
                }
            } else if (file.isFile) {
                val extension = getFileExtension(file.name)
                if (extension != null) {
                    // Обновляем статистику по языкам
                    languageStats[extension] = (languageStats[extension] ?: 0) + 1
                    
                    // Добавляем файл в список, если это код
                    if (codeFileExtensions.contains(extension)) {
                        children.add(file.name)
                    }
                }
            }
        }
        
        // Сохраняем структуру, если есть содержимое
        if (children.isNotEmpty()) {
            val path = if (relativePath.isEmpty()) "." else relativePath
            directoryStructure[path] = children.sorted()
        }
    }
    
    /**
     * Извлекает расширение файла
     */
    private fun getFileExtension(filename: String): String? {
        val lastDot = filename.lastIndexOf('.')
        return if (lastDot > 0 && lastDot < filename.length - 1) {
            filename.substring(lastDot + 1).lowercase()
        } else {
            null
        }
    }
    
    /**
     * Извлекает основные модули проекта
     */
    private fun extractMainModules(directoryStructure: Map<String, List<String>>): List<String> {
        // Берем директории первого уровня
        val rootChildren = directoryStructure["."]?.filter { it.endsWith("/") }?.map { it.removeSuffix("/") }
            ?: emptyList()
        
        // Также смотрим на структуру, чтобы найти основные модули/пакеты
        val modules = mutableSetOf<String>()
        modules.addAll(rootChildren)
        
        // Ищем паттерны модулей в структуре (src/, lib/, app/, modules/, packages/)
        directoryStructure.keys.forEach { path ->
            val parts = path.split("/")
            if (parts.size <= 2) {
                parts.firstOrNull()?.let { modules.add(it) }
            }
        }
        
        return modules.filter { 
            !ignoredDirectories.contains(it) && 
            it.isNotEmpty() && 
            it != "."
        }.distinct().sorted().take(10) // Ограничиваем до 10 основных модулей
    }
    
    /**
     * Формирует описание организации проекта
     */
    private fun describeProjectOrganization(
        directoryStructure: Map<String, List<String>>,
        languageStats: Map<String, Int>
    ): String {
        val parts = mutableListOf<String>()
        
        // Анализ структуры директорий
        val hasSrcDir = directoryStructure.keys.any { it.contains("src") }
        val hasLibDir = directoryStructure.keys.any { it.contains("lib") }
        val hasAppDir = directoryStructure.keys.any { it.contains("app") }
        val hasModulesDir = directoryStructure.keys.any { it.contains("module") || it.contains("package") }
        
        when {
            hasModulesDir -> parts.add("Модульная архитектура с разделением на модули/пакеты")
            hasSrcDir && hasAppDir -> parts.add("Разделение на исходный код (src) и приложение (app)")
            hasSrcDir && hasLibDir -> parts.add("Разделение на исходный код (src) и библиотеки (lib)")
            hasSrcDir -> parts.add("Стандартная структура с директорией src")
            else -> parts.add("Кастомная организация проекта")
        }
        
        // Информация о языках
        val languages = languageStats.mapKeys { languageExtensions[it.key] ?: it.key }
            .toList()
            .sortedByDescending { it.second }
            .take(3)
            .joinToString(", ") { "${it.first} (${it.second})" }
        
        if (languages.isNotEmpty()) {
            parts.add("Используемые языки: $languages")
        }
        
        return parts.joinToString(". ")
    }
}
