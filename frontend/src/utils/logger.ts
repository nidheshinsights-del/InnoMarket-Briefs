/*
 * Application logger.
 *
 * Console output is disabled in production builds so internal
 * error details are never exposed to end users.
 */
export function logError(
  message: string,
  error: unknown,
): void {
  if (import.meta.env.DEV) {
    console.error(
      message,
      error,
    );
  }
}
