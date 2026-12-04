import {
  createContext,
  useContext,
} from 'react';

export const AUTH_SESSION_EXPIRED_EVENT =
  'innomarket:auth-session-expired';

export interface AuthContextValue {
  authenticated: boolean;
  loading: boolean;
  refreshAuth: () => Promise<void>;
  login: (
    email: string,
    password: string,
  ) => Promise<void>;
  logout: () => void;
}

export const AuthContext =
  createContext<
    AuthContextValue | undefined
  >(undefined);

export function useAuth():
  AuthContextValue {
  const context =
    useContext(AuthContext);

  if (!context) {
    throw new Error(
      'useAuth must be used inside AuthProvider',
    );
  }

  return context;
}

/*
 * Called by the API layer when the backend
 * rejects the authentication session.
 */
export function notifyAuthSessionExpired(): void {
  window.dispatchEvent(
    new Event(
      AUTH_SESSION_EXPIRED_EVENT,
    ),
  );
}
