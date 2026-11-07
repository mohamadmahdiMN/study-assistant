import api from './api';
import { ENDPOINTS } from '@/config/api';

export interface AuthResponse {
  user: {
    id: string;
    email: string;
    name?: string;
    avatarUrl?: string;
  };
  token?: string;
  tokens?: {
    accessToken: string;
    refreshToken: string;
    expiresIn?: number;
  };
}

export interface User {
  id: string;
  email: string;
  name: string;
  avatarUrl?: string;
  avatar_url?: string;
  role: string;
  emailVerified?: boolean;
  email_verified?: boolean;
  plan?: 'free' | 'pro' | 'team';
  billingCycle?: 'monthly' | 'yearly' | null;
  educationLevel?: string;
  subjects?: string[];
  profileCompleted?: boolean;
  profile_completed?: boolean;
  createdAt?: string;
  created_at?: string;
}

export const authService = {
  // Email/Password Auth
  async login(email: string, password: string): Promise<AuthResponse> {
    const response = await api.post(ENDPOINTS.auth.login, { email, password });
    return response.data;
  },

  async register(name: string, email: string, password: string): Promise<AuthResponse> {
    const response = await api.post(ENDPOINTS.auth.register, { name, email, password });
    return response.data;
  },

  async logout(refreshToken: string): Promise<void> {
    await api.post(ENDPOINTS.auth.logout, { refreshToken });
  },

  async refreshToken(refreshToken: string): Promise<{ accessToken: string; refreshToken: string }> {
    const response = await api.post(ENDPOINTS.auth.refresh, { refreshToken });
    return response.data;
  },

  async getCurrentUser(): Promise<User> {
    const response = await api.get(ENDPOINTS.auth.me);
    return response.data;
  },

  // OAuth
  async googleAuth(idToken: string): Promise<AuthResponse> {
    const response = await api.post(ENDPOINTS.auth.google, { idToken });
    return response.data;
  },

  async appleAuth(idToken: string, userData?: { name?: string }): Promise<AuthResponse> {
    const response = await api.post(ENDPOINTS.auth.apple, { idToken, userData });
    return response.data;
  },

  // Password Reset
  async forgotPassword(email: string): Promise<void> {
    await api.post(ENDPOINTS.auth.forgotPassword, { email });
  },

  async resetPassword(token: string, password: string): Promise<void> {
    await api.post(ENDPOINTS.auth.resetPassword, { token, password });
  },

  async changePassword(oldPassword: string, newPassword: string): Promise<void> {
    await api.post(ENDPOINTS.auth.changePassword, { oldPassword, newPassword });
  },

  // Email Verification
  async verifyEmail(token: string): Promise<void> {
    await api.post(ENDPOINTS.auth.verifyEmail, { token });
  },

  async resendVerification(): Promise<void> {
    await api.post(ENDPOINTS.auth.resendVerification);
  },
};

const getCookie = (name: string): string | null => {
  const nameEQ = name + '=';
  const ca = document.cookie.split(';');
  for (let i = 0; i < ca.length; i++) {
    let c = ca[i];
    while (c.charAt(0) === ' ') c = c.substring(1, c.length);
    if (c.indexOf(nameEQ) === 0) return c.substring(nameEQ.length, c.length);
  }
  return null;
};

const setCookie = (name: string, value: string, days = 7) => {
  const expires = new Date(Date.now() + days * 864e5).toUTCString();
  document.cookie = `${name}=${encodeURIComponent(value)}; expires=${expires}; path=/; SameSite=Lax`;
};

const deleteCookie = (name: string) => {
  document.cookie = `${name}=; path=/; expires=Thu, 01 Jan 1970 00:00:00 GMT; SameSite=Lax`;
};

// Token storage helpers - synchronized across localStorage, sessionStorage & Cookies
export const tokenStorage = {
  setTokens(accessToken: string, refreshToken: string) {
    try {
      localStorage.setItem('accessToken', accessToken);
      localStorage.setItem('refreshToken', refreshToken);
    } catch { /* Storage can be unavailable in restricted browser contexts. */ }
    try {
      sessionStorage.setItem('accessToken', accessToken);
      sessionStorage.setItem('refreshToken', refreshToken);
    } catch { /* Storage can be unavailable in restricted browser contexts. */ }
    try {
      setCookie('accessToken', accessToken);
      setCookie('refreshToken', refreshToken);
    } catch { /* Storage can be unavailable in restricted browser contexts. */ }
  },

  getAccessToken(): string | null {
    try {
      const fromLocal = localStorage.getItem('accessToken');
      if (fromLocal) return fromLocal;
    } catch { /* Storage can be unavailable in restricted browser contexts. */ }
    try {
      const fromSession = sessionStorage.getItem('accessToken');
      if (fromSession) return fromSession;
    } catch { /* Storage can be unavailable in restricted browser contexts. */ }
    try {
      const fromCookie = getCookie('accessToken');
      if (fromCookie) return decodeURIComponent(fromCookie);
    } catch { /* Storage can be unavailable in restricted browser contexts. */ }
    return null;
  },

  getRefreshToken(): string | null {
    try {
      const fromLocal = localStorage.getItem('refreshToken');
      if (fromLocal) return fromLocal;
    } catch { /* Storage can be unavailable in restricted browser contexts. */ }
    try {
      const fromSession = sessionStorage.getItem('refreshToken');
      if (fromSession) return fromSession;
    } catch { /* Storage can be unavailable in restricted browser contexts. */ }
    try {
      const fromCookie = getCookie('refreshToken');
      if (fromCookie) return decodeURIComponent(fromCookie);
    } catch { /* Storage can be unavailable in restricted browser contexts. */ }
    return null;
  },

  clearTokens() {
    try {
      localStorage.removeItem('accessToken');
      localStorage.removeItem('refreshToken');
    } catch { /* Storage can be unavailable in restricted browser contexts. */ }
    try {
      sessionStorage.removeItem('accessToken');
      sessionStorage.removeItem('refreshToken');
    } catch { /* Storage can be unavailable in restricted browser contexts. */ }
    try {
      deleteCookie('accessToken');
      deleteCookie('refreshToken');
    } catch { /* Storage can be unavailable in restricted browser contexts. */ }
  },

  hasTokens(): boolean {
    return !!this.getAccessToken();
  },
};
