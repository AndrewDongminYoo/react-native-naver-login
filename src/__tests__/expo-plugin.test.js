// babel-jest declares `jest` itself when it hoists jest.mock in a CommonJS file.
const { describe, expect, it } = require('@jest/globals');

// expo is an optional peer, so it is not installed here.
jest.mock(
  'expo/config-plugins',
  () => ({
    withInfoPlist: (config, action) =>
      action({ ...config, modResults: config.infoPlist }),
  }),
  { virtual: true }
);

const withNaverLogin = require('../../app.plugin');

const apply = (infoPlist) => withNaverLogin({ infoPlist }).modResults;

const CALLBACK_TYPE = {
  CFBundleURLSchemes: ['nidlogin.$(PRODUCT_BUNDLE_IDENTIFIER)'],
};

describe('Expo config plugin', () => {
  it('registers the callback scheme and the Naver app schemes', () => {
    expect(apply({})).toEqual({
      CFBundleURLTypes: [CALLBACK_TYPE],
      LSApplicationQueriesSchemes: ['naversearchapp', 'naversearchthirdlogin'],
    });
  });

  it('keeps the entries that the app already declares', () => {
    const appType = { CFBundleURLSchemes: ['myapp'] };
    const result = apply({
      CFBundleURLTypes: [appType],
      LSApplicationQueriesSchemes: ['kakaolink', 'naversearchapp'],
    });

    expect(result.CFBundleURLTypes).toEqual([appType, CALLBACK_TYPE]);
    expect(result.LSApplicationQueriesSchemes).toEqual([
      'kakaolink',
      'naversearchapp',
      'naversearchthirdlogin',
    ]);
  });

  it('changes nothing on a second run', () => {
    const once = apply({ CFBundleDisplayName: 'App' });
    expect(apply(once)).toEqual(once);
  });
});
