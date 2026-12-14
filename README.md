# Street Legends

A mobile-first offline 3D driving prototype built with Three.js and Capacitor.

## First build
- Procedural city grid with roads, buildings, trees and street lights.
- Arcade-style third-person car handling.
- Touchscreen and keyboard controls.
- Free drive and a five-checkpoint route.
- Low, medium and high graphics settings.
- GitHub Actions workflow that builds a debug Android APK.

## Android 15
The Android target uses Capacitor 7 / Android API 35 tooling. The workflow uploads a debug APK for direct device testing. It is not a Play Store release build.

## Local development
```sh
npm install
npm run dev
```

## Android APK
```sh
npm install
npm run build
npx cap add android
npx cap sync android
cd android && ./gradlew assembleDebug
```

The first game version is offline and does not need a server or paid services.

## Browser install
Open the Render site in Chrome on Android, use the browser menu, and choose Install app or Add to Home screen. After the first full load, same-origin assets are cached for offline relaunch.