package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.api.Content
import com.example.api.GenerateContentRequest
import com.example.api.GenerationConfig
import com.example.api.Part
import com.example.api.ResponseFormat
import com.example.api.ResponseFormatText
import com.example.api.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlinx.serialization.Serializable

@Serializable
data class AssistantResponse(
    val action: String,
    val reply: String
)

data class Message(val text: String, val isUser: Boolean)

class AssistantViewModel : ViewModel() {
    private val _messages = MutableStateFlow<List<Message>>(
        listOf(Message("Merhaba! Telefonunuzu kontrol etmenize veya sorularınızı yanıtlamaya hazırım.", false))
    )
    val messages: StateFlow<List<Message>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _currentAction = MutableStateFlow<String?>(null)
    val currentAction: StateFlow<String?> = _currentAction.asStateFlow()

    private val jsonSchema = buildJsonObject {
        put("type", "OBJECT")
        putJsonObject("properties") {
            putJsonObject("action") {
                put("type", "STRING")
                put("description", "The action to perform. MUST be one of: FLASHLIGHT_ON, FLASHLIGHT_OFF, WIFI_SETTINGS, BLUETOOTH_SETTINGS, VOLUME_UP, VOLUME_DOWN, OPEN_CAMERA, NONE.")
            }
            putJsonObject("reply") {
                put("type", "STRING")
                put("description", "A conversational reply in Turkish responding to the user's input.")
            }
        }
        put("required", kotlinx.serialization.json.buildJsonArray {
            add(kotlinx.serialization.json.JsonPrimitive("action"))
            add(kotlinx.serialization.json.JsonPrimitive("reply"))
        })
    }

    private val systemInstruction = Content(
        parts = listOf(
            Part(
                text = "Sen telefon özelliklerini kontrol edebilen yerel bir asistansın (Cihaz Zekası). Kullanıcı Türkçe bir komut verdiğinde, en uygun aksiyonu (action) seç ve kullanıcıya sıcak, doğal bir dilde (Türkçe) yanıt (reply) dön. Sadece şu aksiyonları alabilirsin: FLASHLIGHT_ON, FLASHLIGHT_OFF, WIFI_SETTINGS, BLUETOOTH_SETTINGS, VOLUME_UP, VOLUME_DOWN, OPEN_CAMERA, NONE. Aksiyon gerekmiyorsa NONE kullan."
            )
        )
    )

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return

        _messages.value = _messages.value + Message(userText, true)
        _isLoading.value = true
        _currentAction.value = null

        viewModelScope.launch {
            try {
                // Keep the last 10 messages for context
                val conversationHistory = _messages.value.takeLast(10).map { msg ->
                    Content(parts = listOf(Part(text = if (msg.isUser) msg.text else msg.text))) // API requires alternating roles for true chat, but for simplicity, we can pass it as one prompt or adapt it.
                    // Wait, Gemini strict chat format requires alternating "user" and "model" roles. Let's just send the whole history in a single text block for the user turn to avoid role formatting issues.
                }
                
                val promptText = _messages.value.joinToString("\n") { (if (it.isUser) "User" else "Assistant") + ": " + it.text } + "\nUser: $userText\nAssistant:"

                val request = GenerateContentRequest(
                    contents = listOf(Content(parts = listOf(Part(text = promptText)))),
                    systemInstruction = systemInstruction,
                    generationConfig = GenerationConfig(
                        temperature = 0.2f,
                        responseFormat = ResponseFormat(
                            text = ResponseFormatText(
                                mimeType = "application/json",
                                schema = jsonSchema
                            )
                        )
                    )
                )
                
                val response = RetrofitClient.service.generateContent(BuildConfig.GEMINI_API_KEY, request)
                val responseText = response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text
                
                if (responseText != null) {
                    val parsedResponse = Json { ignoreUnknownKeys = true }.decodeFromString<AssistantResponse>(responseText)
                    _messages.value = _messages.value + Message(parsedResponse.reply, false)
                    _currentAction.value = parsedResponse.action
                } else {
                    _messages.value = _messages.value + Message("Hata: Cevap okunamadı.", false)
                }

            } catch (e: Exception) {
                _messages.value = _messages.value + Message("Hata oluştu: ${e.message}", false)
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun actionHandled() {
        _currentAction.value = null
    }
}
