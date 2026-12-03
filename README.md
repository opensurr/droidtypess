# DroidType

DroidType is a customizable Android keyboard (Input Method Editor / IME). It uses a familiar, compact QWERTY layout inspired by the keyboard layout in the supplied reference image.

## What's in this version

- A real Android IME with a compact icon toolbar, number row, QWERTY letter rows, shift, backspace, comma, period, language spacebar, and editor-aware enter key.
- Offline English word suggestions. The suggestion strip appears while a word is being typed; password fields suppress suggestions.
- Seven keyboard themes: Classic, Midnight, Ocean, Lilac, Mint, Rose, and Sand.
- Custom keyboard background photo, background blur on Android 12+, and key transparency controls.
- Keycap styles: Soft, Square, Outline, and Pill.
- Adjustable key roundness, key height, spacing, text size, keyboard width, and left / center / right alignment.
- Pop, Bounce, Confetti, and no-animation modes.
- Key sounds, several built-in sound styles, optional imported audio, haptics, and adjustable haptic duration.
- Emoji toggle, clipboard paste shortcut, and a shortcut to switch to the next installed keyboard.
- Remix Icons are included by the GitHub build workflow. Fallback glyphs are used if the font is absent in a local build.
- Your supplied app icon and banner assets are preserved in the project.

**Removed in this build:** there is no in-keyboard Image or GIF sending feature and no media picker activity. The Appearance screen can still select a photo strictly as the keyboard's own background.

## Build on GitHub

1. Create or open a GitHub repository and upload the contents of this folder (the contents of `droidtype/`, not the ZIP file itself).
2. Commit the project to `main` or `master`.
3. Open **Actions → Build DroidType APK**.
4. Click **Run workflow**. Keep the release tag as `android` to update the existing `android` release.
5. When the run completes, download `droidtype-apk` from the run's **Artifacts** section. The same workflow also attaches `droidtype.apk` to the selected GitHub Release.

The workflow builds with Java 17, Gradle 8.9, Android SDK 35, and the pinned `remixicon@4.6.0` package. A push to `main` or `master` builds and uploads an Actions artifact. A manual workflow run also publishes the APK to the selected GitHub Release tag.

## Local build

Install JDK 17, Android SDK platform 35, Android build-tools 35.0.0, Node.js, npm, and unzip. Then run:

```bash
npm install --no-save --no-package-lock remixicon@4.6.0
mkdir -p app/src/main/assets/fonts
cp node_modules/remixicon/fonts/remixicon.ttf app/src/main/assets/fonts/remixicon.ttf
python3 scripts/build_remix_map.py node_modules/remixicon/fonts/remixicon.css app/src/main/assets/fonts/remixicon-map.txt
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Enable the keyboard

1. Install and open DroidType.
2. Tap **Enable keyboard** and enable DroidType in Android's keyboard settings.
3. Return to DroidType and tap **Choose DroidType**.
4. Select DroidType in the keyboard picker.

## Privacy and Android limitations

- The app does not request Internet permission and does not upload typed text.
- Word suggestions are generated locally from a compact built-in English word list; this is not a cloud prediction model.
- Background and sound files are selected using Android's system document picker and their URIs are stored locally.
- Android keeps ordinary third-party IME keyboards docked to the bottom of the screen. DroidType supports left, center, and right alignment and adjustable width, but it cannot freely float over other apps.
- Background blur uses Android's render effect on Android 12 and newer. Older Android versions display the selected background without the system blur effect.

## Sound libraries

The Sound section links to Kenney, OpenGameArt, and a CC0-filtered Freesound search. Check the license of each individual download before reusing or redistributing it.
