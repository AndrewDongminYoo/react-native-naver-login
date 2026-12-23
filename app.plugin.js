const { withInfoPlist } = require('expo/config-plugins');

// The Naver SDK derives its callback scheme from the bundle identifier and does
// not accept another one. Xcode expands the variable for each build target.
const CALLBACK_SCHEME = 'nidlogin.$(PRODUCT_BUNDLE_IDENTIFIER)';
const NAVER_APP_SCHEMES = ['naversearchapp', 'naversearchthirdlogin'];

function addNaverLoginToInfoPlist(infoPlist) {
  const urlTypes = infoPlist.CFBundleURLTypes ?? [];
  const isRegistered = urlTypes.some((type) =>
    type.CFBundleURLSchemes?.includes(CALLBACK_SCHEME)
  );
  const queriesSchemes = infoPlist.LSApplicationQueriesSchemes ?? [];

  return {
    ...infoPlist,
    CFBundleURLTypes: isRegistered
      ? urlTypes
      : [...urlTypes, { CFBundleURLSchemes: [CALLBACK_SCHEME] }],
    LSApplicationQueriesSchemes: [
      ...new Set([...queriesSchemes, ...NAVER_APP_SCHEMES]),
    ],
  };
}

// Android needs no step here: the SDK manifest declares its own activities and
// queries, and the callback host comes from the application ID.
module.exports = (config) =>
  withInfoPlist(config, (infoPlistConfig) => {
    infoPlistConfig.modResults = addNaverLoginToInfoPlist(
      infoPlistConfig.modResults
    );
    return infoPlistConfig;
  });
