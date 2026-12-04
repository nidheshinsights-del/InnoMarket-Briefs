import {
  useCallback,
  useEffect,
  useState,
  type ReactNode,
} from 'react';

import {
  isAuthenticated,
  signIn,
  signOut,
} from './authService';

import {
  AuthContext,
  AUTH_SESSION_EXPIRED_EVENT,
} from './AuthContext';

interface AuthProviderProps {
  children: ReactNode;
}

export function AuthProvider({
  children,
}: AuthProviderProps) {
  const [
    authenticated,
    setAuthenticated,
  ] = useState(false);

  const [
    loading,
    setLoading,
  ] = useState(true);

  const refreshAuth =
    useCallback(
      async () => {
        try {
          const valid =
            await isAuthenticated();

          setAuthenticated(valid);
        } catch {
          setAuthenticated(false);
        }
      },
      [],
    );

  /*
   * Restore the Cognito session when
   * the application starts.
   */
  useEffect(() => {
    let cancelled = false;

    async function restoreSession() {
      try {
        const valid =
          await isAuthenticated();

        if (!cancelled) {
          setAuthenticated(valid);
        }
      } catch {
        if (!cancelled) {
          setAuthenticated(false);
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    restoreSession();

    return () => {
      cancelled = true;
    };
  }, []);

  /*
   * Listen for authentication expiry
   * events emitted by the API layer.
   *
   * This allows:
   *
   * API → 401 → client.ts
   *     → auth event
   *     → authenticated = false
   *     → Login screen
   */
  useEffect(() => {
    function handleSessionExpired() {
      setAuthenticated(false);
      setLoading(false);
    }

    window.addEventListener(
      AUTH_SESSION_EXPIRED_EVENT,
      handleSessionExpired,
    );

    return () => {
      window.removeEventListener(
        AUTH_SESSION_EXPIRED_EVENT,
        handleSessionExpired,
      );
    };
  }, []);

  const login =
    useCallback(
      async (
        email: string,
        password: string,
      ) => {
        await signIn(
          email,
          password,
        );

        const valid =
          await isAuthenticated();

        if (!valid) {
          throw new Error(
            'Authentication session could not be established.',
          );
        }

        setAuthenticated(true);
      },
      [],
    );

  const logout =
    useCallback(() => {
      signOut();
      setAuthenticated(false);
    }, []);

  return (
    <AuthContext.Provider
      value={{
        authenticated,
        loading,
        refreshAuth,
        login,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
