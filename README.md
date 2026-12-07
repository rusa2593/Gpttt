# ChatGPT Web — Android starter

This is an unofficial Android WebView wrapper for https://chatgpt.com/. It is not an OpenAI-made app.

## Build APK in Android Studio
1. Install Android Studio and Android SDK.
2. Open this folder, allow Gradle sync.
3. Choose Build > Build APK(s).
4. APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Build APK without installing Android Studio locally (GitHub Actions)
1. Create/sign in to a GitHub account and create a new **private** repository.
2. Upload the contents of this folder to the repository (including `.github/workflows/android-apk.yml`).
3. Open the repository's **Actions** tab and run **Build Android APK** (or push to `main`).
4. When the run succeeds, open it and download the artifact named `chatgpt-web-debug-apk`. Extract the ZIP to get `app-debug.apk`.
5. Transfer APK to your phone, tap it, and allow installation from that source if Android asks.

## Important limitations
- This project is an unofficial web wrapper, not a native ChatGPT client and not an OpenAI app.
- ChatGPT login can be blocked in embedded WebViews. If so, the app may not support signing in or all website features; use the official ChatGPT Android app or Chrome.
- This environment has no Android SDK or Gradle installed, so the APK has not been compiled or device-tested here. The workflow provides a cloud build path; it does not mean an APK is already built.
- Do not share your GitHub repository publicly if you later add secrets or private information. This project currently needs no API key.
