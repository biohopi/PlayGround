import type { CapacitorConfig } from '@capacitor/cli';
const config: CapacitorConfig = {
  appId: 'com.streetlegends.mobile',
  appName: 'Street Legends',
  webDir: 'dist',
  server: { androidScheme: 'https' },
  android: { backgroundColor: '#101820' }
};
export default config;