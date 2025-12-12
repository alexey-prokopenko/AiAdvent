package com.example.aiadvent.mcp.api

import com.example.aiadvent.mcp.config.ChatApiConfig
import com.example.aiadvent.mcp.rag.OllamaChatMessage
import com.example.aiadvent.mcp.rag.OllamaClient
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class ChatApiServer(
    private val config: ChatApiConfig,
    private val ollamaClient: OllamaClient
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }
    
    fun createApplication(): Application.() -> Unit = {
        install(ContentNegotiation) {
            json(json)
        }
        
        install(CORS) {
            allowMethod(HttpMethod.Options)
            allowMethod(HttpMethod.Post)
            allowMethod(HttpMethod.Get)
            allowHeader(HttpHeaders.ContentType)
            allowHeader(HttpHeaders.Authorization)
            anyHost() // Для разработки разрешаем все хосты
        }
        
        routing {
            route("/v1") {
                post("/chat/completions") {
                    try {
                        val request = call.receive<ChatCompletionRequest>()
                        
                        // Конвертируем сообщения из формата DeepSeek в формат Ollama
                        val ollamaMessages = request.messages.map { msg ->
                            OllamaChatMessage(
                                role = msg.role,
                                content = msg.content
                            )
                        }
                        
                        // Вызываем Ollama API с параметрами из конфигурации (если не указаны в запросе)
                        val ollamaResponse = withContext(Dispatchers.IO) {
                            ollamaClient.chat(
                                model = config.modelName,
                                messages = ollamaMessages,
                                maxTokens = request.max_tokens ?: config.maxTokens,
                                temperature = request.temperature ?: config.temperature,
                                topP = config.topP,
                                topK = config.topK,
                                contextWindow = config.contextWindow,
                                repeatPenalty = config.repeatPenalty
                            )
                        }
                        
                        // Конвертируем ответ Ollama в формат DeepSeek
                        val response = ChatCompletionResponse(
                            model = config.modelName,
                            choices = listOf(
                                Choice(
                                    message = ChatMessageResponse(
                                        role = ollamaResponse.message.role,
                                        content = ollamaResponse.message.content
                                    )
                                )
                            ),
                            usage = Usage(
                                prompt_tokens = ollamaResponse.prompt_eval_count ?: 0,
                                completion_tokens = ollamaResponse.eval_count ?: 0,
                                total_tokens = (ollamaResponse.prompt_eval_count ?: 0) + (ollamaResponse.eval_count ?: 0)
                            )
                        )
                        
                        call.respond(response)
                        
                    } catch (e: Exception) {
                        println("Ошибка при обработке запроса: ${e.message}")
                        e.printStackTrace()
                        
                        val errorResponse = ErrorResponse(
                            error = ErrorDetail(
                                message = e.message ?: "Внутренняя ошибка сервера",
                                type = "server_error"
                            )
                        )
                        
                        call.respond(HttpStatusCode.InternalServerError, errorResponse)
                    }
                }
                
                get("/health") {
                    call.respond(mapOf("status" to "ok", "model" to config.modelName))
                }
            }
        }
    }
    
    fun start() {
        embeddedServer(Netty, port = config.port, host = config.host, module = createApplication())
            .start(wait = true)
    }
}
