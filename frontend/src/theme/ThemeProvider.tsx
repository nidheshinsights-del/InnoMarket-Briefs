import {
  useEffect,
  type ReactNode,
} from 'react';

import {
  ThemeContext,
  type Theme,
} from './ThemeContext';

const STORAGE_KEY =
  'innomarket-theme';

export function ThemeProvider({
  children,
}: {
  children: ReactNode;
}) {
  const theme: Theme = 'dark';

  useEffect(() => {
    const root =
      document.documentElement;

    root.classList.add('dark');

    localStorage.setItem(
      STORAGE_KEY,
      'dark',
    );
  }, []);

  const noop = () => {};

  return (
    <ThemeContext.Provider
      value={{
        theme,
        setTheme: noop,
        toggleTheme: noop,
      }}
    >
      {children}
    </ThemeContext.Provider>
  );
}
