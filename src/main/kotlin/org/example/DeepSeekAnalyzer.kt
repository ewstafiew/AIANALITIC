package org.example

import com.google.gson.Gson
import com.google.gson.JsonObject
import org.apache.hc.client5.http.classic.methods.HttpPost
import org.apache.hc.client5.http.impl.classic.HttpClients
import org.apache.hc.core5.http.ContentType
import org.apache.hc.core5.http.io.entity.StringEntity

class DeepSeekAnalyzer(private val apiKey: String = "") {
    private val gson = Gson()
    private val apiUrl = "https://api.deepseek.com/v1/chat/completions"
    
    // Для обратной совместимости
    constructor() : this(System.getenv("DEEPSEEK_API_KEY") ?: "")
    
    data class AnalysisRequest(
        val event: String,
        val documentation: String,
        val analysisType: String = "comparison"
    )
    
    data class DeepSeekResponse(
        val choices: List<Choice>
    )
    
    data class Choice(
        val message: Message
    )
    
    data class Message(
        val content: String
    )
    
    fun analyze(eventText: String, documentationText: String): String {
        if (apiKey.isEmpty()) {
            return """
                ⚠️ API ключ DeepSeek не введен!
                
                Для использования AI-анализа через DeepSeek:
                1. Получите API ключ на platform.deepseek.com
                2. Введите ключ в поле "API ключ DeepSeek:" вверху окна
                3. Отметьте чекбокс "Использовать API"
                4. Нажмите "Сравнить" еще раз
                
                🔍 Локальный анализ (без API ключа):
                ${performLocalAnalysis(eventText, documentationText)}
                
                💡 Совет: Вы можете использовать локальный анализ для проверки структуры,
                а затем включить AI-анализ с API ключом для более глубокого сравнения.
            """.trimIndent()
        }
        
        return try {
            performDeepSeekAnalysis(eventText, documentationText)
        } catch (e: Exception) {
            """
                ❌ Ошибка при обращении к DeepSeek API:
                ${e.message}
                
                Локальный анализ:
                ${performLocalAnalysis(eventText, documentationText)}
            """.trimIndent()
        }
    }
    
    private fun performDeepSeekAnalysis(eventText: String, documentationText: String): String {
        val httpClient = HttpClients.createDefault()
        
        try {
            val request = HttpPost(apiUrl)
            request.setHeader("Authorization", "Bearer $apiKey")
            request.setHeader("Content-Type", "application/json")
            
            val prompt = """
                Сравни событие аналитики с документацией.
                Проверь:
                1. Все ли параметры из разметки (attributes) есть в событии — перечисли отсутствующие.
                2. Есть ли в событии лишние параметры, которых нет в разметке.
                3. Соответствуют ли значения типам данных и примерам из описания параметров (если описание есть).
                4. Совпадают ли chapter, page, block, element, action с разметкой.
                Ответь кратко, по пунктам, на русском.
                
                событие:
                $eventText
                
                дока:
                $documentationText
            """.trimIndent()
            
            val requestBody = JsonObject().apply {
                addProperty("model", "deepseek-chat")
                addProperty("max_tokens", 2000)
                addProperty("temperature", 0.3)
                
                val messages = JsonObject().apply {
                    addProperty("role", "user")
                    addProperty("content", prompt)
                }
                
                add("messages", gson.toJsonTree(arrayOf(messages)))
            }
            
            request.entity = StringEntity(gson.toJson(requestBody), ContentType.APPLICATION_JSON)
            
            val response = httpClient.execute(request) { httpResponse ->
                val responseBody = httpResponse.entity.content.bufferedReader().use { it.readText() }
                gson.fromJson(responseBody, DeepSeekResponse::class.java)
            }
            
            return response.choices.firstOrNull()?.message?.content ?: "Пустой ответ от API"
        } finally {
            httpClient.close()
        }
    }
    
    private fun performLocalAnalysis(eventText: String, documentationText: String): String {
        val eventLines = eventText.lines()
        val docLines = documentationText.lines()
        
        val eventWordCount = eventText.split("\\s+".toRegex()).size
        val docWordCount = documentationText.split("\\s+".toRegex()).size
        
        val hasJson = eventText.contains("{") && eventText.contains("}")
        val hasParameters = documentationText.contains("параметр", ignoreCase = true) ||
                           documentationText.contains("parameter", ignoreCase = true)
        
        return """
            === ЛОКАЛЬНЫЙ АНАЛИЗ ===
            
            📊 Статистика события:
            - Строк: ${eventLines.size}
            - Слов: $eventWordCount
            - Содержит JSON: ${if (hasJson) "Да" else "Нет"}
            
            📚 Статистика документации:
            - Строк: ${docLines.size}
            - Слов: $docWordCount
            - Упоминания параметров: ${if (hasParameters) "Да" else "Нет"}
            
            🔍 Быстрый анализ:
            1. ${if (hasJson && hasParameters) "✅ JSON структура может быть сопоставлена с параметрами" else "⚠️ Требуется ручная проверка структуры"}
            2. ${if (eventWordCount > 50 && docWordCount > 100) "✅ Объем данных достаточен для анализа" else "⚠️ Мало данных для глубокого анализа"}
            3. ${if (eventText.contains("event", ignoreCase = true) || eventText.contains("событие", ignoreCase = true)) "✅ Событие идентифицировано" else "⚠️ Неясный тип события"}
            
            💡 Рекомендации:
            1. Проверьте соответствие имен параметров в событии и документации
            2. Убедитесь, что все обязательные поля присутствуют
            3. Сравните типы данных параметров
            
            ⏱️ Время анализа: ${System.currentTimeMillis()}
        """.trimIndent()
    }
    
    fun extractParametersFromText(text: String): List<String> {
        val regex = """(?i)(параметр|parameter|field|поле)[\s:]+([\wа-яА-Я]+)""".toRegex()
        return regex.findAll(text).map { it.groupValues[2] }.toList()
    }
    
    fun checkJsonStructure(jsonText: String): Boolean {
        return try {
            gson.fromJson(jsonText, Any::class.java)
            true
        } catch (e: Exception) {
            false
        }
    }
}