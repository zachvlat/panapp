# Green Portal: migration inventory (Phase 0)

> Expo files named below (`components/`, `screens/`, `assets/` images and so on) now exist only on `legacy-expo`.

Source: `master` at `eee9181`. Endpoints were probed on 2026-12-17.
"Spec" means `panapp.md`. Nothing in the app was changed.

## 0. Decisions (confirmed 2026-12-17)

| # | Topic | Decision |
|---|---|---|
| D1 | Navigation (the spec's drawer does not exist in the app) | Bottom bar on phones, rail on medium, permanent side menu on desktop. All 5 sections stay; About opens from a top-bar icon. |
| D2 | Home and Standings (missing from the spec) | Home shows a football/basketball next-game carousel from `games.json` and today's articles from `news.json`. Standings reads Gazzetta's football (2186) and Euroleague (151) feeds directly; both CORS-safe. |
| D3 | Basketball roster (missing from the spec) | Keep both sports. Players have a `sport` field. |
| D4 | The spec's fixtures URL returns 404 | Use our own `scripts/build-games.mjs` output. |
| D5 | Fixtures only updated with an app release | A daily GitHub Action refreshes `assets/games.json` on `master`; the app fetches the raw file directly. |
| D6 | Games schema differs from `apimap.md` | DTOs follow our file. `conflict` drives a "provisional date" marker. Calendar export assumes 120 minutes. |
| D7 | Away games (the spec hides them) | Keep them. |
| D8 | Amateur (Α.Ο.) filter | Left out until there is data. |
| D9 | InPao and Leoforos1908 feeds are broken (§2.1) | Both dropped for now. |
| D11 | Proxy dependency | **No backend.** A GitHub Action generates `assets/news.json` and `assets/roster.json` alongside `games.json`; Android and web read raw files from `master`. No Vercel functions, no CORS proxy. (Confirmed 2026-12-18.) |
| D10 | Themes | Four: light, dark, AMOLED (pure black) and dynamic Material You. Dynamic needs Android 12+, so it is hidden elsewhere, including web. Until the user picks one, the app follows the system light/dark setting. |

## 1. Screens

Shell: black 50 px top bar with a shamrock and "Green Portal", then bottom tabs. Portrait only on Android.
There is no URL routing on web, and no offline cache, share or search anywhere.

### 1.1 Home (tab "Green Portal")
- **Επόμενοι Αγώνες**: horizontal cards for the next football and basketball match: sport, competition and logo,
  both teams with logos, Greek date and time. Cards are not tappable (`matchUrl` is loaded but unused).
- **Featured article**: the newest item with an image, 550 px tall, title overlay, opens the link.
- **Carousel**: the next 5 items with images.
- Loading: spinner per section. Empty or error: the section is silently hidden.
- **Bug**: the fallbacks call `getManualFootballMatch` and `getManualBasketballMatch`, which do not exist. If one sport
  fails, both disappear.

### 1.2 News (tab "Νέα")
- Title "Τελευταία Νέα Παναθηναϊκού", then cards: image, title, description, "Πηγή: X".
- 1, 2 or 3 columns at widths up to 600, above 600 and above 900. Measured once, so resizing does not reflow.
- Refresh button (FAB). Tap opens the article.
- Loading: spinner. Empty or all feeds failed: blank screen. No dates shown. No source filter.

### 1.3 Roster (tab "Ρόστερ")
- Swipeable tabs: Ποδόσφαιρο and Μπάσκετ.
- Summary: player count, percentage Greek, and "Μέση Ηλικία" (labelled average, but calculated as the **median**).
- Players grouped by position, with English position names from the source.
- Football row: photo, name, market value, position, height, age, foot, country, contract end.
- Basketball row: number badge, name, position, height, age, nationality flag.
- Loading: "Loading...". Error: zero players, with no message.

### 1.4 Standings (tab "Βαθμολογίες")
- Swipeable tabs: Super League (#, team and logo, Αγ, Ν, Ι, Η, Β) and Euroleague (#, team and logo, Αγ, Ν, Η).
- Panathinaikos row highlighted. Loading: spinner. Error: English message, no retry.

### 1.5 Calendar (tab "Ημερολόγιο")
- Filter: Όλα, Ποδόσφαιρο, Μπάσκετ.
- Month grid, Monday first, one dot per sport on game days, previous/next month. Tapping the month name returns to today.
- Opens on today. Tapping a day lists its games. A day without games shows a message plus "Επόμενος αγώνας".
- Game card: sport, club, squad, home/away, time (or "TBA") or score, teams, competition, round, venue.
  Home venues open Google Maps. Played games are dimmed.
- Footer: season, game count, update date.
- "Today" uses the device time zone, not Athens.

### 1.6 Unreachable code
- `FootballScreen.js` (trophies and transfers from FotMob): imported but never shown, and the API now returns 403.
- `EuroleagueStandingsCarousel.js`: never used.
- Recommendation: do not port either one.

## 2. Data sources

CORS column: can a browser on our domain read it directly?

### 2.1 News (RSS, fetched on the device, one feed after another)

| Source | URL | Status | CORS | Items / keyword matches |
|---|---|---|---|---|
| Gazzetta | `https://www.gazzetta.gr/teams/panathinaikos/rss` | OK | yes | 47 / 44 |
| InPao | `https://www.inpao.gr/feed/` | **Broken**: certificate does not match the domain; plain HTTP is reset | n/a | n/a |
| SDNA | `https://www.sdna.gr/latest.xml` | OK | no | 20 / 4 |
| Leoforos1908 | `https://leoforos1908.gr/?feed=rss2` | **Broken**: returns an HTML page, and the home page advertises no feed | no | 0 |
| Athletiko | `https://www.athletiko.gr/feed` | OK | no | 50 / 18 |
| Monobala | `https://monobala.gr/category/teams/sl1/panathinaikos/feed/` | OK | no | 50 / 41 |
| Prasinoforos | `https://prasinoforos.gr/feed/` | OK | no | 10 / 10 |

- Parser: `fast-xml-parser`. The README and spec mention xml2js, which is not used.
- Kept if title or description contains Παναθηναϊκός, Παναθηναϊκού or Παναθηναϊκό (case-insensitive).
  This applies to every feed and must be preserved; SDNA and Athletiko are general sports feeds.
- Image: `enclosure`, then `media:content`, then the first `<img>`. Athletiko uses `<img>`;
  only 1 of 10 Prasinoforos items has an image.
- Description: first `<p>`, otherwise the raw description. HTML is not stripped.
- Items without a valid date are dropped. Newest first. No deduplication.
- Image hosts: `www.gazzetta.gr`, `www.sdna.gr`, `cdn.athletiko.gr`, `monobala.gr`. Only one Prasinoforos item had an
  image, so check that host when building the `/api/img` allow-list.

### 2.2 Gazzetta JSON (all OK, CORS allowed)

| Use | URL |
|---|---|
| Next football match | `https://www.gazzetta.gr/gztfeeds/program/team/557/sport/4` |
| Next basketball match | `https://www.gazzetta.gr/gztfeeds/program/team/557/sport/6` |
| Super League table | `https://www.gazzetta.gr/gztfeeds/standings/league/2186` |
| EuroLeague table | `https://www.gazzetta.gr/gztfeeds/standings/league/151` |

- **Programme**: an object with keys `match_1`, `match_2`, and so on; the app reads only `match_1`. Dates are
  `dd-mm-yyyy`, times look like `"22 : 00"` (Athens). `match_tm` holds an epoch in seconds. Logos are relative paths,
  a mix of PNG and SVG.
- **Standings**: `[0].body.participant[]` with `rank`, `team_name`, `team_logo`, `zone_name`, `zone_class`, and
  `columns[]`, a list of small objects that must be merged. Football keys: `MP W D L GS GA GD Pts Form`.
  Basketball: `MP W L`, `Pts S`, `Pts A`, `PD`, `%`, `Form`.
- Panathinaikos is "Παναθηναϊκός" in football and "Panathinaikos AKTOR Athens" in EuroLeague.

### 2.3 Rosters (both OK, CORS allowed)

| Sport | URL | Players |
|---|---|---|
| Football | `https://various-files.vercel.app/footballroster.json` | 34 |
| Basketball | `https://various-files.vercel.app/basketballRoster.json` | 17 |

- **Football**: `number, name, position, country, height ("1,84m"), foot, contractStarted, contractEnds, age, value, imageUrl`.
  Photos come from `img.a.transfermarkt.technology`.
- **Basketball**: `number, name, height{cm,inches}, position, age, nationality (flag emoji), fromYear, toYear, formerTeam{name,country}, agent`.
  No photos.
- Neither has `id`, `birthDate` or `season`, which the spec expects. We show `age` as supplied and derive an id from
  sport, number and name.
- Football positions need mapping to GK/DF/MF/FW: Goalkeeper; Centre-Back, Left-Back, Right-Back;
  Defensive, Central, Left and Attacking Midfield; Right Winger, Centre-Forward. Basketball uses F, G, C, F/C and PF.

### 2.4 Fixtures
- Bundled `assets/games.json`, imported at build time. Season 2026-27, 73 games: 35 football and 38 basketball.
- Gazzetta lists only upcoming matches, so the generator keeps past games from the previous file. Past Super League and
  Greek Cup games have no score source and stay `scheduled` without a score: the app must treat a game as past by date.
- Built manually with `npm run build:games` from the EuroLeague API, Gazzetta and UEFA v5. If any source fails,
  the old file is kept.
- `start` is naive Athens time, as the spec says.
- **IDs contain the date** (`football-2026-07-23-a-paksi`), so a rescheduled game gets a new id. They are safe as
  list keys, but not for anything stored long term.
- Two games are flagged `conflict`: an impossible double booking caused by provisional dates. The app marks them "Προσωρινή ημερομηνία".

### 2.5 Data delivery (changed 2026-12-18)
The old Expo web build had no proxy: `/api/news` returned 404, so only CORS-safe feeds worked on web. The first KMP draft routed everything through Vercel proxy functions. That dependency was removed at the user's request.

- One GitHub Action (`refresh-data.yml`, every 2 hours plus manual run) runs `build:news` and `build:roster`; `refresh-games.yml` still updates `games.json` daily.
- Each generator writes `assets/news.json`, `assets/roster.json` and `assets/games.json` into the repo. `test-data.mjs` checks the files before the Action commits them.
- Android and web fetch `https://raw.githubusercontent.com/zachvlat/panapp/main/assets/<name>.json` (raw.githubusercontent.com allows CORS `*`). No client-side RSS parsing, no image rewriting endpoint, no third-party service.
- Feeds without CORS (SDNA, Athletiko, Monobala, Prasinoforos) are read by the Action instead of the browser. Gazzetta's SDNA-hosted images may still fail on web; those articles keep the placeholder.
- **Consequence:** news is only as fresh as the Action (max 2 hours old), and pull-to-refresh re-reads the same committed file rather than fetching live RSS. The generated files must be committed to `master` for the released app to work.

## 3. Theme and assets

Light and dark use the same values, except `elevation.level1`.

| Role | Value |
|---|---|
| Primary | `#66BB6A` |
| Secondary | `#A5D6A7` |
| Tertiary | `#C8E6C9` |
| Background | `#162211` |
| Surface | `#1E2F1A` |
| On surface | `#FFFFFF` |
| `elevation.level1` | light `#E8F5E9`, dark `#2E7D32` |
| Corner radius | 24 |

Hardcoded elsewhere: news card `#1d5e38`; roster card `#1E3A18`, border `#2E5A26`, accent `#8BC34A`; football `#4CAF50`;
basketball `#FF9800`; overlay `rgba(0,100,0,0.6)` with text `#d4fcdc`; top-bar shamrock `#00793F`; splash `#0B6623`.

- **Font**: system default; none is bundled. The new app needs one with Greek glyphs.
- **Logo**: `assets/pao.svg`, and the shamrock path inline in `components/TopBar.js`.
- **Launcher icon**: green shamrock in `assets/IconKitchen-Output/` (Android densities, web 192/512 and maskable,
  apple-touch-icon). The other two `*IconKitchen-Output` folders appear to be copies: file names and sizes match.
- **`assets/icon.png` is the blank Expo placeholder grid.** Do not use it.
- `splash.png` is only 192×192; build the splash from the SVG.
- `greek-cup.png`, `super-cup.png` and `superleague.png` are not referenced.

## 4. App metadata

| Field | Value |
|---|---|
| Name | Green Portal |
| Package ID | `com.zachvlat.panapp` |
| `versionName` | 5.8.0 |
| `versionCode` in `app.json` | 18 |
| `versionCode` in the released 5.8.0 APK | **5** |
| minSdk / targetSdk | 24 / 36 |
| Signing certificate SHA-256 | `3d2058efa7d9fe9fec84fd6d1d763b9e6c4484ee300b7b09aae6323c29c6c182` |
| Signing certificate SHA-1 | `7b80a48c14a8068b07265fd9e432e2587cc1d8ed` |
| APK size | 86.8 MB, all four ABIs in one file |

- EAS manages version codes remotely (`appVersionSource: remote`), so the 18 in `app.json` was ignored.
  **The new app starts at `versionCode` 100, `versionName` 6.0.0**, above both numbers.
- The keystore from `eas credentials` must match the SHA-256 above. Otherwise, updates will not install.
- Releases: GitHub tags such as `5.8.0` (no `v` prefix), each with one APK named `application-<uuid>.apk`. The Obtainium
  link in the README has no APK name filter, so a new name is fine. Ship **one universal APK** per release.
  The spec's `v*` workflow trigger should match the existing tag style instead.

### Build machine
- Present: Android Studio (bundled JDK 25) and the Android SDK (platforms 36.1 and 37.0, build-tools 36.0.0).
- Missing: Node.js on the PATH, needed by the data generators (a portable copy was used so far). No standalone JDK is on the PATH; the spec's CI uses JDK 17.

## 5. Parity checklist (definition of done)

Tick only when it works on **both** Android and web. Items marked (D#) depend on a decision in §0.

### Shell
- [ ] Top bar with shamrock and "Green Portal"
- [ ] Home, News, Roster, Standings and Calendar all reachable (D1, D2)
- [ ] Brand greens preserved; theme picker with light, dark, AMOLED and dynamic (Android 12+) (D10)

### Home (D2)
- [ ] Next football and basketball match: teams, logos, competition, date and time
- [ ] One sport failing does not hide the other
- [ ] PNG and SVG logos both render
- [ ] Featured article, opens the link
- [ ] Carousel of 5 more articles, excluding the featured one

### News
Status 2026-12-17: built. On the web, checked by hand: pictures, source filter, article link, share menu, offline banner, 1 and 3 columns, light, dark and AMOLED, Greek and English, Wasm and JS builds. Feed merging, keyword filter and failing feeds are covered by the generator script and `test-data.mjs`. On Android the app runs on a phone, but these items have not been checked there one by one, so they stay unticked.

- [ ] All working feeds merged, newest first (D9)
- [ ] Panathinaikos keyword filter on every feed
- [ ] One failing feed does not affect the others
- [ ] Image, title, description and source on each article; tap opens it
- [ ] Manual refresh
- [ ] 1, 2 or 3 columns by width

### Roster (D3)
Status 2026-12-18: built, 13 unit tests pass and the debug APK compiles. Not yet checked in a browser or by hand on a phone, so the boxes stay unticked. Greek names come from `nameEl` in the generated file; Greek-letter search works.

- [ ] Football and basketball tabs
- [ ] Summary: player count, percentage Greek, median age (labelled correctly)
- [ ] Grouped by position
- [ ] Football: photo, value, position, height, age, foot, country, contract end
- [ ] Basketball: number, position, height, age, nationality

### Standings (D2)
- [ ] Super League: rank, logo, team, played, won, drawn, lost, points
- [ ] EuroLeague: rank, logo, team, played, won, lost
- [ ] Panathinaikos row highlighted in both

### Calendar (D4 to D8)
Status 2026-12-18: built, 8 unit tests pass and the debug APK compiles. Not yet checked in a browser or by hand on a phone. The month view opens on the Athens today; the All list opens on the next game. Provisional dates are marked. Not checked in a browser or on a phone yet.

- [ ] Filter by all, football or basketball
- [ ] Monday-first month grid with a dot per sport
- [ ] Previous and next month, return to today
- [ ] Opens on today (Athens date); day selection lists games
- [ ] Empty day shows a message and the next game
- [ ] Home and away games, score when played, "TBA" when the time is unconfirmed
- [ ] Competition, round, club and squad; venue opens Maps for home games
- [ ] Played games dimmed
- [ ] Footer with season, game count and last update

### New in the spec
Status 2026-12-18: News has all four items on web (checked earlier under the proxy draft); Roster search and detail sheet and Fixtures agenda, toggle, detail sheet, .ics/calendar insert and share are written but only unit-tested. Web browser check and phone check are still open.

- [ ] News: source filter, pull to refresh, relative time, share
- [ ] Roster: search, player detail sheet
- [ ] Fixtures: agenda view, upcoming/all toggle, detail dialog, add to calendar, share
- [ ] Fixtures refresh without an app release (D5)
- [ ] About screen
- [ ] Offline cache with a "last updated" banner
- [ ] Loading, empty and error states with retry on every screen
- [ ] Greek and English strings
- [ ] Web: installable, deep links, back/forward, JS fallback
- [ ] Accessibility: labels, 48 dp targets, font scaling

### Release
- [ ] Installs as an update over 5.8.0
- [ ] green-portal.vercel.app serves the new web app
- [x] Expo code preserved on `legacy-expo` (local branch, not pushed yet) and removed from `kmp`
