# Rule34Video PipePipe plugin repository

[18+ ADULTS ONLY] Signed plugin package for [PipePipe](https://github.com/InfinityLoop1308/PipePipe) that adds
[rule34video.com](https://rule34video.com): kiosks, search, uploader/artist/category/tag pages, related videos,
comments and playback.

## Install in PipePipe

Add this repository URL in PipePipe (Plugins / Repository):

    https://safhomies9002.github.io/rule34video-pipepipe-plugin/Rule34Video-PipePipe-Plugins/index.json

(served by GitHub Pages once the workflow in `.github/workflows/pages.yml` has run), or without Pages:

    https://raw.githubusercontent.com/safhomies9002/rule34video-pipepipe-plugin/main/Rule34Video-PipePipe-Plugins/index.json

Then install **Rule34Video** from the list. The entry is marked NSFW (`"nsfw": true`).

## Files

- `index.json` - signed repository index (plugin id, version, package name, sha256, Ed25519 signature, public key)
- `rule34video-<versionCode>.ppp` - the plugin package (compiled classes, `classes.dex`, `plugin.json`, `icon.png`)
- `old_versions/` - older packages kept for reference

Signing public key: `omRIPrn4DqLguv2BnQu2Nh0bVahVy/02bDbeUKmwtaY=`

The signature is over the package's sha256 digest. Every update increases `versionCode` in the package and in
`index.json`.

## Privacy

The plugin only talks to rule34video.com (pages, images and video streams) and sends no tracking. It does not log
in or bypass the site's age checks. Adult content: 18+ only.

Not affiliated with rule34video.com.

## Source

Source code and build instructions: <https://github.com/safhomies9002/rule34video-pipepipe-plugin>

Written with the help of an AI assistant and tested against the live site. Licensed under GPL-3.0.
