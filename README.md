# DOX TYPE — Android Auto Typer

Android app that progressively types text into the currently focused editable field using an explicitly enabled Android Accessibility Service.

## Build APK

Every push to `main` starts the GitHub Actions workflow **Build DOX TYPE APK**. You can also start it manually from **Actions → Build DOX TYPE APK → Run workflow**.

When the run succeeds, open it and download the `dox-type-debug-apk` artifact. Extract and install `app-debug.apk` on your Android device.

## Use

1. Install and open DOX TYPE.
2. Tap **ВКЛЮЧИТЬ ДОСТУП** and explicitly enable the DOX TYPE accessibility service in Android settings.
3. Return to DOX TYPE, enter the text, and set the character delay.
4. Tap **СОХРАНИТЬ И ПЕРЕЙТИ В TELEGRAM**.
5. In Telegram, focus the message field. The app types the text progressively.
6. Return to DOX TYPE and tap **ПАУЗА / ОСТАНОВИТЬ** to stop.

The service only types the text entered by the user into the focused editable field. It does not send messages automatically. Accessibility access is powerful; enable it only if you understand and accept the permission.

## Requirements

- Android 6.0 (API 23) or newer
- Internet connection for the first GitHub Actions build
