# Архитектура проекта AiAdvent

## Обзор

AiAdvent - Android приложение для общения с искусственным интеллектом на базе DeepSeek API.

## Архитектурный паттерн

Приложение следует архитектуре **MVVM (Model-View-ViewModel)**:

- **Model**: `ChatMessage`, `ChatApiModels` - модели данных
- **View**: `ChatScreen`, `MainActivity` - UI компоненты Compose
- **ViewModel**: `ChatViewModel` - управление состоянием и бизнес-логикой
- **Service**: `DeepSeekService` - слой для работы с API

## Поток данных

1. Пользователь вводит сообщение в `ChatScreen`
2. `ChatViewModel` получает сообщение через `sendMessage()`
3. `ChatViewModel` вызывает `DeepSeekService.generateResponse()`
4. `DeepSeekService` отправляет HTTP-запрос к DeepSeek API
5. Ответ обрабатывается и возвращается в `ViewModel`
6. `ViewModel` обновляет `StateFlow` с новым сообщением
7. UI автоматически обновляется через `collectAsState()`

## Технологический стек

- **Kotlin** - язык программирования
- **Jetpack Compose** - современный UI-фреймворк
- **Material Design 3** - дизайн-система
- **Retrofit 2** - HTTP-клиент для работы с API
- **OkHttp** - HTTP-клиент с логированием
- **Coroutines** - асинхронное программирование
- **ViewModel** - управление состоянием UI
- **StateFlow** - реактивные потоки данных

## Структура проекта

```
app/src/main/java/com/example/aiadvent_1/
├── MainActivity.kt          # Главная активность
├── ChatScreen.kt            # UI экрана чата
├── ChatViewModel.kt         # ViewModel для управления состоянием
├── DeepSeekService.kt       # Сервис для работы с DeepSeek API
├── ChatMessage.kt           # Модель сообщения
├── ChatApiModels.kt         # Модели для API запросов/ответов
└── ui/theme/                # Тема приложения
```

