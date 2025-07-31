package com.rtnllm

import android.util.Log
import android.os.Handler
import android.os.Looper
import com.facebook.react.bridge.*
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInference.LlmInferenceOptions
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

class Gemma3NModule(reactContext: ReactApplicationContext) :
    ReactContextBaseJavaModule(reactContext) {

    override fun getName() = "RTNLLMGemma3N"
    private var llm: LlmInference? = null

    @ReactMethod
    fun init(modelPath: String, promise: Promise) {
        Thread {
            try {
                val file = File(modelPath)
                if (!file.exists()) throw FileNotFoundException(modelPath)
                Log.d("Gemma3N", "[init] file=$modelPath size=${file.length()}")
                val opts = LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(file.absolutePath)
                    .setMaxTokens(1024)
                    .build()

                llm = LlmInference.createFromOptions(reactApplicationContext, opts)
                Log.d("Gemma3N", "[init] ready")
                promise.resolve("ready")
            } catch (e: Exception) {
                Log.e("Gemma3N", "[init] failed", e)
                promise.reject("INIT", e)
            }
        }.start()
    }

    @ReactMethod
    fun generateStreaming(prompt: String, onToken: Callback) {
        if (llm == null) {
            Log.e("Gemma3N", "[generateStreaming] LLM instance is null")
            return
        }
        Log.d("Gemma3N", "[generateStreaming] prompt=$prompt")
        Thread {
            llm?.generateResponseAsync(prompt) { partial, done ->
            // --- Add logging before invoking the callback ---
            Log.d("Gemma3N", "[generateStreaming] Invoking onToken - partial='$partial', done=$done")
                Handler(Looper.getMainLooper()).post {
                    onToken.invoke(partial, done)
                }
            }
        }.start()
    }
}