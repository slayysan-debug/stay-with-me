# Notes

Not compiled yet: build with `./gradlew assembleDebug testDebugUnitTest` (Android SDK 35).

- Package is now `com.dynamicisland.app`, so it installs as a new app. Remove the old one and grant permissions again.
- In-app updater, GitHub links, promo video, docs and CI workflow removed.
- Russian language and Russian-language notification/payment/navigation keywords removed.
- Deleted device tests (`androidTest`) and the unit tests that depended on removed Russian text or the updater.
