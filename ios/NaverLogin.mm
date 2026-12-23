#import "NaverLogin.h"

// The generated Swift header is a framework header under use_frameworks! and a
// plain header when pods build as static libraries.
#if __has_include(<NaverLogin/NaverLogin-Swift.h>)
#import <NaverLogin/NaverLogin-Swift.h>
#else
#import "NaverLogin-Swift.h"
#endif

@implementation NaverLogin

// -------------------------------------------------------------------------
// TurboModule boilerplate
// -------------------------------------------------------------------------

- (std::shared_ptr<facebook::react::TurboModule>)getTurboModule:
    (const facebook::react::ObjCTurboModule::InitParams &)params
{
    return std::make_shared<facebook::react::NativeNaverLoginSpecJSI>(params);
}

+ (NSString *)moduleName
{
    return @"NaverLogin";
}

// -------------------------------------------------------------------------
// SDK calls — the Naver SDK is Swift-only, so NaverLoginBridge.swift owns them
// -------------------------------------------------------------------------

- (void)initialize:(JS::NativeNaverLogin::NaverLoginInitParams &)params
{
    auto disableApp = params.disableNaverAppAuthIOS();
    [NaverLoginBridge.shared initializeWithClientId:params.consumerKey() ?: @""
                                            appName:params.appName() ?: @""
                                    disableNaverApp:disableApp.has_value() && disableApp.value()];
}

- (void)login:(NSArray *)scopes
        nonce:(NSString *_Nullable)nonce
      resolve:(RCTPromiseResolveBlock)resolve
       reject:(RCTPromiseRejectBlock)reject
{
    [NaverLoginBridge.shared loginWithScopes:scopes
                                       nonce:nonce
                                  completion:^(NSDictionary<NSString *, id> *result) {
        resolve(result);
    }];
}

- (void)logout:(RCTPromiseResolveBlock)resolve reject:(RCTPromiseRejectBlock)reject
{
    [NaverLoginBridge.shared logoutWithCompletion:^(NSString *_Nullable message) {
        if (message) {
            reject(@"LOGOUT_FAILED", message, nil);
        } else {
            resolve(nil);
        }
    }];
}

- (void)deleteToken:(RCTPromiseResolveBlock)resolve reject:(RCTPromiseRejectBlock)reject
{
    [NaverLoginBridge.shared deleteTokenWithCompletion:^(NSString *_Nullable message) {
        if (message) {
            reject(@"DELETE_TOKEN_FAILED", message, nil);
        } else {
            resolve(nil);
        }
    }];
}

// -------------------------------------------------------------------------
// getProfile
// -------------------------------------------------------------------------

- (void)getProfile:(NSString *)accessToken
           resolve:(RCTPromiseResolveBlock)resolve
            reject:(RCTPromiseRejectBlock)reject
{
    NSURL *url = [NSURL URLWithString:@"https://openapi.naver.com/v1/nid/me"];
    NSMutableURLRequest *req = [NSMutableURLRequest requestWithURL:url];
    [req setValue:[NSString stringWithFormat:@"Bearer %@", accessToken]
       forHTTPHeaderField:@"Authorization"];

    [[[NSURLSession sharedSession]
      dataTaskWithRequest:req
      completionHandler:^(NSData *data, NSURLResponse *response, NSError *error) {
        if (error) {
            reject(@"PROFILE_ERROR", error.localizedDescription, error);
            return;
        }
        if (!data) {
            reject(@"PROFILE_ERROR", @"Empty response body", nil);
            return;
        }
        NSHTTPURLResponse *http = (NSHTTPURLResponse *)response;
        if (http.statusCode < 200 || http.statusCode >= 300) {
            reject(@"PROFILE_HTTP_ERROR",
                   [NSString stringWithFormat:@"HTTP %ld", (long)http.statusCode],
                   nil);
            return;
        }
        NSError *parseError = nil;
        id json = [NSJSONSerialization JSONObjectWithData:data
                                                  options:0
                                                    error:&parseError];
        if (parseError || ![json isKindOfClass:[NSDictionary class]]) {
            reject(@"PARSE_ERROR",
                   parseError ? parseError.localizedDescription : @"Unexpected response format",
                   parseError);
            return;
        }
        resolve(json);
    }] resume];
}

@end
