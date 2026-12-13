# Build, release, and signing plan

This document records the intended release process for Cooda. It is a plan, not a claim that release publishing or automated signing is already configured.

## Local version and APK naming

- Set the canonical `MAJOR.MINOR.PATCH` version and default development label in the `App Constants` section of `constants.gradle`.
- Debug APKs default to a `dev` filename label; release APKs default to `release`.
- Override the artifact label without editing the build files, for example:

  ```powershell
  gradle :app:assembleDebug -PapkSuffix=staging
  ```

- The Android `versionName` is development-labelled for debug builds and is the base version for release builds. The Android `versionCode` is derived from Git history by the existing build configuration.
- Do not use the APK filename label to represent a different application version. Review the version code and upgrade path before every public release.

## CI checks (proposed)

On pull requests and pushes to the development branch, CI should:

1. Check out the full Git history, since the current version-code logic uses Git metadata.
2. Install a supported JDK 21 and Android SDK components required by the project.
3. Run unit tests and assemble the debug APK (`gradle build` or equivalent verified task set).
4. Run formatting/lint checks once their required baseline is documented, and retain test reports and the debug APK as workflow artifacts.
5. Never expose signing credentials to untrusted pull-request builds.

Pin the Gradle and Android Gradle Plugin versions used by CI, and ensure the CI Gradle version is compatible with the plugin. For local builds, use the installed Gradle distribution as described in `INSTALL_WITH_ADB.md`.

## Release workflow (proposed)

- Publish only from a reviewed, protected release tag in the form `vMAJOR.MINOR.PATCH`.
- Verify the tag matches the base version in `constants.gradle`; build the release variant and run the test suite before publishing.
- Generate a signed APK and, if Google Play distribution is adopted, an Android App Bundle from the same tagged source and signing identity.
- Attach the checksums, release notes, and artifacts to a GitHub Release. Google Play publication should be a separate, explicitly approved step with its own credentials and track policy.
- Keep release builds reproducible: record the source commit, toolchain versions, version code, and artifact hashes.

## Signing and secret handling (proposed)

The app Gradle script supports signing values from local `secrets.properties` or environment variables. Keep the keystore and passwords out of Git and logs. Local release signing should use a private, backed-up keystore; CI signing should use protected environment secrets and a restricted release workflow. Validate the produced artifact with Android build tools before publishing.

Before enabling automated signing, document key ownership, backup and recovery, rotation/incident handling, who can approve releases, and whether Play App Signing will be used. Do not commit dummy credentials or a production keystore.

## Follow-up before enabling releases

- Choose the authoritative release channel (GitHub Releases, Google Play, or both) and define who approves publication.
- Add and test the CI workflows, including a release dry run that does not publish or expose secrets.
- Confirm version-code monotonicity across branches and tags, including shallow-checkout behavior.
- Confirm debug and release APK names and version metadata from the actual AGP output.
- Review permissions, dependency/security checks, license notices, signing policy, and release notes template.
