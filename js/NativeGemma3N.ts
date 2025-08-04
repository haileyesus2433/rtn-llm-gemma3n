import type { TurboModule } from "react-native";
import { TurboModuleRegistry } from "react-native";

export interface LLMConfig {
  modelPath: string;

  maxTokens?: number;

  useGPU?: boolean;
}

export interface Spec extends TurboModule {
  init(config: LLMConfig): Promise<boolean>;

  generateStreaming(prompt: string): void;

  close(): Promise<string>;
}

export default TurboModuleRegistry.getEnforcing<Spec>("RTNLLMGemma3N");
