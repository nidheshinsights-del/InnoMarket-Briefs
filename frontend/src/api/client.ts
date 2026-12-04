import { Capacitor } from '@capacitor/core';

import {
  getAccessToken,
  signOut,
} from '../auth/authService';

import {
  notifyAuthSessionExpired,
} from '../auth/AuthContext';

/*
 * Empty VITE_API_BASE_URL in web dev means same-origin requests
 * (proxied to VITE_API_PROXY_TARGET via Vite).
 * In native Capacitor, fall back to localhost:8080 if unset.
 */
function resolveApiBaseUrl(): string {
  const configured = String(
    import.meta.env.VITE_API_BASE_URL ?? '',
  ).trim().replace(/\/$/, '');

  if (configured) {
    return configured;
  }

  if (Capacitor.isNativePlatform()) {
    return 'http://localhost:8080';
  }

  return '';
}

const API_BASE_URL = resolveApiBaseUrl();

export class ApiError extends Error {
  status: number;

  constructor(
    status: number,
    message: string,
  ) {
    super(message);

    this.name = 'ApiError';
    this.status = status;
  }
}

export async function apiRequest<T>(
  path: string,
  options: RequestInit = {},
): Promise<T> {
  let token: string;

  try {
    token =
      await getAccessToken();
  } catch {
    /*
     * The Cognito session is no longer
     * available locally.
     *
     * Clear the Cognito session and
     * notify React so the application
     * immediately returns to Login.
     */
    signOut();
    notifyAuthSessionExpired();

    throw new ApiError(
      401,
      'Authentication session is invalid.',
    );
  }

  const headers =
    new Headers(options.headers);

  /*
   * Only set JSON content type when the
   * request actually has a body or when
   * the caller explicitly provided it.
   */
  if (
    options.body !== undefined &&
    !(
      options.body instanceof FormData
    ) &&
    !headers.has('Content-Type')
  ) {
    headers.set(
      'Content-Type',
      'application/json',
    );
  }

  headers.set(
    'Authorization',
    `Bearer ${token}`,
  );

  const response = await fetch(
    `${API_BASE_URL}${path}`,
    {
      ...options,
      headers,
    },
  );

  if (!response.ok) {
    let message =
      `Request failed with status ${response.status}`;

    try {
      const errorBody =
        await response.json();

      if (
        errorBody &&
        typeof errorBody.message ===
          'string'
      ) {
        message =
          errorBody.message;
      }
    } catch {
      /*
       * The response may not contain
       * JSON. Keep the default message.
       */
    }

    /*
     * A 401 means the backend rejected
     * the authentication credentials.
     *
     * Clear the local Cognito session
     * and notify AuthContext.
     */
    if (
      response.status === 401
    ) {
      signOut();
      notifyAuthSessionExpired();
    }

    throw new ApiError(
      response.status,
      message,
    );
  }

  /*
   * 204 No Content does not contain
   * a JSON response body.
   */
  if (response.status === 204) {
    return undefined as T;
  }

  /*
   * Some successful endpoints may
   * return an empty body. Avoid throwing
   * a JSON parsing error in that case.
   */
  const text =
    await response.text();

  if (!text) {
    return undefined as T;
  }

  return JSON.parse(text) as T;
}