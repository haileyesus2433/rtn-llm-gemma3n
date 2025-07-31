import type { TurboModule } from "react-native";
import { TurboModuleRegistry } from "react-native";

export interface Spec extends TurboModule {
  init(modelPath: string): Promise<string>; // absolute path
  generateStreaming(
    prompt: string,
    onToken: (token: string, done: boolean) => void
  ): void;
}

export default TurboModuleRegistry.getEnforcing<Spec>("RTNLLMGemma3N");
