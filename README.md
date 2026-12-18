# Green Portal

News, rosters, standings and fixtures for Panathinaikos, on Android and the web.
One Kotlin Multiplatform project with a Compose Multiplatform interface.

## Download

### Android
[<img src="https://raw.githubusercontent.com/jiangtian616/JHenTai/master/badges/get_it_on_obtainium.png" alt="Get it on Obtainium" height="60">](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.zachvlat.panapp%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fzachvlat%2Fpanapp%22%2C%22author%22%3A%22zachvlat%22%2C%22name%22%3A%22Green%20Portal%22%2C%22preferredApkIndex%22%3A0%2C%22additionalSettings%22%3A%22%7B%5C%22includePrereleases%5C%22%3Atrue%2C%5C%22fallbackToOlderReleases%5C%22%3Atrue%2C%5C%22filterReleaseTitlesByRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22filterReleaseNotesByRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22verifyLatestTag%5C%22%3Afalse%2C%5C%22sortMethodChoice%5C%22%3A%5C%22date%5C%22%2C%5C%22useLatestAssetDateAsReleaseDate%5C%22%3Afalse%2C%5C%22releaseTitleAsVersion%5C%22%3Afalse%2C%5C%22trackOnly%5C%22%3Afalse%2C%5C%22versionExtractionRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22matchGroupToUse%5C%22%3A%5C%22%5C%22%2C%5C%22versionDetection%5C%22%3Atrue%2C%5C%22releaseDateAsVersion%5C%22%3Afalse%2C%5C%22useVersionCodeAsOSVersion%5C%22%3Afalse%2C%5C%22apkFilterRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22invertAPKFilter%5C%22%3Afalse%2C%5C%22autoApkFilterByArch%5C%22%3Atrue%2C%5C%22appName%5C%22%3A%5C%22%5C%22%2C%5C%22appAuthor%5C%22%3A%5C%22%5C%22%2C%5C%22shizukuPretendToBeGooglePlay%5C%22%3Afalse%2C%5C%22allowInsecure%5C%22%3Afalse%2C%5C%22exemptFromBackgroundUpdates%5C%22%3Afalse%2C%5C%22skipUpdateNotifications%5C%22%3Afalse%2C%5C%22about%5C%22%3A%5C%22%5C%22%2C%5C%22refreshBeforeDownload%5C%22%3Afalse%2C%5C%22includeZips%5C%22%3Afalse%2C%5C%22zippedApkFilterRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22dontSortReleasesList%5C%22%3Afalse%7D%22%2C%22overrideSource%22%3Anull%7D%0A%0A)

## Project layout

- `composeApp/`: shared code and interface, plus the web entry point
- `androidApp/`: the Android application
- `scripts/`: builds the JSON files in `assets/` that both apps read from GitHub
- `.github/workflows/`: scheduled data refreshes
- `proxy/`: the old Vercel functions; no longer used by the app

The earlier Expo app is on the `legacy-expo` branch.

## Data

There is no server. The app reads `assets/news.json`, `assets/roster.json` and `assets/games.json`
from `raw.githubusercontent.com/zachvlat/panapp/main/assets/`. GitHub Actions regenerate them
from the news feeds, roster JSONs and fixture sources, commit the result to `main`, and check the
files before committing. News is therefore up to two hours old; refresh re-reads the committed file.
Standings reads Gazzetta's football and Euroleague feeds directly; both allow browser CORS.

For local generation you need Node.js 24:

```sh
npm install
npm run build:news
npm run build:roster
npm run build:games
npm run test:data
# or: node scripts/build-news.mjs --dry
```

## Building

You need JDK 21 or newer and the Android SDK. Open the repository root in Android Studio, or run:

```sh
./gradlew :androidApp:assembleDebug                              # Android APK
./gradlew :composeApp:composeCompatibilityBrowserDistribution    # web site
```

Both targets read the committed JSON files directly, so no local server is needed. The generated
files must be present on `master` for the app to show data.

## License

This project is licensed under the GNU General Public License v3.0. See the [LICENSE](https://github.com/zachvlat/panapp/blob/master/LICENCE) file for details.

## Contact

For any inquiries or issues, please contact [zachvlat](https://github.com/zachvlat).
