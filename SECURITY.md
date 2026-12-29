# Security & Privacy Policy

## Local-Only Design

**Kintempo** (`foss` flavor) has:
- No backend servers, accounts, or cloud sync
- No `INTERNET` or `ACCESS_NETWORK_STATE` permission
- No analytics, crash-reporting SDKs, or Google Play Services

All workout logs, bodyweight entries, step history, preferences, and attached local media URIs stay on the user's device unless the user explicitly exports a backup via Android's Storage Access Framework (SAF).

## Supported Versions

| Version | Supported |
|---|---|
| `0.1.x` (`main`) | Yes (active alpha development) |

## Reporting a Vulnerability

If you discover a security or privacy issue (for example, an unintended permission, unsafe backup/CSV import handling, or path traversal in exports):

1. Please **do not** open a public issue containing exploit details or sensitive data.
2. Report it privately using **GitHub Security Advisories** ("Report a vulnerability" under the repository's **Security** tab).
3. Include affected version, steps to reproduce, and potential impact.

Thank you for helping keep Kintempo safe and local-first.
