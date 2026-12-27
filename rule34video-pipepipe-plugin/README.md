# Rule34Video plugin for PipePipe

[18+ ADULTS ONLY] A [PipePipe](https://github.com/InfinityLoop1308/PipePipe) service plugin that adds
[rule34video.com](https://rule34video.com) to the app: browse, search, play and read metadata of its videos.

Built from the PipePipe plugin template (API 1.3, package `io.github.rule34video`) and modeled on the
NSFW plugin examples by mukunaa.

## Install in PipePipe

Add this repository URL in PipePipe (Plugins / Repository):

    https://safhomies9002.github.io/rule34video-pipepipe-plugin/Rule34Video-PipePipe-Plugins/index.json

(GitHub Pages, served from `Rule34Video-PipePipe-Plugins/` by `.github/workflows/pages.yml`; enable it once in the
repository under **Settings -> Pages -> Build and deployment -> Source: GitHub Actions**), or without Pages:

    https://raw.githubusercontent.com/safhomies9002/rule34video-pipepipe-plugin/main/Rule34Video-PipePipe-Plugins/index.json

Then install **Rule34Video** from the list. The entry is marked NSFW (`"nsfw": true`).

## What it does

- **Kiosks**: Newest, Most viewed, Top rated, plus the Categories and Artists directories (channel tiles
  that open a page of videos).
- **Search**: word search with the site's sorts (Most relevant, Newest, Most viewed, Top rated, Longest,
  Random) and paging.
- **Channels**: artist pages (`/models/<slug>/`), uploader pages (`/members/<id>/videos/`), category pages
  (`/categories/<slug>/`) and tag pages (`/tags/<slug>/`), with a Videos tab and a sort button
  (Newest, Most viewed, Top rated, Longest).
- **Video page**: title, uploader (with avatar and verified badge), views, likes, duration, upload date,
  category, tags, description, thumbnail(s), related videos, and all progressive MP4 streams the page
  offers (360p, 480p, 720p, 1080p... as available, sorted best first).
- **Comments**: the comments rendered on the video page (the site only exposes the first page publicly).
- **Streams**: each video URL is resolved from its numeric id (`https://rule34video.com/video/<id>/x/`), so
  history and saved links keep working even if the slug changes. Stream requests send the site's
  `Referer`.
- **Adult**: video pages report age limit 18 and the repository entry is marked NSFW (`"nsfw": true`).
  Real age verification of the site is never bypassed, and nothing logs in.

Not supported: playlists, channel search, and search suggestions (the site's autocomplete endpoint answers
only signed-in sessions, so the plugin returns no suggestion extractor).

## Privacy

The plugin only talks to rule34video.com (pages, images and video streams) and sends no tracking. It does not
log in or bypass the site's age checks. Adult content: 18+ only. Not affiliated with rule34video.com.

## Requirements

- JDK 25 (Gradle resolves a toolchain)
- Android SDK with `build-tools;37.0.0` and `platforms;android-36`; set `sdk.dir` in `local.properties`
  or `ANDROID_HOME`.

## Build a repository

```sh
./gradlew :tools:genKey        # once: creates signing.key (keep it secret, back it up, never commit it)
./gradlew assembleRepo         # -> build/repo/rule34video-<versionCode>.ppp
./gradlew publishRepo          # -> build/repo/index.json (signed, entry marked "nsfw": true)
```

(`publishRepo` runs `:tools:index` and then sets `"nsfw": true` on this plugin's entry, because the
repository tool writes `"nsfw": false` for every package. If you run `:tools:index` directly, make that
edit by hand before publishing; the signature covers the package, not the index, so it stays valid.)

To refresh the published files in this repository (into `Rule34Video-PipePipe-Plugins/`):

```powershell
.\gradlew.bat publishRepo
.\sync-plugin-repo.ps1 -NoBuild
```

The script checks the index sha256 and `nsfw:true`, copies `index.json` and the new `*.ppp`, and moves
replaced packages to `Rule34Video-PipePipe-Plugins/old_versions/`. Then commit and push.

## Live smoke test

`SmokeTest` runs the extractors against the real site (it is not part of the plugin package):

```sh
./gradlew smokeTest                                  # all scenarios
./gradlew smokeTest -PsmokeScenarios=stream,search   # subset: manifest, repo, links, stream, comments, search, kiosks, channels
```

## Layout

- `src/main/java/io/github/rule34video/` - the plugin: `Rule34VideoPlugin` (entry point),
  `Rule34VideoService` (service and factories), `R34*` link handler factories and extractors for streams,
  kiosks, search, channels/tabs and comments, plus `R34Utils` (page fetching, counts, dates, stream builder).
- `src/main/resources/plugin.json` - manifest (`io.github.rule34video`, API 1.3, light/dark theme).
- `src/main/resources/icon.png` - single-color 256 px glyph, tinted by the app.
- `src/test/java/io/github/rule34video/SmokeTest.java` - live smoke test.
- `tools/` - `PluginTool` from the template: key generation and index signing.
- `Rule34Video-PipePipe-Plugins/` - the published plugin repository: `index.json`, `rule34video-<versionCode>.ppp`,
  `old_versions/`, and its own README. Served by GitHub Pages via `.github/workflows/pages.yml`.
- `sync-plugin-repo.ps1` - copies a fresh build into `Rule34Video-PipePipe-Plugins/`.

Signing public key: `omRIPrn4DqLguv2BnQu2Nh0bVahVy/02bDbeUKmwtaY=`

## Licence

GPL-3.0, like the plugin template.

Written with the help of an AI assistant and tested against the live site.
