# Security policy

## Supported versions

Muzik has one release line. Fixes ship in the next release from `main`, and older releases get no patches. Update to the latest release before you report a problem.

## Report a vulnerability

1. Do not put exploit details in a public issue, pull request, or discussion.
2. Open an issue that says you found a security problem and asks for a private contact. Leave out the details.
3. Send the details only through the private contact that the maintainer gives you.

Include the app version, the Android version, the steps to reproduce, and the impact.

## Scope

These areas are in scope:

- Validation of YouTube IDs, backup files, CSV and Spotify imports, and other untrusted input.
- The update check and the APK verification before install.
- Private downloads and the data that the app stores or sends. See [PRIVACY.md](PRIVACY.md).
- The exported media session and the library that it serves to other apps.

YouTube, Spotify, LRCLIB, and GitHub are outside the scope. Report their problems to them.
