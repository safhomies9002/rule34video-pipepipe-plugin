# GitHub repository folder

`rule34video-pipepipe-plugin\` is the complete content of the GitHub repository
<https://github.com/safhomies9002/rule34video-pipepipe-plugin>: the Gradle project (source, manifest, icon,
tools, smoke test) plus the published plugin repository in `Rule34Video-PipePipe-Plugins\`.

```
rule34video-pipepipe-plugin\              <- repository root (push this folder)
├── .github\workflows\
│   ├── ci.yml                            builds, dexes and indexes with a throwaway key
│   └── pages.yml                         serves Rule34Video-PipePipe-Plugins\ on GitHub Pages
├── .gitignore  LICENSE  README.md
├── build.gradle  gradle.properties  settings.gradle  gradlew  gradlew.bat  gradle\  tools\
├── src\main\java\io\github\rule34video\  src\main\resources\  src\test\...
├── sync-plugin-repo.ps1                  copies a new build into Rule34Video-PipePipe-Plugins\
└── Rule34Video-PipePipe-Plugins\         the plugin repository users add in PipePipe
    ├── index.json                        signed index, entry marked "nsfw": true
    ├── rule34video-1.ppp                 signed package
    ├── README.md
    └── old_versions\
```

## Repository URLs

- Repository: <https://github.com/safhomies9002/rule34video-pipepipe-plugin>
- Raw plugin repository URL (works without Pages):
  `https://raw.githubusercontent.com/safhomies9002/rule34video-pipepipe-plugin/main/Rule34Video-PipePipe-Plugins/index.json`
- GitHub Pages plugin repository URL (after Pages is enabled):
  `https://safhomies9002.github.io/rule34video-pipepipe-plugin/Rule34Video-PipePipe-Plugins/index.json`

The published folder keeps the path `Rule34Video-PipePipe-Plugins/`, so the raw URL that already works from the
first upload keeps working after the repository is replaced with this folder.

## Replace the contents of the GitHub repository

The repository currently holds the earlier two-folder upload (`Rule34Video-PipePipe-Plugin/`,
`Rule34Video-PipePipe-Plugins/` at the root, `README.md`, `sync-plugin-repo.ps1`). Replace it with the content of
`rule34video-pipepipe-plugin\`.

### Option A: git force push (keeps the repo, replaces history with one clean commit)

```powershell
cd E:\opencode-test\Rule34video-pipepipe-plugin\github\rule34video-pipepipe-plugin
git init -b main
git add .
git commit -m "Rule34Video PipePipe plugin 1.0.0"
git remote add origin https://github.com/safhomies9002/rule34video-pipepipe-plugin.git
git push -u origin main --force
```

Git asks you to sign in to GitHub (browser sign-in / Git Credential Manager, or a personal access token as the
password). If `git commit` complains about missing name/email, set them once:

```powershell
git config --global user.name "safhomies9002"
git config --global user.email "73372782+safhomies9002@users.noreply.github.com"
```

### Option B: GitHub web upload

On GitHub open the repository, delete the old files and folders (or delete the repository and create it again
with the same name `rule34video-pipepipe-plugin`), then **Add file -> Upload files** and drag everything inside
`rule34video-pipepipe-plugin\` into the page, including the `.github` folder (drag the folder content, not the
folder itself: `README.md`, `build.gradle`, `src`, `tools`, `Rule34Video-PipePipe-Plugins`, `.github`, ...).

## Enable GitHub Pages (optional, gives a Pages URL)

Repository **Settings -> Pages -> Build and deployment -> Source: GitHub Actions**. Then open **Actions ->
Publish plugin repository -> Run workflow** (or push to `main` again). The workflow deploys
`Rule34Video-PipePipe-Plugins\` and

    https://safhomies9002.github.io/rule34video-pipepipe-plugin/Rule34Video-PipePipe-Plugins/index.json

answers with the index. Without Pages, use the raw URL above; both return the same files.

## Updating after a new build

In `Rule34Video-PipePipe-Plugins\`, bump `versionCode`/`versionName` in `src/main/resources/plugin.json` first,
then in the repository root:

```powershell
.\gradlew.bat publishRepo
.\sync-plugin-repo.ps1 -NoBuild
git add Rule34Video-PipePipe-Plugins
git commit -m "Release 1.1.0"
git push
```

`sync-plugin-repo.ps1` (also usable from the development checkout as `github\sync-plugin-repo.ps1`) checks the
index sha256 and `nsfw:true`, copies `index.json` + new `*.ppp` into `Rule34Video-PipePipe-Plugins\`, and moves
replaced packages to `old_versions\`.

## What is never in the repository

`signing.key`, `local.properties`, `build\`, `.gradle\`, the reference clones (`_ref\`) and page samples
(`_research\`). The signing key stays only in the development folder `E:\opencode-test\Rule34video-pipepipe-plugin\`
and must never be committed or uploaded: whoever has it can sign packages that PipePipe accepts as from you.
Keep it backed up privately.
