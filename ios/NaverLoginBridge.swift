import Foundation
import NidThirdPartyLogin
import UIKit

/// Objective-C facade over the Swift-only Naver SDK.
///
/// It is a singleton because `NidOAuth` is one: the SDK accepts `initialize` once per
/// process, while React Native creates a new module instance on every JS reload.
/// All state is confined to the main queue. Naver SDK types must stay out of the
/// `@objc` surface, because the generated header cannot express them.
@objc(NaverLoginBridge)
public final class NaverLoginBridge: NSObject {
  @objc public static let shared = NaverLoginBridge()

  private static let notInitializedMessage = "NaverLogin.initialize() must be called first."

  private var isInitialized = false
  private var disableNaverApp = false
  private var pendingLogin: PendingLogin?

  private final class PendingLogin {
    let completion: ([String: Any]) -> Void
    let usesNaverApp: Bool
    var hasLeftApp = false
    var isAnswered = false

    init(usesNaverApp: Bool, completion: @escaping ([String: Any]) -> Void) {
      self.usesNaverApp = usesNaverApp
      self.completion = completion
    }

    /// The SDK does not report a user who returns from the Naver app without an answer,
    /// so only a new request can release the old one. The in-app browser always reports.
    var isAbandoned: Bool { usesNaverApp && hasLeftApp && !isAnswered }
  }

  override private init() {
    super.init()
    // Posted by RCTLinkingManager, so the host app needs no Naver-specific URL code.
    NotificationCenter.default.addObserver(
      self,
      selector: #selector(handleOpenURL(_:)),
      name: Notification.Name("RCTOpenURLNotification"),
      object: nil
    )
    NotificationCenter.default.addObserver(
      self,
      selector: #selector(handleEnterBackground),
      name: UIApplication.didEnterBackgroundNotification,
      object: nil
    )
  }

  @objc private func handleEnterBackground() {
    pendingLogin?.hasLeftApp = true
  }

  @objc private func handleOpenURL(_ notification: Notification) {
    // RCTLinkingManager sends the URL as a string.
    let value = notification.userInfo?["url"]
    guard let url = (value as? URL) ?? (value as? String).flatMap(URL.init(string:)) else { return }
    DispatchQueue.main.async {
      guard self.isInitialized else { return }
      if NidOAuth.shared.handleURL(url) {
        self.pendingLogin?.isAnswered = true
      }
    }
  }

  @objc public func initialize(clientId: String, appName: String, disableNaverApp: Bool) {
    DispatchQueue.main.async {
      if !self.isInitialized {
        NidOAuth.shared.initialize(appName: appName, clientId: clientId)
        self.isInitialized = true
      }
      self.disableNaverApp = disableNaverApp
      NidOAuth.shared.setLoginBehavior(
        disableNaverApp ? .inAppBrowser : .appPreferredWithInAppBrowserFallback
      )
    }
  }

  /// Never fails out of band: every outcome is a `NaverLoginResponse` dictionary.
  @objc public func login(
    scopes: [String],
    nonce: String?,
    completion: @escaping ([String: Any]) -> Void
  ) {
    DispatchQueue.main.async {
      // NidOAuth stops the process when it is used before initialize.
      guard self.isInitialized else {
        completion(Self.failure(message: Self.notInitializedMessage))
        return
      }
      if let previous = self.pendingLogin {
        guard previous.isAbandoned else {
          completion(Self.failure(message: "A login request is already in progress."))
          return
        }
        self.finish(
          previous,
          Self.failure(message: "The login was replaced by a newer request.", isCancel: true)
        )
      }
      let login = PendingLogin(usesNaverApp: self.opensNaverApp, completion: completion)
      self.pendingLogin = login

      NidOAuth.shared.requestLogin(scopes: Self.nidScopes(scopes), nonce: nonce) { result in
        DispatchQueue.main.async {
          switch result {
          case .success(let value):
            self.finish(login, Self.success(value))
          case .failure(let error):
            self.finish(
              login,
              Self.failure(message: error.description, isCancel: Self.isCancel(error))
            )
          }
        }
      }
    }
  }

  /// Ignores a request that already finished, because the promise settles only once.
  private func finish(_ login: PendingLogin, _ result: [String: Any]) {
    guard pendingLogin === login else { return }
    pendingLogin = nil
    login.completion(result)
  }

  /// Mirrors the channel that the SDK selects for `appPreferredWithInAppBrowserFallback`.
  private var opensNaverApp: Bool {
    guard !disableNaverApp, let url = URL(string: "naversearchthirdlogin://") else { return false }
    return UIApplication.shared.canOpenURL(url)
  }

  /// Clears local tokens only. `completion` receives an error message, or nil on success.
  @objc public func logout(completion: @escaping (String?) -> Void) {
    DispatchQueue.main.async {
      guard self.isInitialized else {
        completion(Self.notInitializedMessage)
        return
      }
      NidOAuth.shared.logout()
      completion(nil)
    }
  }

  /// Revokes on the server, then clears local tokens. `completion` receives an error message, or nil on success.
  @objc public func deleteToken(completion: @escaping (String?) -> Void) {
    DispatchQueue.main.async {
      guard self.isInitialized else {
        completion(Self.notInitializedMessage)
        return
      }
      NidOAuth.shared.disconnect { result in
        switch result {
        case .success:
          completion(nil)
        case .failure(let error):
          completion(error.description)
        }
      }
    }
  }

  private static func nidScopes(_ scopes: [String]) -> Set<NidScope> {
    Set(scopes.map { scope in
      switch scope {
      case "openid": return .openid
      case "profile": return .profile
      default: return .custom(scope)
      }
    })
  }

  private static func isCancel(_ error: NidError) -> Bool {
    if case .clientError(.canceledByUser) = error { return true }
    return false
  }

  private static func success(_ login: LoginResult) -> [String: Any] {
    var response: [String: Any] = [
      "accessToken": login.accessToken.tokenString,
      "expiresAtUnixSecondString": String(Int(login.accessToken.expiresAt.timeIntervalSince1970)),
      // The iOS SDK does not expose the token type. Naver issues bearer tokens only.
      "tokenType": "Bearer",
    ]
    response["idToken"] = login.idToken?.rawValue
    return ["isSuccess": true, "successResponse": response]
  }

  private static func failure(message: String, isCancel: Bool = false) -> [String: Any] {
    [
      "isSuccess": false,
      "failureResponse": ["message": message, "isCancel": isCancel] as [String: Any],
    ]
  }
}
