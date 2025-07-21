package com.rtnllm

import android.content.res.AssetManager
import com.facebook.react.bridge.*
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceOptions
import java.io.File
import java.io.FileOutputStream

class Gemma3NModule(reactContext: ReactApplicationContext) :
  ReactContextBaseJavaModule(reactContext) {

  override fun getName() = "RTNLLMGemma3N"

  private var llm: LlmInference? = null

  @ReactMethod
  fun init(modelPath: String, promise: Promise) {
    Thread {
      try {
        val outFile = File(reactApplicationContext.filesDir, "gemma3n-2b-it-int4.task")
        if (!outFile.exists()) {
          val asset = reactApplicationContext.assets.open(modelPath)
          FileOutputStream(outFile).use { asset.copyTo(it) }
        }

        val opts = LlmInferenceOptions.builder()
          .setModelPath(outFile.absolutePath)
          .setMaxTokens(1024)
          .setTopK(40)
          .setTemperature(0.7f)
          .setEnableVisionModality(true)        // Gemma-3N = vision + GPU
          .setPreferredBackend(LlmInferenceOptions.Backend.GPU)
          .build()

        llm = LlmInference.createFromOptions(reactApplicationContext, opts)
        promise.resolve("ok")
      } catch (e: Exception) {
        promise.reject("INIT", e)
      }
    }.start()
  }

  @ReactMethod
  fun generateStreaming(prompt: String, tokenHandler: Callback) {
    Thread {
      llm?.generateResponseAsync(
        prompt,
        /* resultListener = */ { partial, done ->
          runOnUiThread { tokenHandler.invoke(partial, done) }
        }
      )
    }.start()
  }
}