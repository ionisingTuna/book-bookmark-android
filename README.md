# Book Bookmark

A small, offline Android app for keeping a reading list and remembering your page in each book.

- Add a title and the page you’re on. Leave the page blank (or enter `0`) for a book you haven’t started.
- Tap **Edit** to update the page or rename a book. The most recently edited book appears first.
- Remove books you no longer want to track. The app asks before deleting.

The app uses Android’s built-in views and keeps the list in private app storage. No account, Internet permission, or sync. Uninstalling or clearing app data removes the list.

## Build and run

Open the repository in Android Studio with JDK 17 and Android SDK Platform 35 installed. Run the `app` configuration on an Android 6.0 (API 23) or newer emulator or device.

From the command line with the same SDK and JDK installed:

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

On Windows use `gradlew.bat`. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk` after a successful build.

## Device smoke test

Add a book at page 42, relaunch the app, and verify page 42 is still there. Edit it to page 43, add a second book without a page, and check that it reads “Not started.” Try saving an oversized page number and confirm the editor stays open. Cancel removal, then confirm removal on a second attempt. Check that TalkBack names the Edit button with its book title.
