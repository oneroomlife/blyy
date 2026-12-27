# Security Policy

## Supported Versions

We release patches for security vulnerabilities for the following versions:

| Version | Supported          |
| ------- | ------------------ |
| 3.2.x   | :white_check_mark: |
| < 3.2   | :x:                |

## Reporting a Vulnerability

We take the security of BLYY seriously. If you have discovered a security vulnerability, we appreciate your help in disclosing it to us in a responsible manner.

### How to Report

**Please do not report security vulnerabilities through public GitHub issues.**

Instead, please report them via email to: [oneroomlife@users.noreply.github.com](mailto:oneroomlife@users.noreply.github.com)

You should receive a response within 48 hours. If for some reason you do not, please follow up via email to ensure we received your original message.

### What to Include

Please include the following information in your report:

- Type of issue (e.g. buffer overflow, SQL injection, cross-site scripting, etc.)
- Full paths of source file(s) related to the manifestation of the issue
- The location of the affected source code (tag/branch/commit or direct URL)
- Any special configuration required to reproduce the issue
- Step-by-step instructions to reproduce the issue
- Proof-of-concept or exploit code (if possible)
- Impact of the issue, including how an attacker might exploit it

### Our Commitment

- We will acknowledge your email within 48 hours
- We will send a more detailed response within 96 hours indicating the next steps
- We will keep you informed of the progress towards a fix
- We may ask for additional information or guidance

### Disclosure Policy

- We ask that you give us a reasonable amount of time to fix the issue before publishing it
- We will credit you for the discovery (unless you prefer to remain anonymous)

## Security Best Practices

When using BLYY:

- Only download the app from official sources
- Keep your Android system updated
- Do not share API keys, game UIDs, chat content, or other sensitive data in public issues, screenshots, exported backups, or diagnostic packages
- Review [PRIVACY.md](PRIVACY.md) before using AI chat, backups, or the game assistant
- Report any suspicious behavior

## Known Security Considerations

- The app fetches public data from 碧蓝航线 Wiki, GameKee and the Bilibili game assistant API. When you use the assistant, your game UID and server ID are sent to `le3-api.game.bilibili.com` (`AssistantRepository.kt`).
- 啾信 (AI chat) sends prompts, long-term memory summaries, recent messages and your API key to the OpenAI-compatible endpoint you configure. The developer does not operate an intermediate server (`JiuxinApiRepository.kt`).
- Update checks contact GitHub (`AppUpdateChecker.kt`). The app also fetches public JSON configuration from raw.githubusercontent.com, jsDelivr and Gitee (`RemoteConfigFetcher.kt`); these services receive normal network metadata such as IP address, time and User-Agent.
- There is no account system, advertising SDK, analytics SDK, or remote crash-reporting SDK. Logs and crash records stay in the app's private storage unless you explicitly export and share a diagnostic package (`util/diagnostics/`). The package's DataStore snapshot is only partially redacted and can contain short plaintext values such as nicknames, prompts, memories, or very short chat payloads; review [PRIVACY.md](PRIVACY.md) before sharing.
- API keys, AI API configurations, the AI chat session list (`ai_chat_sessions`, which includes per-session prompts and API-key copies), 啾信 presets and game UID/server are encrypted with AES-256-GCM via Android Keystore. If Keystore is unavailable, encryption falls back to plaintext; chat message bodies (`ai_session_msgs_*`), long-term memories, persona configurations, the default system prompt, current-session IDs and ordering, nicknames and playback sessions are stored in plaintext (`SecretCipher.kt`, `PlayerSettingsDataStore.kt`).
- Android system backup is allowed (`android:allowBackup="true"`). The backup rules exclude only the DataStore file, so Room data, shared preferences, files and app-specific external files may be included in device/cloud backup depending on the device and user settings (`AndroidManifest.xml`, `res/xml/backup_rules.xml`).
- Backups produced by the app are unencrypted JSON and are enabled by default for automatic local backups. They exclude API keys, API configurations, the AI chat session list and message bodies, 啾信 presets, game UID/server, icon paths and cache/backup state, but include preferences such as nickname, AI endpoint URLs, the default system prompt, persona configurations, long-term memories, current-session ID and session ordering (`BackupManager.kt`, `PlayerSettingsDataStore.kt`).
- See [PRIVACY.md](PRIVACY.md) for the full data map, recipients, retention and deletion methods, each linked to source locations.

---

Thank you for helping keep BLYY and our users safe!
