# react-native-naver-login-turbo

[![npm version](https://img.shields.io/npm/v/react-native-naver-login-turbo)](https://www.npmjs.com/package/react-native-naver-login-turbo)
[![license](https://img.shields.io/npm/l/react-native-naver-login-turbo)](./LICENSE)
[![platform - ios](https://img.shields.io/badge/platform-iOS%2015.1%2B-blue?logo=apple)](https://developer.apple.com)
[![platform - android](https://img.shields.io/badge/platform-Android%2024%2B-green?logo=android)](https://developer.android.com)
[![naver sdk](https://img.shields.io/badge/Naver%20Login%20SDK-6.0.0-03C75A?logo=naver)](#supported-naver-sdk)
[![new architecture](https://img.shields.io/badge/New%20Architecture-TurboModule-orange)](https://reactnative.dev/docs/the-new-architecture/landing-page)

**React Native New Architecture (TurboModule)** library for Naver OAuth 2.0 login on iOS and Android, built on **Naver Login SDK 6.0.0** (PKCE and OpenID Connect).

The API follows [`@react-native-seoul/naver-login`](https://github.com/crossplatformkorea/react-native-naver-login), but it is not a drop-in replacement because it uses Naver SDK 6. See [Migrating](#migrating-from-react-native-seoulnaver-login).

> **New Architecture only.** This library does not support the legacy Bridge (Old Architecture).

**[한국어 문서 (Korean README)](./README.ko.md)**

---

## Table of Contents

- [Supported Naver SDK](#supported-naver-sdk)
- [Requirements](#requirements)
- [Naver Developer Console Setup](#naver-developer-console-setup)
- [Installation](#installation)
- [iOS Setup](#ios-setup)
- [Android Setup](#android-setup)
- [Usage](#usage)
- [API Reference](#api-reference)
- [Behavior Notes](#behavior-notes)
- [Running the Example App](#running-the-example-app)
- [Migrating from @react-native-seoul/naver-login](#migrating-from-react-native-seoulnaver-login)
- [Troubleshooting](#troubleshooting)
- [License](#license)

---

## Supported Naver SDK

| Library version | iOS SDK                                                                                                      | Android SDK                                                                                              | Client Secret in the app |
| --------------- | ------------------------------------------------------------------------------------------------------------ | -------------------------------------------------------------------------------------------------------- | ------------------------ |
| 0.2.0 or later  | [`naveridlogin-sdk-ios-swift` 6.0.0](https://github.com/naver/naveridlogin-sdk-ios-swift/releases/tag/6.0.0) | [`com.navercorp.nid:oauth` 6.0.0](https://github.com/naver/naveridlogin-sdk-android/releases/tag/v6.0.0) | Not used                 |
| 0.1.x           | `naveridlogin-sdk-ios` 4.x (no longer supported by Naver)                                                    | `com.navercorp.nid:oauth` 5.x                                                                            | Required                 |

---

## Requirements

| Item                  | Minimum version                   |
| --------------------- | --------------------------------- |
| React Native          | 0.80+ (New Architecture required) |
| iOS                   | 15.1+                             |
| Android               | API 24 (Android 7.0)+             |
| Xcode                 | 16+                               |
| Android Gradle Plugin | 8.x+                              |
| Kotlin                | 2.1+                              |

Naver SDK 6 is built with Kotlin 2.2, which Kotlin 2.0 cannot read. React Native 0.80 is the first version that defaults to Kotlin 2.1.

---

## Naver Developer Console Setup

Before using this library, register your application at the [Naver Developer Console](https://developers.naver.com/apps/#/register).

1. **Register an application** → Select **Naver Login** as the API to use.
2. Configure the login service environment:
   - Select the environments labeled **SDK v6.0.0 or later** (`SDK v6.0.0 이상`). They allow a login without a Client Secret.
   - **iOS**: Enter your iOS Bundle ID (e.g., `com.example.myapp`)
   - **Android**: Enter your Android package name (e.g., `com.example.myapp`)
3. For Android, also register the SHA-256 fingerprint of every certificate that signs your app. See [Physical device testing](#physical-device-testing--android).
4. After registration, note your **Client ID** (`consumerKey`). The app does not need the Client Secret.

---

## Installation

```sh
npm install react-native-naver-login-turbo
# or
yarn add react-native-naver-login-turbo
```

### iOS

```sh
cd ios && pod install
```

The podspec pulls in [`naveridlogin-sdk-ios-swift`](https://github.com/naver/naveridlogin-sdk-ios-swift) 6.0.0 through Swift Package Manager. CocoaPods still links the library itself. `pod install` can print an `[SPM] WARNING` about static linking; this SDK links statically.

### Android

`com.navercorp.nid:oauth:6.0.0` is added automatically from Maven Central. No additional steps required.

### Expo

Add the config plugin, then regenerate the native projects. Expo Go cannot load this library, so use a development build.

```json
{
  "expo": {
    "plugins": ["react-native-naver-login-turbo"]
  }
}
```

```sh
npx expo prebuild
```

The plugin registers the `Info.plist` entries from [iOS Setup](#ios-setup), and the Expo `AppDelegate` forwards the URL. There is nothing else to configure.

---

## iOS Setup

### Info.plist — Register URL Scheme

Register a URL Scheme so your app can receive the OAuth callback from the Naver app.

```xml
<key>CFBundleURLTypes</key>
<array>
  <dict>
    <key>CFBundleURLSchemes</key>
    <array>
      <string>nidlogin.$(PRODUCT_BUNDLE_IDENTIFIER)</string>
    </array>
  </dict>
</array>
```

The scheme is fixed: `nidlogin.` followed by your bundle identifier. The SDK does not accept another one.

### Info.plist — Naver App Allowlist

Allow the system to query whether the Naver app is installed.

```xml
<key>LSApplicationQueriesSchemes</key>
<array>
  <string>naversearchapp</string>
  <string>naversearchthirdlogin</string>
</array>
```

### AppDelegate — Forward URLs

This library receives the callback URL through React Native's `RCTLinkingManager`. Expo already forwards URLs to it. In a React Native CLI app, add this method to `AppDelegate` unless you already have it for deep links.

```swift
func application(
  _ app: UIApplication,
  open url: URL,
  options: [UIApplication.OpenURLOptionsKey: Any] = [:]
) -> Bool {
  RCTLinkingManager.application(app, open: url, options: options)
}
```

If your app uses the UIKit scene lifecycle, iOS sends the URL to the scene delegate instead. Add this method there. Apps built with the iOS 27 SDK must use scenes; see `example/ios/NaverLoginExample/AppDelegate.swift`.

```swift
func scene(_ scene: UIScene, openURLContexts URLContexts: Set<UIOpenURLContext>) {
  for context in URLContexts {
    RCTLinkingManager.application(UIApplication.shared, open: context.url, options: [:])
  }
}
```

Do not add any Naver-specific URL code.

---

## Android Setup

The SDK manifest declares its own activities, so `AndroidManifest.xml` needs no entry. Delete the `OAuthLoginActivity` that you added for 0.1.x: SDK 6 does not contain that class.

### ProGuard

The SDK ships its own consumer rules. No additional rule is required.

---

## Usage

### Initialize

Call this once at app startup, typically inside `useEffect` in your root component.

```typescript
import NaverLogin from 'react-native-naver-login-turbo';

NaverLogin.initialize({
  consumerKey: 'YOUR_CLIENT_ID',
  appName: 'MyApp',
  disableNaverAppAuthIOS: false, // iOS only, default false
});
```

### Login

```typescript
const result = await NaverLogin.login();

if (result.isSuccess && result.successResponse) {
  const { accessToken, tokenType, expiresAtUnixSecondString } =
    result.successResponse;
  console.log('Login succeeded:', accessToken);
} else if (result.failureResponse?.isCancel) {
  console.log('User cancelled login.');
} else {
  console.log('Login failed:', result.failureResponse?.message);
}
```

> **Important:** `login()` never rejects. Both errors and cancellations resolve as `{ isSuccess: false, failureResponse: { ... } }`. Check `result.isSuccess` — do not use `try/catch` to detect failure.

### Verify the User on Your Server (OpenID Connect)

Do not treat an access token from the app as proof of identity: a token issued to another app also returns a profile. Request an ID token and verify it on your server.

```typescript
const nonce = await fetchNonceFromYourServer();
const result = await NaverLogin.login({
  nonce,
  scopes: ['openid', 'profile'],
});

if (result.isSuccess) {
  await sendToYourServer(result.successResponse?.idToken);
}
```

This library and the Naver SDK do not verify the signature. Your server must check all of these:

- The RS256 signature, with the keys from `https://nid.naver.com/oauth2/jwks`
- `iss` is `https://nid.naver.com`
- `aud` is your Client ID
- `exp` is in the future
- `nonce` is the value your server issued, and it was not used before

### Get Profile

```typescript
const profile = await NaverLogin.getProfile(accessToken);

const {
  id,
  name,
  email,
  nickname,
  profile_image,
  birthday,
  birthyear,
  mobile,
  gender,
} = profile.response;
```

### Logout (local token removal only)

Removes the locally stored token without revoking it on the server.

```typescript
await NaverLogin.logout();
```

### Unlink (server revocation + local removal)

Sends a revocation request to the Naver server and then removes the local token. This fully severs the connection between your app and the user's Naver account.

```typescript
try {
  await NaverLogin.deleteToken();
} catch (e) {
  console.error('Unlink failed:', e);
}
```

### Full Example

```typescript
import { useEffect, useState } from 'react';
import { Button, Text, View } from 'react-native';
import NaverLogin, {
  type NaverLoginSuccessResponse,
} from 'react-native-naver-login-turbo';

export default function LoginScreen() {
  const [token, setToken] = useState<NaverLoginSuccessResponse | null>(null);

  useEffect(() => {
    NaverLogin.initialize({
      consumerKey: 'YOUR_CLIENT_ID',
      appName: 'MyApp',
    });
  }, []);

  const handleLogin = async () => {
    const result = await NaverLogin.login();
    if (result.isSuccess && result.successResponse) {
      setToken(result.successResponse);
    }
  };

  const handleLogout = async () => {
    await NaverLogin.logout();
    setToken(null);
  };

  return (
    <View>
      {token ? (
        <>
          <Text>{token.accessToken}</Text>
          <Button title="Logout" onPress={handleLogout} />
        </>
      ) : (
        <Button title="Login with Naver" onPress={handleLogin} />
      )}
    </View>
  );
}
```

---

## API Reference

### `NaverLogin.initialize(params)`

| Parameter                | Type      | Required | Description                                       |
| ------------------------ | --------- | -------- | ------------------------------------------------- |
| `consumerKey`            | `string`  | ✓        | Client ID from Naver Developer Console            |
| `appName`                | `string`  | ✓        | App name displayed on the login screen            |
| `disableNaverAppAuthIOS` | `boolean` | —        | Disable native Naver app login (default: `false`) |

Returns: `void` (synchronous)

The iOS SDK accepts one Client ID per process. A later call with a different `consumerKey` or `appName` has no effect on iOS until the app restarts.

---

### `NaverLogin.login(options?)`

| Option   | Type                | Default       | Description                                                         |
| -------- | ------------------- | ------------- | ------------------------------------------------------------------- |
| `nonce`  | `string`            | SDK-generated | Value bound to the ID token. Ignored unless `openid` is in `scopes` |
| `scopes` | `readonly string[]` | `['profile']` | Scopes to request. Add `openid` to receive an ID token              |

Returns: `Promise<NaverLoginResponse>` — **never rejects.**

```typescript
type NaverLoginResponse = {
  isSuccess: boolean;
  successResponse?: NaverLoginSuccessResponse;
  failureResponse?: NaverLoginFailureResponse;
};

type NaverLoginSuccessResponse = {
  accessToken: string;
  expiresAtUnixSecondString: string; // Unix timestamp in seconds, as a string
  tokenType: string; // typically "Bearer"
  idToken?: string; // raw JWT, only when scopes includes 'openid'
};

type NaverLoginFailureResponse = {
  message: string;
  isCancel: boolean;
  lastErrorCodeFromNaverSDK?: string; // Android only
  lastErrorDescriptionFromNaverSDK?: string; // Android only
};
```

---

### `NaverLogin.logout()`

Returns: `Promise<void>` — can reject if the native layer throws.

Removes the locally cached token. The token remains valid on the server.

---

### `NaverLogin.deleteToken()`

Returns: `Promise<void>` — rejects if the server request fails.

Sends a revocation request to Naver's server, then removes the local token. Unlike `logout()`, this can reject on network failure.

---

### `NaverLogin.getProfile(accessToken)`

| Parameter     | Type     | Description                       |
| ------------- | -------- | --------------------------------- |
| `accessToken` | `string` | Access token obtained after login |

Returns: `Promise<GetProfileResponse>` — rejects on HTTP or network errors.

```typescript
type GetProfileResponse = {
  resultcode: string; // "00" = success
  message: string; // "success"
  response: NaverProfileData;
};

type NaverProfileData = {
  id: string;
  email: string;
  name: string;
  profile_image: string | null;
  nickname: string | null;
  birthday: string | null; // "MM-DD" format
  birthyear: number | null;
  age: string | null; // e.g. "20-29"
  gender: string | null; // "M" | "F" | "U"
  mobile: string | null;
  mobile_e164: string | null;
  ci?: string | null; // CI (Connecting Information); only present if the Naver app has business-info + CI scope
};
```

---

## Behavior Notes

### `login()` never rejects

All failure cases — errors, cancellations, network issues — resolve as `{ isSuccess: false, failureResponse: {...} }`. A `try/catch` block will never catch a login failure.

```typescript
// ✅ Correct
const result = await NaverLogin.login();
if (!result.isSuccess) {
  const { isCancel, message } = result.failureResponse!;
}

// ❌ Wrong — catch is never called
try {
  const result = await NaverLogin.login();
} catch (e) {
  // unreachable
}
```

### Concurrent login protection

On both iOS and Android, if a second `login()` call arrives while one is already in progress, it immediately resolves as `{ isSuccess: false }`.

The Naver SDK does not report a user who leaves the Naver app and returns without an answer, so that `login()` stays pending. Keep the login button enabled when your app returns to the foreground: the next `login()` resolves the pending one with `isCancel: true` and starts again.

### `logout` vs `deleteToken`

|                      | `logout()`      | `deleteToken()`     |
| -------------------- | --------------- | ------------------- |
| Removes local token  | ✓               | ✓                   |
| Revokes server token | ✗               | ✓                   |
| Requires network     | ✗               | ✓                   |
| Can reject           | ✓               | ✓                   |
| Use case             | Simple sign-out | Full account unlink |

### Token expiry

SDK 6 does not issue a refresh token. When the access token expires, call `login()` again. If your server keeps its own session, the Naver token only has to live until your server has verified the login.

### Naver app not installed (iOS)

When `disableNaverAppAuthIOS` is `false` (default), the library attempts native app login if the Naver app is installed. If it is not installed, it automatically falls back to an in-app browser login.

### Parsing `expiresAtUnixSecondString`

On Android the value is `"0"` when the SDK could not store the expiry. Treat that token as expired.

```typescript
const expiresAt = new Date(parseInt(expiresAtUnixSecondString, 10) * 1000);
```

---

## Running the Example App

The `example/` directory contains a working sample app. Complete the checklist below before running it.

### Checklist

#### Step 1: Register your app at the Naver Developer Console

Register an application at [developers.naver.com](https://developers.naver.com/apps/#/register).

| Field                       | Value                                                    |
| --------------------------- | -------------------------------------------------------- |
| API                         | Naver Login                                              |
| iOS Bundle ID               | `naverlogin.example`                                     |
| Android package name        | `naverlogin.example`                                     |
| Android signing certificate | [SHA-256 fingerprint](#physical-device-testing--android) |

After registration you will receive a **Client ID**.

#### Step 2: Set credentials in `example/src/App.tsx`

Replace the constant at the top of the file with your Client ID.

```typescript
// example/src/App.tsx
const CLIENT_ID = 'YOUR_CLIENT_ID'; // ← your Client ID
```

#### Step 3: iOS `Info.plist` (already configured)

`example/ios/NaverLoginExample/Info.plist` already includes the following.

```xml
<!-- URL Scheme: receives the OAuth callback from the Naver app -->
<key>CFBundleURLTypes</key>
<array>
  <dict>
    <key>CFBundleURLSchemes</key>
    <array>
      <string>nidlogin.$(PRODUCT_BUNDLE_IDENTIFIER)</string>
    </array>
  </dict>
</array>

<!-- Allows querying whether the Naver app is installed -->
<key>LSApplicationQueriesSchemes</key>
<array>
  <string>naversearchapp</string>
  <string>naversearchthirdlogin</string>
</array>
```

> Without the `CFBundleURLSchemes` entry, the app never receives the callback from the Naver app.

#### Step 4: Run the example app

```sh
# Install dependencies (first time only)
yarn
cd example/ios && pod install && cd ../..

# Start Metro bundler (separate terminal)
yarn example start

# Run on a platform
yarn example ios     # iOS Simulator
yarn example android # Android Emulator or physical device
```

### Physical device testing — iOS

The iOS Simulator does not have the Naver app, so login falls back to the in-app browser. To test native Naver app login on a real device, ensure you have a valid **Team** and **Provisioning Profile** set in Xcode.

### Physical device testing — Android

Get the **SHA-256 fingerprint of the signing certificate** to register with the Naver Developer Console.

```sh
# Print the fingerprint of the example app's debug keystore
keytool -list -v -keystore example/android/app/debug.keystore \
  -alias androiddebugkey -storepass android | grep SHA256:
```

Register the value after `SHA256:` (`AA:BB:CC:...`) in the Android settings of your application in the Naver Developer Console. Each certificate has its own fingerprint, so register both debug and release. With Play App Signing, register the app signing key from the Play Console, not the upload key. SDK 6 cannot use the SHA-1 hash that you registered for 0.1.x.

---

## Migrating from @react-native-seoul/naver-login

### What changed

| Item                  | Before (`@react-native-seoul`) | This library                    |
| --------------------- | ------------------------------ | ------------------------------- |
| Architecture          | Old Bridge                     | New Architecture (TurboModule)  |
| `getAgreement`        | Supported                      | **Not ported** (see note below) |
| Naver SDK             | iOS 4.x, Android 5.x           | 6.0.0 on both platforms         |
| `consumerSecret`      | Required                       | **Removed** (the SDK uses PKCE) |
| iOS URL scheme        | `serviceUrlSchemeIOS`          | Fixed: `nidlogin.<bundle ID>`   |
| `refreshToken`        | In the response                | **Removed** (no longer issued)  |
| ID token              | Not supported                  | Request the `openid` scope      |
| iOS `openURL` handler | Naver-specific code            | `RCTLinkingManager` forwarding  |

> **Note on `getAgreement`.** It is **not** deprecated — `GET https://openapi.naver.com/v1/nid/agreement` is still live and documented, and the upstream package still ships it. It is a niche feature usable only by apps enrolled in Naver's "약관 동의 대행" (consent-delegation) program, and it is a plain REST call that never touches native code. We deliberately left it out because wrapping a bare `fetch` in this library adds little value: an app that needs it can call the endpoint directly with its own API client (same `Authorization: Bearer <accessToken>` header used by `getProfile`). An earlier version of this table incorrectly labelled it "deprecated"; that claim was unsourced and is wrong.

### What stayed the same

- `logout()`, `deleteToken()` and `getProfile()` signatures are identical, and `login()` still works without arguments
- `NaverLoginFailureResponse`, `GetProfileResponse` and `NaverProfileData` types are identical
- The `login()` never-rejects contract is preserved

---

## Troubleshooting

### iOS build error: no such module `NidThirdPartyLogin`

Run `pod install` again, then run **File → Packages → Resolve Package Versions** in Xcode. Open the `.xcworkspace`, not the `.xcodeproj`.

### iOS build error: missing `ReactCodegen` generated files

If Xcode reports missing files under `ios/build/generated/ios/ReactCodegen` after `pod install`, check `ios/.xcode.env.local`. React Native sources `.xcode.env.local` after `.xcode.env`, so a stale hard-coded `NODE_BINARY` path can prevent the Codegen script phase from running with the Node version you expect. Delete `ios/.xcode.env.local` or regenerate it from the active shell:

```sh
cd ios
echo 'export NODE_BINARY="$(command -v node)"' > .xcode.env.local
```

### iOS: app does not return after login

1. Verify that `Info.plist` has the `nidlogin.<bundle ID>` scheme and that `AppDelegate` or the scene delegate forwards URLs to `RCTLinkingManager`.
2. Verify that the iOS Bundle ID registered in the Naver Developer Console matches your actual Bundle ID.
3. Verify that `LSApplicationQueriesSchemes` contains both `naversearchapp` and `naversearchthirdlogin`.

### Android build error: incompatible Kotlin metadata

`metadata is 2.2.0, expected version is 2.0.0` means that your app uses Kotlin 2.0. Raise `kotlinVersion` to 2.1 or later.

### Android: `login()` immediately returns `isSuccess: false`

This happens when `login()` is called while the app is in the background (no current Activity). Only call `login()` in response to a user interaction.

### `deleteToken()` rejects

The request failed due to a network error or the token was already expired. If you want to sign the user out locally regardless of server-side revocation, use `logout()` instead.

---

## License

MIT © [Dongmin Yu](https://github.com/AndrewDongminYoo)
