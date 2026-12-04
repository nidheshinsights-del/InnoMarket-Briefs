import type {
  CapacitorConfig,
} from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.innomarket.briefings',
  appName: 'InnoMarket Briefs',
  webDir: 'dist',
  server: {
    androidScheme: 'https',
  },
};

export default config;