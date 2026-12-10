# Security policy

## Supported versions

Muzik has one release line. Fixes ship in the next release from `main`, and older releases get no patches. Update to the latest release before you report a problem.

## Report a vulnerability

1. Do not put exploit details in a public issue, pull request, or discussion.
2. Open the [private report form](https://github.com/kacigaya/muzik/security/advisories/new) on GitHub.
3. Send the details through that form. Only the maintainer can read the report.

Include the app version, the Android version, the steps to reproduce, and the impact.

## Scope

These areas are in scope:

- Validation of YouTube IDs, backup files, CSV and Spotify imports, and other untrusted input.
- The update check and the APK verification before install.
- Private downloads and the data that the app stores or sends. See [PRIVACY.md](PRIVACY.md).
- The exported media session and the library that it serves to other apps.

YouTube, Spotify, LRCLIB, and GitHub are outside the scope. Report their problems to them.
