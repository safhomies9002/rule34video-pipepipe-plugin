# GitHub-ready folder structure

Two ready-to-push repositories for the Rule34Video PipePipe plugin (adult content, 18+):

| Folder | GitHub repository name | What it is |
| ------ | ---------------------- | ---------- |
| `Rule34Video-PipePipe-Plugin\` | `Rule34Video-PipePipe-Plugin` | Source code: Gradle project, plugin sources, manifest, icon, smoke test. No keys, no build output. |
| `Rule34Video-PipePipe-Plugins\` | `Rule34Video-PipePipe-Plugins` | The plugin repository users add in PipePipe: signed `index.json`, `rule34video-1.ppp`, GitHub Pages workflow. |

## 1. Replace the placeholder

In both `README.md` files replace `<GITHUB_USER>` with your GitHub user name.

## 2. Create the repositories on GitHub

Create two **empty** public repositories (no README, no .gitignore, no licence):

- `Rule34Video-PipePipe-Plugin`
- `Rule34Video-PipePipe-Plugins`

## 3. Push

```powershell
cd E:\opencode-test\Rule34video-pipepipe-plugin\github\Rule34Video-PipePipe-Plugin
git init -b main
git add .
git commit -m "Initial commit: Rule34Video PipePipe plugin 1.0.0"
git remote add origin https://github.com/<GITHUB_USER>/Rule34Video-PipePipe-Plugin.git
git push -u origin main

cd ..\Rule34Video-PipePipe-Plugins
git init -b main
git add .
git commit -m "Publish Rule34Video plugin 1.0.0"
git remote add origin https://github.com/<GITHUB_USER>/Rule34Video-PipePipe-Plugins.git
git push -u origin main
```

## 4. Turn on GitHub Pages for the plugin repository

On GitHub open `Rule34Video-PipePipe-Plugins` -> **Settings -> Pages -> Build and deployment -> Source:
GitHub Actions**. The `Publish plugin repository` workflow then serves:

    https://<GITHUB_USER>.github.io/Rule34Video-PipePipe-Plugins/index.json

That URL is what users add as a plugin repository in PipePipe. Without Pages, the raw URL works too:

    https://raw.githubusercontent.com/<GITHUB_USER>/Rule34Video-PipePipe-Plugins/main/index.json

## Updating after a new build

In the development folder (`..\`), build, sign and mark NSFW, then copy the result:

```powershell
cd E:\opencode-test\Rule34video-pipepipe-plugin
.\gradlew.bat publishRepo
.\github\sync-plugin-repo.ps1 -NoBuild
```

`sync-plugin-repo.ps1` copies `build\repo\index.json` and new `*.ppp` packages into
`github\Rule34Video-PipePipe-Plugins\`, moves replaced packages to `old_versions\`, and leaves the old package
there for reference. Then commit and push the plugin repository again.

## What is not in the folders

`signing.key`, `local.properties`, `_ref\`, `_research\`, `build\`, `.gradle\` and `github\` stay out of both
repositories. The signing key must never be committed: whoever has it can sign packages that PipePipe accepts as
from you. Keep `signing.key` backed up privately.
