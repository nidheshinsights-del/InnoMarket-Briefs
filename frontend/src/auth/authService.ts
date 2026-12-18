import {
  AuthenticationDetails,
  CognitoUser,
  CognitoUserAttribute,
  CognitoUserPool,
  type CognitoUserSession,
} from 'amazon-cognito-identity-js';

let cachedUserPool: CognitoUserPool | null =
  null;

/*
 * Create the Cognito user pool lazily so a
 * missing configuration surfaces as a
 * handled error instead of throwing while
 * this module is imported (which would
 * white-screen the app before React renders).
 */
function getUserPool(): CognitoUserPool {
  if (cachedUserPool) {
    return cachedUserPool;
  }

  const userPoolId =
    import.meta.env.VITE_COGNITO_USER_POOL_ID;

  const clientId =
    import.meta.env.VITE_COGNITO_CLIENT_ID;

  if (!userPoolId || !clientId) {
    throw new Error(
      'Cognito environment variables are missing.',
    );
  }

  cachedUserPool = new CognitoUserPool({
    UserPoolId: userPoolId,
    ClientId: clientId,
  });

  return cachedUserPool;
}

export function signIn(
  email: string,
  password: string,
): Promise<CognitoUser> {
  return new Promise(
    (resolve, reject) => {
      const user =
        new CognitoUser({
          Username: email,
          Pool: getUserPool(),
        });

      const authenticationDetails =
        new AuthenticationDetails({
          Username: email,
          Password: password,
        });

      user.authenticateUser(
        authenticationDetails,
        {
          onSuccess: () => {
            resolve(user);
          },

          onFailure: (error) => {
            reject(error);
          },

          newPasswordRequired: () => {
            reject(
              new Error(
                'Cognito requires a new password.',
              ),
            );
          },

          mfaRequired: () => {
            reject(
              new Error(
                'Multi-factor authentication is required.',
              ),
            );
          },
        },
      );
    },
  );
}

export function signUp(
  email: string,
  password: string,
  firstName?: string,
  lastName?: string,
): Promise<void> {
  return new Promise(
    (resolve, reject) => {
      const attributes = [
        new CognitoUserAttribute({
          Name: 'email',
          Value: email,
        }),
      ];

      const cleanFirst = firstName?.trim();
      const cleanLast = lastName?.trim();

      if (cleanFirst) {
        attributes.push(
          new CognitoUserAttribute({
            Name: 'given_name',
            Value: cleanFirst,
          }),
        );
      }

      if (cleanLast) {
        attributes.push(
          new CognitoUserAttribute({
            Name: 'family_name',
            Value: cleanLast,
          }),
        );
      }

      const displayName = [cleanFirst, cleanLast].filter(Boolean).join(' ');
      if (displayName) {
        attributes.push(
          new CognitoUserAttribute({
            Name: 'name',
            Value: displayName,
          }),
        );
      }

      getUserPool().signUp(
        email,
        password,
        attributes,
        [],
        (error) => {
          if (error) {
            reject(error);
            return;
          }

          resolve();
        },
      );
    },
  );
}

export function confirmSignUp(
  email: string,
  code: string,
): Promise<void> {
  return new Promise((resolve, reject) => {
    const user = new CognitoUser({
      Username: email,
      Pool: getUserPool(),
    });

    user.confirmRegistration(code, true, (error) => {
      if (error) {
        reject(error);
        return;
      }
      resolve();
    });
  });
}

export function resendConfirmationCode(
  email: string,
): Promise<void> {
  return new Promise((resolve, reject) => {
    const user = new CognitoUser({
      Username: email,
      Pool: getUserPool(),
    });

    user.resendConfirmationCode((error) => {
      if (error) {
        reject(error);
        return;
      }
      resolve();
    });
  });
}

export function requestPasswordReset(
  email: string,
): Promise<void> {
  return new Promise((resolve, reject) => {
    const user = new CognitoUser({
      Username: email,
      Pool: getUserPool(),
    });

    user.forgotPassword({
      onSuccess: () => {
        resolve();
      },

      onFailure: (error) => {
        reject(error);
      },
    });
  });
}

export function confirmPasswordReset(
  email: string,
  code: string,
  newPassword: string,
): Promise<void> {
  return new Promise((resolve, reject) => {
    const user = new CognitoUser({
      Username: email,
      Pool: getUserPool(),
    });

    user.confirmPassword(code, newPassword, {
      onSuccess: () => {
        resolve();
      },

      onFailure: (error) => {
        reject(error);
      },
    });
  });
}

export function getCurrentUser():
  | CognitoUser
  | null {
  return getUserPool().getCurrentUser();
}

export function getCognitoSub():
  Promise<string> {
  return new Promise(
    (resolve, reject) => {
      const user =
        getUserPool().getCurrentUser();

      if (!user) {
        reject(
          new Error(
            'User is not authenticated.',
          ),
        );
        return;
      }

      user.getSession(
        (
          error: Error | null,
          session: CognitoUserSession | null,
        ) => {
          if (error) {
            reject(error);
            return;
          }

          if (
            !session ||
            !session.isValid()
          ) {
            reject(
              new Error(
                'Authentication session is invalid.',
              ),
            );
            return;
          }

          const sub =
            session
              .getIdToken()
              .payload.sub;

          if (
            typeof sub !== 'string' ||
            !sub
          ) {
            reject(
              new Error(
                'Authenticated user id is unavailable.',
              ),
            );
            return;
          }

          resolve(sub);
        },
      );
    },
  );
}

export function getCurrentSession():
  Promise<CognitoUserSession | null> {
  return new Promise(
    (resolve, reject) => {
      const user =
        getUserPool().getCurrentUser();

      if (!user) {
        resolve(null);
        return;
      }

      user.getSession(
        (
          error: Error | null,
          session: CognitoUserSession | null,
        ) => {
          if (error) {
            reject(error);
            return;
          }

          if (
            !session ||
            !session.isValid()
          ) {
            resolve(null);
            return;
          }

          resolve(session);
        },
      );
    },
  );
}

export async function isAuthenticated():
  Promise<boolean> {
  try {
    const session =
      await getCurrentSession();

    return (
      session !== null &&
      session.isValid()
    );
  } catch {
    return false;
  }
}

export function signOut(): void {
  const user =
    getUserPool().getCurrentUser();

  if (user) {
    user.signOut();
  }
}

export function getAccessToken():
  Promise<string> {
  return new Promise(
    (resolve, reject) => {
      const user =
        getUserPool().getCurrentUser();

      if (!user) {
        reject(
          new Error(
            'User is not authenticated.',
          ),
        );
        return;
      }

      user.getSession(
        (
          error: Error | null,
          session: CognitoUserSession | null,
        ) => {
          if (error) {
            reject(error);
            return;
          }

          if (
            !session ||
            !session.isValid()
          ) {
            reject(
              new Error(
                'Authentication session is invalid.',
              ),
            );
            return;
          }

          resolve(
            session
              .getAccessToken()
              .getJwtToken(),
          );
        },
      );
    },
  );
}

export function changePassword(
  currentPassword: string,
  newPassword: string,
): Promise<void> {
  return new Promise(
    (resolve, reject) => {
      const user =
        getUserPool().getCurrentUser();

      if (!user) {
        reject(
          new Error(
            'User is not authenticated.',
          ),
        );
        return;
      }

      user.getSession(
        (
          error: Error | null,
          session: CognitoUserSession | null,
        ) => {
          if (error) {
            reject(error);
            return;
          }

          if (
            !session ||
            !session.isValid()
          ) {
            reject(
              new Error(
                'Authentication session is invalid.',
              ),
            );
            return;
          }

          user.changePassword(
            currentPassword,
            newPassword,
            (changeError) => {
              if (changeError) {
                reject(changeError);
                return;
              }

              resolve();
            },
          );
        },
      );
    },
  );
}