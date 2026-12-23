require "json"

package = JSON.parse(File.read(File.join(__dir__, "package.json")))

Pod::Spec.new do |s|
  s.name         = "NaverLogin"
  s.version      = package["version"]
  s.summary      = package["description"]
  s.homepage     = package["homepage"]
  s.license      = package["license"]
  s.authors      = package["author"]

  s.platforms    = { :ios => min_ios_version_supported }
  s.source       = { :git => "https://github.com/AndrewDongminYoo/react-native-naver-login.git", :tag => "#{s.version}" }

  s.source_files = "ios/**/*.{h,m,mm,swift,cpp}"
  s.private_header_files = "ios/**/*.h"

  s.swift_version = "5.9"
  s.pod_target_xcconfig = { "DEFINES_MODULE" => "YES" }

  # The Naver SDK dropped CocoaPods in 6.0.0, so it resolves through Swift Package Manager.
  spm_dependency(
    s,
    url: "https://github.com/naver/naveridlogin-sdk-ios-swift",
    requirement: { kind: "exactVersion", version: "6.0.0" },
    products: ["NidThirdPartyLogin"]
  )

  install_modules_dependencies(s)
end
