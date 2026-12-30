# REVO packaging request

Submit through the [F-Droid packaging tracker](https://gitlab.com/fdroid/rfp/-/issues) after the matching source revision is public. Check for an existing request first.

## REVO — offline activity and workout tracker

- Application ID `com.physicaltracker.app`
- Source [dhairyakumar018/REVO](https://github.com/dhairyakumar018/REVO)
- Licence [AGPL-3.0-or-later](../LICENSE) with [third-party notices](../THIRD_PARTY_NOTICES.md)
- Category Sports & Health
- Version 0.2.0, version code 2
- [Store listing](../fastlane/metadata/android/en-US)
- [Privacy](../PRIVACY.md)
- [Issue tracker](https://github.com/dhairyakumar018/REVO/issues)

REVO tracks daily steps, strength workouts and progress locally. The FOSS variant works without an account, a server or internet permission. Health Connect is optional. The catalogue contains exercise text and the app includes licensed muscle paths. Proprietary exercise animations are excluded.

## Source build

Use the public revision corresponding to the release. Use JDK 21, Android SDK 35, build tools 35.0.0, Gradle 8.13 and the app module's foss flavour.

```sh
bash gradlew :app:assembleFossRelease
```

Unsigned output is `app/build/outputs/apk/foss/release/app-foss-release-unsigned.apk`. The debug build has a different application ID, includes diagnostics and must not be supplied as the production build. F-Droid maintainers determine inclusion and signing.
