import Foundation
import React
import MediaPipeTasksGenai

@objc(RTNLLMGemma3N)
class RTNLLMGemma3N: RCTEventEmitter {
  
  private let tag = "Gemma3N"
  private let eventStreamToken = "Gemma3NStreamToken"
  
  private var llm: LlmInference?
  
  override func supportedEvents() -> [String]! {
    return [eventStreamToken]
  }
  
  @objc
  override static func requiresMainQueueSetup() -> Bool {
    return true
  }
  
  @objc
  func initModule(_ config: [AnyHashable: Any], resolver: @escaping RCTPromiseResolveBlock, rejecter: @escaping RCTPromiseRejectBlock) {
    DispatchQueue.global(qos: .background).async { [weak self] in
      guard let self = self else { return }
      do {
        RCTLogInfo("[%@] Initializing with config: %@", self.tag, config)
        
        guard let modelPath = config["modelPath"] as? String, !modelPath.isEmpty else {
          RCTLogError("[%@] modelPath is required and cannot be empty", self.tag)
          rejecter("INIT_ERROR", "modelPath is required and cannot be empty", nil)
          return
        }
        
        if !modelPath.hasSuffix(".bin") {
          rejecter("INIT_ERROR", "Model path must point to a .bin file", nil)
          return
        }
        
        guard let modelURL = Bundle.main.url(forResource: modelPath, withExtension: nil), FileManager.default.fileExists(atPath: modelURL.path) else {
          rejecter("INIT_ERROR", "Model file not found at path: \(modelPath)", nil)
          return
        }
        
        let maxTokens = config["maxTokens"] as? Int ?? 1024
        let useGPU = config["useGPU"] as? Bool ?? false
        
        RCTLogInfo("[%@] Initializing with modelPath=\(modelPath), maxTokens=\(maxTokens), useGPU=\(useGPU)", self.tag)
        
        let options = LlmInferenceOptions()
        options.baseopmodelPath = modelURL.path
        options.maxTokens = UInt(maxTokens)
        // options.sequencerConfig = SequencerConfig(backend: useGPU ? .metal : .xnnpack)
        
        self.llm?.close()
        self.llm = try LlmInference(options: options)
        RCTLogInfo("[%@] LlmInference created ✓", self.tag)
        resolver("ready")
      } catch {
        RCTLogError("[%@] Failed to initialize: %@", self.tag, error.localizedDescription)
        self.llm?.close()
        self.llm = nil
        rejecter("INIT_ERROR", "Failed to initialize LLM: \(error.localizedDescription)", error)
      }
    }
  }
  
  @objc
  func generateStreaming(_ prompt: String, resolver: @escaping RCTPromiseResolveBlock, rejecter: @escaping RCTPromiseRejectBlock) {
    guard let currentLlm = llm else {
      RCTLogError("[%@] LLM instance is null", tag)
      let errorParams: [String: Any] = [
        "token": "[Error: LLM not initialized]",
        "done": true
      ]
      self.sendEvent(withName: eventStreamToken, body: errorParams)
      resolver(nil) // Resolve since it's async, but we sent error via event
      return
    }
    
    RCTLogInfo("[%@] generateStreaming prompt=\(prompt)", tag)
    
    DispatchQueue.global(qos: .background).async { [weak self] in
      guard let self = self else { return }
      do {
        let resultStream = try currentLlm.generateResponseAsync(inputText: prompt)
        
        Task {
          do {
            for try await partialResult in resultStream {
              let eventParams: [String: Any] = [
                "token": partialResult,
                "done": false
              ]
              self.sendEvent(withName: self.eventStreamToken, body: eventParams)
            }
            let doneParams: [String: Any] = [
              "token": "",
              "done": true
            ]
            self.sendEvent(withName: self.eventStreamToken, body: doneParams)
            RCTLogInfo("[%@] generateStreaming completed", self.tag)
            resolver("done")
          } catch {
            RCTLogError("[%@] Error during streaming: %@", self.tag, error.localizedDescription)
            let errorParams: [String: Any] = [
              "token": "[Error: \(error.localizedDescription)]",
              "done": true
            ]
            self.sendEvent(withName: self.eventStreamToken, body: errorParams)
            rejecter("STREAM_ERROR", "Error during streaming: \(error.localizedDescription)", error)
          }
        }
      } catch {
        RCTLogError("[%@] Exception calling generateResponseAsync: %@", self.tag, error.localizedDescription)
        let errorParams: [String: Any] = [
          "token": "[Error starting generation: \(error.localizedDescription)]",
          "done": true
        ]
        self.sendEvent(withName: self.eventStreamToken, body: errorParams)
        rejecter("STREAM_ERROR", "Failed to start generation: \(error.localizedDescription)", error)
      }
    }
  }
  
  @objc
  func close(_ resolver: @escaping RCTPromiseResolveBlock, rejecter: @escaping RCTPromiseRejectBlock) {
    DispatchQueue.global(qos: .background).async { [weak self] in
      guard let self = self else { return }
      do {
        self.llm?.close()
        self.llm = nil
        RCTLogInfo("[%@] LLM instance closed", self.tag)
        resolver("closed")
      } catch {
        RCTLogError("[%@] Error closing LLM instance: %@", self.tag, error.localizedDescription)
        rejecter("CLOSE_ERROR", "Failed to close LLM: \(error.localizedDescription)", error)
      }
    }
  }
  
  deinit {
    llm?.close()
    llm = nil
    RCTLogInfo("[%@] Deinit: LLM instance closed", tag)
  }
}