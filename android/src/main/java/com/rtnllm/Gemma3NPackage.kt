package com.rtnllm

import com.facebook.react.TurboReactPackage
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.ReactApplicationContext

class Gemma3NPackage : TurboReactPackage() {
  override fun getModule(name: String?, ctx: ReactApplicationContext): NativeModule? =
    if (name == "RTNLLMGemma3N") Gemma3NModule(ctx) else null
}