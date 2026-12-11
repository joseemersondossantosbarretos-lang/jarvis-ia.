
package com.jarvisai.app

import android.app.Activity
import android.os.Bundle
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val serverUrl =
        "https://jarvis-ai-backend-60g9.onrender.com/api/chat"

    private val conversationId = "android-jarvis"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }

        val messages = TextView(this).apply {
            text = "JARVIS: Olá! Como posso ajudar?"
            textSize = 18f
        }

        val input = EditText(this).apply {
            hint = "Digite sua mensagem..."
        }

        val send = Button(this).apply {
            text = "Enviar"
        }

        layout.addView(messages)
        layout.addView(input)
        layout.addView(send)
        setContentView(layout)

        send.setOnClickListener {
            val question = input.text.toString().trim()

            if (question.isEmpty()) return@setOnClickListener

            input.text.clear()
            send.isEnabled = false
            messages.append("\n\nVocê: $question\nJARVIS: Pensando...")

            executor.execute {
                try {
                    val connection =
                        URL(serverUrl).openConnection() as HttpURLConnection

                    connection.requestMethod = "POST"
                    connection.connectTimeout = 30000
                    connection.readTimeout = 30000
                    connection.doOutput = true
                    connection.setRequestProperty(
                        "Content-Type", "application/json"
                    )

                    val body = JSONObject().apply {
                        put("message", question)
                        put("conversation_id", conversationId)
                    }

                    connection.outputStream.use {
                        it.write(body.toString().toByteArray(Charsets.UTF_8))
                    }

                    val responseCode = connection.responseCode

                    val stream = if (responseCode in 200..299) {
                        connection.inputStream
                    } else {
                        connection.errorStream
                    }

                    val result = stream.bufferedReader().use {
                        it.readText()
                    }

                    connection.disconnect()

                    
val answer = "HTTP $responseCode\nResposta do servidor:\n$result"
                    {
                        JSONObject(result).optString(
                            "response", "Resposta não encontrada."
                        )
                    } else {
                        "Erro HTTP $responseCode: $result"
                    }

                    runOnUiThread {
                        messages.append("\n$answer")
                        send.isEnabled = true
                    }

                } catch (e: Exception) {
                    runOnUiThread {
                        messages.append(
                            "\nErro de conexão: ${e.message}"
                        )
                        send.isEnabled = true
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}
