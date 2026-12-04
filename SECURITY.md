# Security Policy

## Supported versions
Only the latest release receives fixes.

## Reporting a vulnerability
Please **don't open a public issue**. Use GitHub's private reporting instead: **Security → Report a vulnerability** on this repository.
We aim to reply within 7 days and to ship a fix or mitigation within 30 days for confirmed issues.

## Scope notes
- Notes are stored only on the device: Android app-private SQLite, and iOS Application Support with file protection.
- Shared files are written to the app's cache/temporary folder and served read-only to the app you choose.
- Speech is processed by the phone's own speech service (Google on most Android phones, Apple on iOS). Their handling of audio is governed by those providers' policies.
