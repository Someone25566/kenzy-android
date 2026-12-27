# Kenzy — Android app

The phone app for [Kenzy](https://9cx1.pythonanywhere.com/), a tracker for a Coptic Orthodox daily
life: prayers, fasting and liturgies, with points and achievements, the Bible and the Agpeya
readable offline, and push notifications from the father of confession.

The app is a native shell around the same account as the web app: the web app opens first, and
native screens take over where the browser cannot do the job.

## What is native here

- **The web app as the base.** `MainActivity` opens the live site in a WebView, so the app and the
  site are never out of step. Everything the web app can do works in the app.
- **Push notifications.** `KenzyMessagingService` receives Firebase Cloud Messaging pushes, shown
  with a notification channel and a small icon of their own — they arrive with the app closed.
- **A WorkManager fallback** for phones where push delivery is delayed or blocked.
- **Battery-optimisation prompt.** Android pauses background work on some phones until the user
  exempts the app; the app asks once, explains why, and opens the right settings screen.
- **Offline screens.** `Offline.kt` / `OfflineActivity` / `offline.html` keep the app usable with
  no connection, instead of the browser's error page.
- **Swipe navigation** between sections (`SwipePager`, with its direction logic unit-tested), and
  highlight sheets for verses, stored on the device.
- **The Bible and the Agpeya bundled.** `assets/bible` carries the text in Arabic, English (KJV)
  and the other bundled languages, plus `agpeya.json`, so reading works with no connection.

## Building it

Two things are deliberately absent from this repository, and a build will not run without them:

1. **`google-services.json`.** The project applies the `com.google.gms.google-services` plugin, so
   Gradle needs your own Firebase Android config for `com.kenzy.kenzy` in `app/`. Without it the
   build stops at configuration time. Create a Firebase project, add an Android app with that
   package name, and drop the file in `app/`.
2. **The signing key.** `app/build.gradle.kts` points `storeFile` at `/tmp/keystore.p12` and reads
   the passwords from `KENZY_STORE_PASSWORD` and `KENZY_KEY_PASSWORD`. Point `storeFile` at your
   own key and export those two variables. See `SIGNING.md`. Without them the release variant is
   unsigned.

Then:

```
./gradlew assembleRelease
```

Toolchain as configured: Android Gradle Plugin and Kotlin from `gradle/libs.versions.toml`,
compileSdk 36, minSdk 24, JDK 17.

The `versionName` and `versionCode` in `app/build.gradle.kts` are still `1.0` / `1`; the builds
shipped during development were not bumped. The APK attached to the
[latest release](../../releases/latest) is the newest build of this tree.

## Where the code is

```
app/src/main/java/com/kenzy/kenzy/
  MainActivity.kt          the WebView host and the app's own navigation
  KenzyMessagingService.kt Firebase Cloud Messaging receiver
  Push.kt                  token registration and the WorkManager fallback
  Offline.kt, OfflineActivity.kt, OfflineDialogView.kt   no-connection handling
  SwipePager.kt            swipe between sections
  HighlightSheet.kt, HighlightStore.kt   verse highlights kept on the device
  BibleActivity.kt, AgpeyaActivity.kt, Data.kt   the bundled reading screens
  Theme.kt, Anim.kt, Ui.kt small UI helpers
```

## Tests

`app/src/test` holds unit tests for swipe direction and a screenshot test harness;
`app/src/androidTest` holds the instrumented example test.

## Licence

No licence file is included: the code is published for reading and for building, and all rights
stay with the author. If you want to reuse it, ask.

---

Built by [Youssef Sameh Salah](https://youssefsalah.pythonanywhere.com/) in Cairo.
