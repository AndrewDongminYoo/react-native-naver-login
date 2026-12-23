import NativeNaverLogin from './NativeNaverLogin';
import type {
  GetProfileResponse,
  NaverLoginInitParams,
  NaverLoginOptions,
  NaverLoginResponse,
} from './NativeNaverLogin';

const DEFAULT_SCOPES = ['profile'];

const NaverLogin = {
  initialize(params: NaverLoginInitParams): void {
    NativeNaverLogin.initialize(params);
  },

  login(options: NaverLoginOptions = {}): Promise<NaverLoginResponse> {
    const { nonce, scopes } = options;
    return NativeNaverLogin.login(
      scopes?.length ? [...scopes] : DEFAULT_SCOPES,
      nonce ?? null
    ) as Promise<NaverLoginResponse>;
  },

  logout(): Promise<void> {
    return NativeNaverLogin.logout();
  },

  deleteToken(): Promise<void> {
    return NativeNaverLogin.deleteToken();
  },

  getProfile(accessToken: string): Promise<GetProfileResponse> {
    return NativeNaverLogin.getProfile(
      accessToken
    ) as Promise<GetProfileResponse>;
  },
};

export default NaverLogin;
