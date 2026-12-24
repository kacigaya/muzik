# Contributing to Muzik

Muzik is an Android app in one Gradle module, `:app`. The download page lives in `site/`.

## Set up

1. Install JDK 21.
2. Install the Android SDK with the platform `android-37.2` and build-tools `36.0.0`.
3. Set `sdk.dir` in `local.properties`, or set `ANDROID_HOME`. Do not commit `local.properties`.
4. Use the Gradle wrapper. The wrapper and `gradle/libs.versions.toml` set every tool and library version.

## Make a change

1. Branch from `main`.
2. Keep one topic per pull request.
3. Write commit messages as Conventional Commits, for example `fix(playback): keep the queue after a restart`.
4. Add tests for parsers, validation, state changes, and other non-trivial logic. Tests never use the network.
5. For a Room schema change, raise the database version, add a migration, and add a test in `DatabaseTest`.
6. For an intended visual change, record the screenshots again (see below) and explain each changed image in the pull request.
7. Ask before you add a new production dependency.

## Verify

Run the same checks as CI:

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

To record new screenshot references after an intended visual change:

```sh
./gradlew :app:testDebugUnitTest --tests 'app.muzik.ui.*ScreenshotTest' -Proborazzi.test.record=true
```

Then run the normal checks again. Never record references to hide an unexplained failure.

For a change in `site/`, run from that folder:

```sh
npm ci
node ../tools/audit_dependencies.mjs
npm test
npm run typecheck
npm run build
```

Debug builds and unit tests do not run R8. If your change touches YouTube parsing, album pages, or Home mixes, also check a release build on a phone. CI skips its smoke test of the release APK on pull requests. To run it on a branch of this repository, use `gh workflow run ci.yml --ref <branch>`.

## License

Muzik is under the GNU GPL v3.0. Your contribution is under the same license.
