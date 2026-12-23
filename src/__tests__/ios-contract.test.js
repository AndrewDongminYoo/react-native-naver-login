const { describe, expect, it } = require('@jest/globals');
const { readFileSync } = require('node:fs');
const path = require('node:path');

const bridgeSource = readFileSync(
  path.join(__dirname, '../../ios/NaverLoginBridge.swift'),
  'utf8'
);
const moduleSource = readFileSync(
  path.join(__dirname, '../../ios/NaverLogin.mm'),
  'utf8'
);

describe('iOS native promise contract', () => {
  it('keeps login failures as resolved results', () => {
    const login = moduleSource.slice(
      moduleSource.indexOf('- (void)login:'),
      moduleSource.indexOf('- (void)logout:')
    );
    expect(login).toContain('resolve(result);');
    expect(login).not.toContain('reject(@');
    expect(bridgeSource).toContain(
      'Self.failure(message: "A login request is already in progress.")'
    );
  });
});
