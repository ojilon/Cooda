<p align="center">
  <img src="./docs/assets/icon.png" width="50%" alt="CodeOps Studio">
</p>

<h1 align="center">
  <b>CodeOps Studio</b>
</h1>

<p align="center">
  Code anywhere, anytime 
</p>

<p align="center" style="line-height: 1;">
  <a href="./LICENSE"><img src="https://img.shields.io/badge/License-GPLv3-blue" alt="GPLv3 License"></a>
  <img src="https://img.shields.io/github/repo-size/euptron/CodeOps-Studio?color=%2393000A" alt="Repo Size">
  <img src="https://img.shields.io/badge/Active%20Users-400%2B-blue" alt="Users">
  <img src="https://img.shields.io/badge/Api-Android%208%2B-brightgreen" alt="Android">
  <a href="https://www.bestpractices.dev/projects/13104"><img src="https://www.bestpractices.dev/projects/13104/badge"></a>
</p>

## Repository

This repository contains the open-source code for **CodeOps Studio** — a mobile-based integrated development environment and code editor for building and managing projects directly on Android devices.

## User Interface

<div align="center">
  <img src="./docs/assets/intro.png" style="max-width: 100%; height: auto; width: 32%;" alt="Intro Screen"/>
  <img src="./docs/assets/editor.png" style="max-width: 100%; height: auto; width: 32%;" alt="Code Editor"/>
  <img src="./docs/assets/breadcrumbs.png" style="max-width: 100%; height: auto; width: 32%;" alt="Breadcrumb Navigation"/>
</div>
<div align="center">
  <img src="./docs/assets/filetree.png" style="max-width: 100%; height: auto; width: 32%;" alt="File Tree Explorer"/>
  <img src="./docs/assets/jsconsole.png" style="max-width: 100%; height: auto; width: 32%;" alt="JS Console"/>
  <img src="./docs/assets/site_preview.png" style="max-width: 100%; height: auto; width: 32%;" alt="Web Preview"/>
</div>
<div align="center">
  <img src="./docs/assets/bin_dect.png" style="max-width: 100%; height: auto; width: 32%;" alt="Binary Detection"/>
  <img src="./docs/assets/edit_ops.png" style="max-width: 100%; height: auto; width: 32%;" alt="Edit Ops"/>
  <img src="./docs/assets/syntax_var.png" style="max-width: 100%; height: auto; width: 32%;" alt="Syntax"/>
</div>
<div align="center">
  <img src="./docs/assets/land_600dp.png" style="max-width: 100%; height: auto; width: 100%;" alt="Tablet Mode"/>
</div>

## Features

**Implemented (Core Features)**

- [x] Tablet support
- [x] ZIP Project Importer
- [x] File System Explorer
- [x] Breadcrumb Navigation
- [x] Multi-Pane Tab Interface
- [x] Real-time File monitoring (explanation)
- [x] Session State Persistence
- [x] Cross-Storage Volume Access
- [x] Binary/Text Heuristic Detection
- [x] Multi-Language Syntax Highlighting
- [x] Advanced code-editing functionality
- [x] Extensive code editing offline functionality

**Implemented (Web & Server)**

- [x] Local Server Testing (localhost/Wi-Fi hotspot)
- [x] Web Development Tools

**In Progress**

- [ ] Git Integration (partial)
- [ ] Auto-Completion (partial)
- [x] Command Palette 
   - [x] LineProvider
   - [ ] FileProvider
   - [ ] HelpProvider
   - [ ] ActionProvider
   - [x] SyntaxProvider
   - [ ] RecentProvider
   - [ ] SymbolProvider
   - [ ] CommandProvider

**Roadmap**

- Debugging Tools
- Plugin Ecosystem
- Full Git Integration
- Terminal Integration
- AI Assistant Integration
- Intelligent Code Completion

## Getting Started

The current development version is **0.1.0**. Release downloads will be published on this repository's
[GitHub Releases](https://github.com/ojilon/Cooda/releases) page when available.

> [!IMPORTANT]
> - Before installing an APK, enable **Install from Unknown Sources** if Android requests it.
> - Install APKs only from trusted sources.

### Build and install

Build a debug APK with the installed Gradle distribution:

```shell
gradle :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/` with a filename such as
`Cooda-0.1.0-dev-debug.apk`. The Android debug `versionName` also includes the configured development
label and, when available, the Git hash; release builds use the base version only. For installing a locally built APK from
a computer, see [Install with ADB](./docs/INSTALL_WITH_ADB.md).

For release automation, publishing, and signing plans, see [Build and Release](./docs/BUILD_AND_RELEASE.md).
For the repository's own plumbing — git layout and line endings, encrypted secrets,
the Gradle/JDK/NDK environment, generated assets, CI workflows, and how to swap any
of them — see [Internal resources](./docs/INTERNAL_RESOURCES.md).

## Contact Us

All community links are available [here](./docs/COMMUNITY_LINKS.md).

The major ones include:

- [CodeOps Studio Blog](https://codeopsstudio.blogspot.com)
- [CodeOps Studio X/Twitter](https://x.com/codeopsstudio)
- [CodeOps Studio Telegram Channel](https://t.me/codeopsstudio)

## Support CodeOps Studio

Help keep CodeOps Studio growth:

**[See how to support →](./docs/SUPPORT.md)**

## Contribution Guidelines

> [!NOTE]
> - Pull requests should target: `dev` branch

See the [Contribution Guidelines](./CONTRIBUTING.md) for detailed instructions on how to contribute.

## Code of Conduct

Please note that this project adheres to a [Code of Conduct](./CODE_OF_CONDUCT.md). By
participating, you are expected to uphold this code. For any questions or clarifications, feel free
to open an issue or contact the maintainers.

## License

Copyright © Etido Peter. All rights reserved.

Licensed under [GNU GPLv3](./LICENSE).

## Appreciation

A huge thanks to all contributors, testers, and the open-source community for making CodeOps Studio
possible. 
