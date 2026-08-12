import axios, { type AxiosInstance, type AxiosError, type InternalAxiosRequestConfig } from 'axios';
import { toast } from 'sonner';
import { API_CONFIG } from '@/config/api';
import { tokenStorage } from './auth';
import { triggerGlobalError } from '@/components/ui/GlobalErrorOverlay';

interface RetryableRequest extends InternalAxiosRequestConfig {
  _retry?: boolean;
}

const api: AxiosInstance = axios.create({
  baseURL: API_CONFIG.baseURL,
  timeout: API_CONFIG.timeout,
  headers: {
    'Content-Type': 'application/json',
  },
  withCredentials: true,
});

// Toast / Snackbar Helpers
export const showSuccessToast = (message: string) => {
  toast.success(message);
};

export const showErrorToast = (message: string) => {
  toast.error(message);
};

export const showLoadingToast = (message: string) => {
  return toast.loading(message);
};

export const dismissToast = (id?: string | number) => {
  toast.dismiss(id);
};

// Request interceptor - add auth token
api.interceptors.request.use(
  (config) => {
    const token = tokenStorage.getAccessToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response interceptor - handle token refresh and full-screen error overlays
api.interceptors.response.use(
  (response) => {
    return response;
  },
  async (error: AxiosError<{ message?: string; error?: string }>) => {
    const originalRequest = error.config as RetryableRequest | undefined;
    const status = error.response?.status;
    const serverMessage = error.response?.data?.message || error.response?.data?.error || error.message;

    // 1. If 401 and not already retrying, try to refresh token
    if (status === 401 && originalRequest && !originalRequest._retry) {
      originalRequest._retry = true;

      try {
        const refreshToken = tokenStorage.getRefreshToken();
        if (refreshToken) {
          const refreshRes = await axios.post(
            `${API_CONFIG.baseURL}/auth/refresh`,
            { refreshToken }
          );

          const { accessToken, refreshToken: newRefreshToken } = refreshRes.data;
          tokenStorage.setTokens(accessToken, newRefreshToken || refreshToken);

          if (originalRequest.headers) {
            originalRequest.headers.Authorization = `Bearer ${accessToken}`;
          }

          return api(originalRequest);
        }
      } catch {
        tokenStorage.clearTokens();
        toast.error('Session expired. Please sign in again.');
        window.location.href = '/login';
        return Promise.reject(error);
      }
    }

    // 2. Full-screen overlay only for critical 500+ server errors or total connection failure
    const isExplicitFullScreen = originalRequest?.headers?.['X-Full-Screen-Error'] === 'true';

    if (!error.response) {
      triggerGlobalError({
        statusCode: 'Network Error',
        title: 'Connection Failed',
        message: 'Unable to reach the backend server. Please check your network connection or server status.',
      });
    } else if (status && status >= 500) {
      triggerGlobalError({
        statusCode: status,
        title: `${status} - Server Error`,
        message: serverMessage || 'The server encountered an unexpected error while processing your request.',
      });
    } else if (isExplicitFullScreen && status === 404) {
      triggerGlobalError({
        statusCode: 404,
        title: '404 - Resource Not Found',
        message: serverMessage || 'The requested resource could not be found.',
      });
    } else if (status === 403) {
      toast.error(`Access Denied (403): ${serverMessage}`);
    } else if (status === 404 || status === 405) {
      console.warn(`[API ${status}] ${originalRequest?.url}:`, serverMessage);
    } else if (serverMessage && status !== 401) {
      toast.error(serverMessage);
    }

    return Promise.reject(error);
  }
);

export default api;

// Helper types
export interface ApiResponse<T> {
  data: T;
  message?: string;
}

export interface PaginatedResponse<T> {
  data: T[];
  total: number;
  page: number;
  limit: number;
  totalPages: number;
}

export interface ApiError {
  message: string;
  statusCode: number;
  error?: string;
}
