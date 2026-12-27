# Rule34Video plugin for PipePipe

[18+ ADULTS ONLY] A [PipePipe](https://github.com/InfinityLoop1308/PipePipe) service plugin that adds
[rule34video.com](https://rule34video.com) to the app: browse, search, play and read metadata of its videos.

Built from the PipePipe plugin template (API 1.3, package `io.github.rule34video`) and modeled on the
NSFW plugin examples by mukunaa.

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
  offers (360p, 480p, 720p, 1080p… as available, sorted best first).
- **Comments**: the comments rendered on the video page (the site only exposes the first page publicly).
- **Streams**: each video URL is resolved from its numeric id (`https://rule34video.com/video/<id>/x/`), so
  history and saved links keep working even if the slug changes. Stream requests send the site's
  `Referer`.
- **Adult**: video pages report age limit 18 and the repository entry is marked NSFW (`"nsfw": true`).
  Real age verification of the site is never bypassed, and nothing logs in.

Not supported: playlists, channel search, and search suggestions (the site's autocomplete endpoint answers
only signed-in sessions, so the plugin returns no suggestion extractor).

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

Upload the contents of `build/repo` to any static HTTPS host and add the URL of `index.json` as a
repository in PipePipe.

## Live smoke test

`SmokeTest` runs the extractors against the real site (it is not part of the plugin package):

```sh
./gradlew smokeTest                                  # all scenarios
./gradlew smokeTest -PsmokeScenarios=stream,search   # subset: manifest, repo, links, stream, comments, search, kiosks, channels
```

## Publishing

The signed package and `index.json` belong in the plugin repository
<https://github.com/<GITHUB_USER>/Rule34Video-PipePipe-Plugins> (what users add in PipePipe as a repository URL).

```sh
./gradlew publishRepo    # builds build/repo/index.json (entry marked nsfw:true) + rule34video-<versionCode>.ppp
```

Copy `build/repo/index.json` and the new `.ppp` into that repository and push; its GitHub Pages workflow serves
`https://<GITHUB_USER>.github.io/Rule34Video-PipePipe-Plugins/index.json`.

## Layout

- `src/main/java/io/github/rule34video/` – the plugin: `Rule34VideoPlugin` (entry point),
  `Rule34VideoService` (service and factories), `R34*` link handler factories and extractors for streams,
  kiosks, search, channels/tabs and comments, plus `R34Utils` (page fetching, counts, dates, stream builder).
- `src/main/resources/plugin.json` – manifest (`io.github.rule34video`, API 1.3, light/dark theme).
- `src/main/resources/icon.png` – single-color 256 px glyph, tinted by the app.
- `src/test/java/io/github/rule34video/SmokeTest.java` – live smoke test.
- `tools/` – `PluginTool` from the template: key generation and index signing.

## Licence

GPL-3.0, like the plugin template. Not affiliated with rule34video.com.

Written with the help of an AI assistant and tested against the live site.
