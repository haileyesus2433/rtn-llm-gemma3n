package com.rtnllm

import android.util.Log
import com.facebook.react.bridge.*
import com.facebook.react.modules.core.DeviceEventManagerModule
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInference.LlmInferenceOptions
import java.io.File
import java.io.FileNotFoundException

class Gemma3NModule(reactContext: ReactApplicationContext) :
    ReactContextBaseJavaModule(reactContext) {

    companion object {
        private const val TAG = "Gemma3N"
        private const val EVENT_STREAM_TOKEN = "Gemma3NStreamToken"
    }

    override fun getName() = "RTNLLMGemma3N"

    private var llm: LlmInference? = null

    private fun sendEvent(eventName: String, params: WritableMap) {
        reactApplicationContext
            .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
            .emit(eventName, params)
    }

    @ReactMethod
    fun init(config: ReadableMap, promise: Promise) {
    
        try {

            Log.d(TAG, "Initializing with config: ${config.toString()}")
                if (!config.hasKey("modelPath")) {
                    Log.e(TAG, "modelPath key not found in config")
                    promise.reject("INIT_ERROR", "modelPath is required")
                    return
                }

                val modelPath = config.getString("modelPath")
                if (modelPath.isNullOrEmpty()) {
                    promise.reject("INIT_ERROR", "modelPath cannot be null or empty")
                    return
                }

                if (!modelPath.endsWith(".task")) {
                    promise.reject("INIT_ERROR", "Model path must point to a .task file")
                    return
                }

                val file = File(modelPath)
                if (!file.exists()) {
                    throw FileNotFoundException(modelPath)
                }
                val maxTokens = if (config.hasKey("maxTokens") && !config.isNull("maxTokens")) config.getInt("maxTokens") else 1024
                val useGPU = if (config.hasKey("useGPU") && !config.isNull("useGPU")) config.getBoolean("useGPU") else false


                Log.d(TAG, "[initialize] file=$modelPath size=${file.length()}")

            
            val llmOptions = LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(modelPath) 
                    .setMaxTokens(maxTokens) 
                    .setPreferredBackend(if (useGPU) LlmInference.Backend.GPU else LlmInference.Backend.CPU) 
                    .build() 


            llm?.close()
            llm = LlmInference.createFromOptions(reactApplicationContext, llmOptions)
            Log.d(TAG, "[init] LlmInference created ✓")
            promise.resolve("ready")
        } catch (e: Exception) {
            Log.e(TAG, "[init] failed", e)
            llm?.close()
            llm = null
            promise.reject("INIT_ERROR", "Failed to initialize LLM: ${e.message ?: e.javaClass.simpleName}", e)
        }
    }

    @ReactMethod
    fun generateStreaming(prompt: String /* Callback onToken removed */) {
        val currentLlm = llm
        if (currentLlm == null) {
            Log.e(TAG, "[generateStreaming] LLM instance is null")
            val errorParams = Arguments.createMap().apply {
                putString("token", "[Error: LLM not initialized]")
                putBoolean("done", true)
            }
            sendEvent(EVENT_STREAM_TOKEN, errorParams)
            return
        }

        Log.d(TAG, "[generateStreaming] prompt=$prompt")

        try {
            currentLlm.generateResponseAsync(prompt) { partialResult: String?, done: Boolean ->
         
                reactApplicationContext.runOnUiQueueThread {
                    try {
                        val eventParams = Arguments.createMap().apply {
                            putString("token", partialResult ?: "")
                            putBoolean("done", done)

                        }
                        sendEvent(EVENT_STREAM_TOKEN, eventParams)
                    } catch (e: Exception) {
                        Log.e(TAG, "[generateStreaming] Error sending event", e)
                    }
                }
            }
            Log.d(TAG, "[generateStreaming] generateResponseAsync called")
        } catch (e: Exception) {
            Log.e(TAG, "[generateStreaming] Exception calling generateResponseAsync", e)
            val errorParams = Arguments.createMap().apply {
                putString("token", "[Error starting generation: ${e.message ?: e.javaClass.simpleName}]")
                putBoolean("done", true)
            }
            reactApplicationContext.runOnUiQueueThread {
                sendEvent(EVENT_STREAM_TOKEN, errorParams)
            }
        }
    }

    @ReactMethod
    fun close(promise: Promise) {
        try {
            llm?.close()
            llm = null
            Log.d(TAG, "[close] LLM instance closed")
            promise.resolve("closed")
        } catch (e: Exception) {
            Log.e(TAG, "[close] Error closing LLM instance", e)
            promise.reject("CLOSE_ERROR", "Failed to close LLM: ${e.message ?: e.javaClass.simpleName}", e)
        }
    }


    override fun onCatalystInstanceDestroy() {
        super.onCatalystInstanceDestroy()
        try {
            llm?.close()
            llm = null
            Log.d(TAG, "[onCatalystInstanceDestroy] LLM instance closed")
        } catch (e: Exception) {
            Log.w(TAG, "[onCatalystInstanceDestroy] Error closing LLM instance", e)
        }
    }
}