# react-native-naver-login-turbo

[![npm version](https://img.shields.io/npm/v/react-native-naver-login-turbo)](https://www.npmjs.com/package/react-native-naver-login-turbo)
[![license](https://img.shields.io/npm/l/react-native-naver-login-turbo)](./LICENSE)
[![platform - ios](https://img.shields.io/badge/platform-iOS%2015.1%2B-blue?logo=apple)](https://developer.apple.com)
[![platform - android](https://img.shields.io/badge/platform-Android%2024%2B-green?logo=android)](https://developer.android.com)
[![naver sdk](https://img.shields.io/badge/Naver%20Login%20SDK-6.0.0-03C75A?logo=naver)](#지원하는-네이버-sdk)
[![new architecture](https://img.shields.io/badge/New%20Architecture-TurboModule-orange)](https://reactnative.dev/docs/the-new-architecture/landing-page)

React Native **New Architecture(TurboModule)** 기반의 네이버 OAuth 2.0 로그인 라이브러리입니다. iOS와 Android 모두 **네이버 로그인 SDK 6.0.0**(PKCE, OpenID Connect)을 사용합니다.
[`@react-native-seoul/naver-login`](https://github.com/crossplatformkorea/react-native-naver-login)과 비슷한 API를 제공하지만, 네이버 SDK 6을 사용하므로 그대로 교체할 수는 없습니다. [마이그레이션](#react-native-seoulnaver-login-마이그레이션)을 확인하세요.

> **React Native New Architecture 전용입니다.** Old Architecture(Bridge) 환경에서는 동작하지 않습니다.

**[English README](./README.md)**

---

## 목차

- [지원하는 네이버 SDK](#지원하는-네이버-sdk)
- [요구사항](#요구사항)
- [네이버 개발자 센터 설정](#네이버-개발자-센터-설정)
- [설치](#설치)
- [iOS 설정](#ios-설정)
- [Android 설정](#android-설정)
- [사용법](#사용법)
- [API 레퍼런스](#api-레퍼런스)
- [동작 방식 및 주의사항](#동작-방식-및-주의사항)
- [예제 앱 실행하기](#예제-앱-실행하기)
- [@react-native-seoul/naver-login 마이그레이션](#react-native-seoulnaver-login-마이그레이션)
- [문제 해결](#문제-해결)
- [라이선스](#라이선스)

---

## 지원하는 네이버 SDK

| 라이브러리 버전 | iOS SDK                                                                                                      | Android SDK                                                                                              | 앱의 Client Secret |
| --------------- | ------------------------------------------------------------------------------------------------------------ | -------------------------------------------------------------------------------------------------------- | ------------------ |
| 0.2.0 이상      | [`naveridlogin-sdk-ios-swift` 6.0.0](https://github.com/naver/naveridlogin-sdk-ios-swift/releases/tag/6.0.0) | [`com.navercorp.nid:oauth` 6.0.0](https://github.com/naver/naveridlogin-sdk-android/releases/tag/v6.0.0) | 사용하지 않음      |
| 0.1.x           | `naveridlogin-sdk-ios` 4.x (네이버 지원 종료)                                                                | `com.navercorp.nid:oauth` 5.x                                                                            | 필수               |

---

## 요구사항

| 항목                  | 최소 버전                         |
| --------------------- | --------------------------------- |
| React Native          | 0.80 이상 (New Architecture 필수) |
| iOS                   | 15.1 이상                         |
| Android               | API 24 (Android 7.0) 이상         |
| Xcode                 | 16 이상                           |
| Android Gradle Plugin | 8.x 이상                          |
| Kotlin                | 2.1 이상                          |

네이버 SDK 6은 Kotlin 2.2로 빌드되어 Kotlin 2.0에서는 읽을 수 없습니다. React Native는 0.80부터 Kotlin 2.1을 기본으로 사용합니다.

---

## 네이버 개발자 센터 설정

라이브러리를 사용하기 전에 [네이버 개발자 센터](https://developers.naver.com/apps/#/register)에서 앱을 등록해야 합니다.

1. **애플리케이션 등록** → 사용 API: **네이버 로그인** 선택
2. 로그인 오픈 API 서비스 환경:
   - 이름에 **SDK v6.0.0 이상**이 표시된 환경을 선택합니다. 이 환경에서만 Client Secret 없이 로그인할 수 있습니다.
   - **iOS**: iOS Bundle ID 입력 (예: `com.example.myapp`)
   - **Android**: Android 앱 패키지명 입력 (예: `com.example.myapp`)
3. Android는 앱 서명에 쓰는 모든 인증서의 SHA-256 지문도 등록합니다. [실기기 테스트](#android-실기기-테스트-시-추가-설정)를 참고하세요.
4. 등록 후 **Client ID**(`consumerKey`)를 메모합니다. 앱에는 Client Secret이 필요하지 않습니다.

---

## 설치

```sh
npm install react-native-naver-login-turbo
# 또는
yarn add react-native-naver-login-turbo
```

### iOS

```sh
cd ios && pod install
```

podspec이 Swift Package Manager로 [`naveridlogin-sdk-ios-swift`](https://github.com/naver/naveridlogin-sdk-ios-swift) 6.0.0을 가져옵니다. CocoaPods는 라이브러리를 연결하는 데 계속 사용합니다. `pod install`이 정적 링크에 대한 `[SPM] WARNING`을 출력할 수 있지만, 이 SDK는 정적으로도 링크됩니다.

### Android

Maven Central에서 `com.navercorp.nid:oauth:6.0.0`이 자동으로 추가됩니다. 추가 작업은 필요하지 않습니다.

### Expo

Config plugin을 추가한 뒤 네이티브 프로젝트를 다시 생성합니다. Expo Go에서는 동작하지 않으므로 development build를 사용하세요.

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

플러그인이 아래 [iOS 설정](#ios-설정)의 `Info.plist` 항목을 등록하고, Expo의 `AppDelegate`가 URL을 전달합니다. 직접 설정할 항목은 없습니다.

---

## iOS 설정

### Info.plist — URL Scheme 등록

네이버 앱에서 콜백을 받기 위해 URL Scheme을 등록합니다.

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

스킴은 `nidlogin.` 뒤에 번들 ID를 붙인 값으로 고정되어 있으며, SDK는 다른 값을 받지 않습니다.

### Info.plist — 네이버 앱 화이트리스트

네이버 앱으로 로그인을 시도할 수 있도록 LSApplicationQueriesSchemes에 등록합니다.

```xml
<key>LSApplicationQueriesSchemes</key>
<array>
  <string>naversearchapp</string>
  <string>naversearchthirdlogin</string>
</array>
```

### AppDelegate — URL 전달

이 라이브러리는 React Native의 `RCTLinkingManager`를 통해 콜백 URL을 받습니다. Expo는 이미 URL을 전달합니다. React Native CLI 앱은 딥링크용으로 추가한 적이 없다면 `AppDelegate`에 다음 메서드를 추가하세요.

```swift
func application(
  _ app: UIApplication,
  open url: URL,
  options: [UIApplication.OpenURLOptionsKey: Any] = [:]
) -> Bool {
  RCTLinkingManager.application(app, open: url, options: options)
}
```

UIKit scene 생명주기를 사용하는 앱에서는 iOS가 URL을 scene delegate로 보내므로, 그곳에 다음 메서드를 추가하세요. iOS 27 SDK로 빌드하는 앱은 scene을 사용해야 합니다. 전체 예시는 `example/ios/NaverLoginExample/AppDelegate.swift`에 있습니다.

```swift
func scene(_ scene: UIScene, openURLContexts URLContexts: Set<UIOpenURLContext>) {
  for context in URLContexts {
    RCTLinkingManager.application(UIApplication.shared, open: context.url, options: [:])
  }
}
```

네이버 전용 URL 코드는 추가하지 마세요.

---

## Android 설정

SDK 매니페스트가 필요한 액티비티를 직접 선언하므로 `AndroidManifest.xml`에 추가할 항목이 없습니다. 0.1.x에서 추가한 `OAuthLoginActivity`는 삭제하세요. SDK 6에는 이 클래스가 없습니다.

### ProGuard

SDK가 consumer rule을 포함하므로 추가 규칙이 필요하지 않습니다.

---

## 사용법

### 초기화

앱 시작 시 한 번만 호출합니다. 일반적으로 루트 컴포넌트의 `useEffect` 내에서 호출합니다.

```typescript
import NaverLogin from 'react-native-naver-login-turbo';

NaverLogin.initialize({
  consumerKey: 'YOUR_CLIENT_ID',
  appName: 'MyApp',
  disableNaverAppAuthIOS: false, // iOS 전용, 기본값 false
});
```

### 로그인

```typescript
const result = await NaverLogin.login();

if (result.isSuccess && result.successResponse) {
  const { accessToken, tokenType, expiresAtUnixSecondString } =
    result.successResponse;
  console.log('로그인 성공:', accessToken);
} else if (result.failureResponse?.isCancel) {
  console.log('사용자가 로그인을 취소했습니다.');
} else {
  console.log('로그인 실패:', result.failureResponse?.message);
}
```

> **중요:** `login()`은 절대 `reject`하지 않습니다. 오류와 취소 모두 `{ isSuccess: false, failureResponse: { ... } }` 형태로 resolve됩니다. `try/catch`가 아닌 `result.isSuccess`로 결과를 판별하세요.

### 서버에서 사용자 검증하기 (OpenID Connect)

앱이 보낸 access token만으로 사용자를 인증하지 마세요. 다른 앱에 발급된 토큰으로도 프로필이 조회됩니다. ID Token을 요청하고 서버에서 검증하세요.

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

이 라이브러리와 네이버 SDK는 서명을 검증하지 않습니다. 서버에서 다음 항목을 모두 확인해야 합니다.

- RS256 서명 (`https://nid.naver.com/oauth2/jwks`의 공개키 사용)
- `iss`가 `https://nid.naver.com`인지
- `aud`가 앱의 Client ID인지
- `exp`가 지나지 않았는지
- `nonce`가 서버에서 발급한 값이고 이미 사용한 값이 아닌지

### 프로필 조회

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

### 로그아웃 (로컬 토큰 삭제만)

서버에서 토큰을 무효화하지 않고 기기에 저장된 토큰만 삭제합니다.

```typescript
await NaverLogin.logout();
```

### 연동 해제 (서버 토큰 무효화 + 로컬 삭제)

서버에서 토큰을 무효화한 뒤 로컬 토큰도 삭제합니다. 앱과 네이버 계정 간의 연결을 완전히 해제합니다.

```typescript
try {
  await NaverLogin.deleteToken();
} catch (e) {
  console.error('연동 해제 실패:', e);
}
```

### 전체 예시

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
          <Button title="로그아웃" onPress={handleLogout} />
        </>
      ) : (
        <Button title="네이버 로그인" onPress={handleLogin} />
      )}
    </View>
  );
}
```

---

## API 레퍼런스

### `NaverLogin.initialize(params)`

| 파라미터                 | 타입      | 필수 | 설명                                        |
| ------------------------ | --------- | ---- | ------------------------------------------- |
| `consumerKey`            | `string`  | ✓    | 네이버 개발자 센터 Client ID                |
| `appName`                | `string`  | ✓    | 앱 이름 (로그인 화면에 표시)                |
| `disableNaverAppAuthIOS` | `boolean` | —    | 네이버 앱 로그인 비활성화 (기본값: `false`) |

반환값: `void` (동기)

iOS SDK는 프로세스마다 Client ID를 한 번만 받습니다. 다른 `consumerKey`나 `appName`으로 다시 호출해도 iOS에서는 앱을 재시작하기 전까지 반영되지 않습니다.

---

### `NaverLogin.login(options?)`

| 옵션     | 타입                | 기본값        | 설명                                                          |
| -------- | ------------------- | ------------- | ------------------------------------------------------------- |
| `nonce`  | `string`            | SDK가 생성    | ID Token에 포함할 값. `scopes`에 `openid`가 없으면 무시됩니다 |
| `scopes` | `readonly string[]` | `['profile']` | 요청할 scope. ID Token을 받으려면 `openid`를 추가합니다       |

반환값: `Promise<NaverLoginResponse>` — **절대 reject하지 않습니다.**

```typescript
type NaverLoginResponse = {
  isSuccess: boolean;
  successResponse?: NaverLoginSuccessResponse;
  failureResponse?: NaverLoginFailureResponse;
};

type NaverLoginSuccessResponse = {
  accessToken: string;
  expiresAtUnixSecondString: string; // Unix 타임스탬프 (초 단위 문자열)
  tokenType: string; // 일반적으로 "Bearer"
  idToken?: string; // JWT 원문, scopes에 'openid'가 있을 때만 포함
};

type NaverLoginFailureResponse = {
  message: string;
  isCancel: boolean;
  lastErrorCodeFromNaverSDK?: string; // Android 전용
  lastErrorDescriptionFromNaverSDK?: string; // Android 전용
};
```

---

### `NaverLogin.logout()`

반환값: `Promise<void>` — native 레이어에서 예외가 발생하면 reject될 수 있습니다.

로컬에 저장된 토큰만 삭제합니다. 서버의 토큰은 여전히 유효합니다.

---

### `NaverLogin.deleteToken()`

반환값: `Promise<void>` — 서버 통신 실패 시 reject합니다.

서버에 토큰 무효화 요청을 보낸 뒤 로컬 토큰을 삭제합니다. `logout()`과 달리 네트워크 오류 시 reject될 수 있습니다.

---

### `NaverLogin.getProfile(accessToken)`

| 파라미터      | 타입     | 설명                       |
| ------------- | -------- | -------------------------- |
| `accessToken` | `string` | 로그인 후 받은 액세스 토큰 |

반환값: `Promise<GetProfileResponse>` — HTTP 오류 또는 네트워크 실패 시 reject합니다.

```typescript
type GetProfileResponse = {
  resultcode: string; // "00" = 성공
  message: string; // "success"
  response: NaverProfileData;
};

type NaverProfileData = {
  id: string;
  email: string;
  name: string;
  profile_image: string | null;
  nickname: string | null;
  birthday: string | null; // "MM-DD" 형식
  birthyear: number | null;
  age: string | null; // "20-29" 형식
  gender: string | null; // "M" | "F" | "U"
  mobile: string | null;
  mobile_e164: string | null;
  ci?: string | null; // CI (본인확인 연계정보); 비즈니스 정보 등록 + CI 정보 권한이 있어야 응답에 포함됨
};
```

---

## 동작 방식 및 주의사항

### `login()`은 절대 reject하지 않는다

오류, 취소, 네트워크 장애 등 모든 실패 상황은 `{ isSuccess: false, failureResponse: {...} }` 형태로 resolve됩니다. `try/catch`로는 실패를 감지할 수 없습니다.

```typescript
// ✅ 올바른 방법
const result = await NaverLogin.login();
if (!result.isSuccess) {
  const { isCancel, message } = result.failureResponse!;
}

// ❌ 잘못된 방법 — catch는 호출되지 않음
try {
  const result = await NaverLogin.login();
} catch (e) {
  // 절대 여기에 도달하지 않음
}
```

### 동시 로그인 요청 보호

iOS와 Android 모두 동시에 두 번째 `login()` 요청이 들어오면 즉시 `{ isSuccess: false }`로 resolve됩니다.

사용자가 네이버 앱에서 응답하지 않고 돌아오면 네이버 SDK가 이를 알려 주지 않아 `login()`이 대기 상태로 남을 수 있습니다. 앱이 포그라운드로 돌아오면 로그인 버튼을 다시 누를 수 있게 해 두세요. 다음 `login()` 호출이 대기 중인 요청을 `isCancel: true`로 끝내고 새로 시작합니다.

### `logout` vs `deleteToken`

|                  | `logout()`    | `deleteToken()` |
| ---------------- | ------------- | --------------- |
| 로컬 토큰 삭제   | ✓             | ✓               |
| 서버 토큰 무효화 | ✗             | ✓               |
| 네트워크 필요    | ✗             | ✓               |
| reject 가능      | ✓             | ✓               |
| 사용 시나리오    | 단순 로그아웃 | 계정 연동 해제  |

### 토큰 만료

SDK 6은 refresh token을 발급하지 않습니다. access token이 만료되면 `login()`을 다시 호출하세요. 서버가 자체 세션을 관리한다면 네이버 토큰은 서버가 로그인을 검증할 때까지만 유효하면 됩니다.

### iOS 네이버 앱 미설치 시

`disableNaverAppAuthIOS: false`(기본값)이면 네이버 앱이 설치되어 있을 때 앱 로그인을 시도합니다. 미설치 시 자동으로 인앱 브라우저 로그인으로 폴백됩니다.

### expiresAtUnixSecondString 파싱

Android에서는 SDK가 만료 시각을 저장하지 못하면 `"0"`을 반환합니다. 이 경우 토큰이 만료된 것으로 처리하세요.

```typescript
const expiresAt = new Date(parseInt(expiresAtUnixSecondString, 10) * 1000);
```

---

## 예제 앱 실행하기

`example/` 디렉터리에 동작 확인용 예제 앱이 포함되어 있습니다. 실행 전 아래 체크리스트를 완료해야 합니다.

### 체크리스트

#### 1단계: 네이버 개발자 센터에 앱 등록

[네이버 개발자 센터](https://developers.naver.com/apps/#/register)에서 애플리케이션을 등록합니다.

| 항목                     | 입력값                                              |
| ------------------------ | --------------------------------------------------- |
| 사용 API                 | 네이버 로그인                                       |
| iOS 번들 ID              | `naverlogin.example`                                |
| Android 패키지명         | `naverlogin.example`                                |
| Android 서명 인증서 지문 | [SHA-256 지문](#android-실기기-테스트-시-추가-설정) |

등록 완료 후 **Client ID**를 발급받습니다.

#### 2단계: `example/src/App.tsx` 자격증명 입력

파일 상단의 상수를 발급받은 Client ID로 교체합니다.

```typescript
// example/src/App.tsx
const CLIENT_ID = 'YOUR_CLIENT_ID'; // ← 발급받은 Client ID
```

#### 3단계: iOS `Info.plist` 확인 (이미 완료됨)

`example/ios/NaverLoginExample/Info.plist`에 아래 항목이 이미 설정되어 있습니다.

```xml
<!-- URL Scheme: 네이버 앱에서 돌아오는 콜백 수신 -->
<key>CFBundleURLTypes</key>
<array>
  <dict>
    <key>CFBundleURLSchemes</key>
    <array>
      <string>nidlogin.$(PRODUCT_BUNDLE_IDENTIFIER)</string>
    </array>
  </dict>
</array>

<!-- 네이버 앱 설치 여부 확인용 -->
<key>LSApplicationQueriesSchemes</key>
<array>
  <string>naversearchapp</string>
  <string>naversearchthirdlogin</string>
</array>
```

> `CFBundleURLSchemes`가 없으면 네이버 앱에서 보내는 콜백을 받지 못합니다.

#### 4단계: 예제 앱 실행

```sh
# 의존성 설치 (최초 1회)
yarn
cd example/ios && pod install && cd ../..

# 실행
yarn example start   # Metro 번들러 (별도 터미널에서)
yarn example ios     # iOS 시뮬레이터
yarn example android # Android 에뮬레이터 또는 실기기
```

### iOS 실기기 테스트 시 추가 설정

시뮬레이터에는 네이버 앱이 없으므로 인앱 브라우저 로그인으로 진행됩니다. 실기기에서 네이버 앱 연동을 테스트하려면 Xcode에서 올바른 **Team**과 **Provisioning Profile**이 설정되어 있어야 합니다.

### Android 실기기 테스트 시 추가 설정

네이버 개발자 센터에 등록할 **서명 인증서의 SHA-256 지문**을 아래 명령으로 확인합니다.

```sh
# 예제 앱의 디버그 키스토어 지문 확인
keytool -list -v -keystore example/android/app/debug.keystore \
  -alias androiddebugkey -storepass android | grep SHA256:
```

`SHA256:` 뒤의 값(`AA:BB:CC:...` 형식)을 네이버 개발자 센터 애플리케이션의 Android 설정에 등록합니다. 인증서마다 지문이 다르므로 디버그와 릴리스 지문을 모두 등록하세요. Play 앱 서명을 사용하면 업로드 키가 아니라 Play Console에 표시되는 앱 서명 키의 지문을 등록해야 합니다. 0.1.x에서 등록한 SHA-1 해시는 SDK 6에서 사용할 수 없습니다.

---

## @react-native-seoul/naver-login 마이그레이션

### 변경된 사항

| 항목               | 이전 (`@react-native-seoul`) | 이 라이브러리                  |
| ------------------ | ---------------------------- | ------------------------------ |
| 아키텍처           | Old Bridge                   | New Architecture (TurboModule) |
| `getAgreement`     | 지원                         | **미포함** (아래 노트 참고)    |
| 네이버 SDK         | iOS 4.x, Android 5.x         | iOS와 Android 모두 6.0.0       |
| `consumerSecret`   | 필수                         | **제거** (SDK가 PKCE 사용)     |
| iOS URL Scheme     | `serviceUrlSchemeIOS`        | `nidlogin.<번들 ID>`로 고정    |
| `refreshToken`     | 응답에 포함                  | **제거** (SDK가 발급하지 않음) |
| ID Token           | 미지원                       | `openid` scope로 요청          |
| iOS openURL 핸들러 | 네이버 전용 코드             | `RCTLinkingManager` 전달       |

> **`getAgreement` 관련 노트.** deprecated가 **아닙니다** — `GET https://openapi.naver.com/v1/nid/agreement`는 여전히 살아있고 문서화되어 있으며, 상류 패키지도 계속 제공합니다. 이 기능은 네이버 "약관 동의 대행" 프로그램에 등록한 앱만 사용할 수 있는 니치 기능이고, 네이티브 코드를 전혀 거치지 않는 순수 REST 호출입니다. 단순 `fetch`를 라이브러리로 감싸는 이득이 작아 **의도적으로 제외**했습니다 — 필요한 앱은 `getProfile`과 동일한 `Authorization: Bearer <accessToken>` 헤더로 보유한 API 클라이언트에서 엔드포인트를 직접 호출하면 됩니다. 이전 버전 표에서 이를 "deprecated"로 표기했으나, 이는 출처 없는 잘못된 서술이었습니다.

### 변경되지 않은 사항

- `logout()`, `deleteToken()`, `getProfile()` 시그니처 동일, 인자 없는 `login()` 호출 유지
- `NaverLoginFailureResponse`, `GetProfileResponse`, `NaverProfileData` 타입 동일
- `login()`이 절대 reject하지 않는 계약 동일

---

## 문제 해결

### iOS 빌드 오류: `NidThirdPartyLogin` 모듈 없음

`pod install`을 다시 실행한 뒤 Xcode에서 **File → Packages → Resolve Package Versions**를 실행하세요. `.xcodeproj`가 아닌 `.xcworkspace`를 열어야 합니다.

### iOS 빌드 오류: `ReactCodegen` 생성 파일 없음

`pod install` 이후에도 Xcode가 `ios/build/generated/ios/ReactCodegen` 아래 파일을 찾지 못한다면 `ios/.xcode.env.local`을 확인하세요. React Native는 `.xcode.env`를 읽은 뒤 `.xcode.env.local`을 다시 source하므로, 여기에 오래된 `NODE_BINARY` 절대 경로가 있으면 Codegen script phase가 기대한 Node로 실행되지 않을 수 있습니다. `ios/.xcode.env.local`을 삭제하거나 현재 셸 기준으로 다시 생성하세요.

```sh
cd ios
echo 'export NODE_BINARY="$(command -v node)"' > .xcode.env.local
```

### iOS: 로그인 후 앱으로 돌아오지 않음

1. `Info.plist`에 `nidlogin.<번들 ID>` 스킴이 있고 `AppDelegate`나 scene delegate가 URL을 `RCTLinkingManager`로 전달하는지 확인합니다.
2. 네이버 개발자 센터에 등록한 iOS Bundle ID와 실제 Bundle ID가 일치하는지 확인합니다.
3. `LSApplicationQueriesSchemes`에 `naversearchapp`, `naversearchthirdlogin`이 등록되어 있는지 확인합니다.

### Android 빌드 오류: Kotlin 메타데이터 버전 불일치

`metadata is 2.2.0, expected version is 2.0.0` 오류는 앱이 Kotlin 2.0을 사용한다는 뜻입니다. `kotlinVersion`을 2.1 이상으로 올리세요.

### Android: `login()`이 즉시 `isSuccess: false` 반환

현재 Activity가 없는 상태(백그라운드)에서 호출된 경우입니다. 사용자 인터랙션에서만 `login()`을 호출하세요.

### `deleteToken()` 실패

네트워크 오류이거나 이미 만료된 토큰입니다. 서버 무효화 실패와 무관하게 로컬에서 로그아웃 처리하려면 `logout()`을 사용하세요.

---

## 라이선스

MIT © [Dongmin Yu](https://github.com/AndrewDongminYoo)
