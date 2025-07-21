import type { TurboModule } from "react-native/Libraries/TurboModule/RCTExport";
import { TurboModuleRegistry } from "react-native";

export interface Spec extends TurboModule {
  init(modelPath: string): Promise<string>;
  generateStreaming(
    prompt: string,
    onToken: (token: string, done: boolean) => void
  ): void;
}

export default TurboModuleRegistry.getEnforcing<Spec>("RTNLLMGemma3N");
