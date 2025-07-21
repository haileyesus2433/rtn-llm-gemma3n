package com.rtnllm

import com.facebook.react.TurboReactPackage
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.module.model.ReactModuleInfoProvider
import com.facebook.react.module.model.ReactModuleInfo

class Gemma3NPackage : TurboReactPackage() {
    override fun getModule(name: String, reactContext: ReactApplicationContext): NativeModule? =
        if (name == "RTNLLMGemma3N") Gemma3NModule(reactContext) else null

    override fun getReactModuleInfoProvider(): ReactModuleInfoProvider =
        ReactModuleInfoProvider {
            mapOf(
                "RTNLLMGemma3N" to ReactModuleInfo(
                    "RTNLLMGemma3N",
                    "RTNLLMGemma3N",
                    false, false, false, false
                )
            )
        }
}