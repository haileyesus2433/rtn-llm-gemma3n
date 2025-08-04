require "json"

package = JSON.parse(File.read(File.join(__dir__, "package.json")))

Pod::Spec.new do |s|
  s.name         = "rtn-llm-gemma3n"
  s.version      = package["version"]
  s.summary      = package["description"]
  s.homepage     = package["homepage"]
  s.license      = package["license"]
  s.authors      = package["author"]

  s.platforms    = { :ios => "13.0" } # Specify minimum iOS version (adjust if needed, but 13+ for async/await)
  s.source       = { :git => "https://github.com/haileyesus2433/rtn-llm-gemma3n.git", :tag => "#{s.version}" } # Update if using git

  # --- Add Swift source files ---
  s.source_files = "ios/**/*.{h,m,mm,swift}" # Include Swift files

  # --- Add MediaPipe dependency ---
  s.dependency "MediaPipeTasksGenAI" # Add the required pod
  s.dependency "MediaPipeTasksGenAIC" # Add the C API dependency if needed/used

  # --- React Native dependency ---
  s.dependency "React-Core"

  # --- Use frameworks ---
  s.use_frameworks! # Important for Swift pods and MediaPipe

  # --- Preserve path for React Native autolinking ---
  s.pod_target_xcconfig = {
    "DEFINES_MODULE" => "YES"
    # Add other necessary configurations if needed
  }

end