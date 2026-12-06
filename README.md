# TrAuth

Authentication plugin for **cracked** (offline-mode) Minecraft servers - register/login
with Argon2id password hashing, full pre-auth restrictions and a fully isolated auth room.

## Requirements

- Paper 1.21+ (tested on 1.21.11, 26.2 and 26.3; also runs on Purpur)
- Java 21+ (Paper 26.x itself needs Java 25)
- Cracked / offline-mode server (`online-mode=false`)

> On a premium (online-mode) server the plugin only shows a warning - auth is not needed there.

## Build

```powershell
$env:JAVA_HOME="C:\Program Files\Eclipse Adoptium\jdk-25..."
mvn package
```

The shaded jar is written to `target/TrAuth-1.0.2.jar`.

## Install

1. Drop the jar into `plugins/`
2. Start the server once - `plugins/TrAuth/` with `config.yml` and `lang/` is generated
3. Edit `plugins/TrAuth/config.yml` (language, timeout, limits, ...)
4. Restart

## Commands (per language)

| Language | Player | Admin |
|---|---|---|
| `en` | `/register`, `/login` | `/authadmin unregister\|forcelogin\|changepassword\|reload` |
| `tr` | `/kayit`, `/giris` (+ `/register`, `/login`) | `/yetkili kayitsil\|zorlagiris\|sifredegistir\|yenile` + `/authadmin ...` |
| `ru` | `/регистрация`, `/вход` (+ `/register`, `/login`) | `/админ удалить\|зайти\|сменитьпароль\|перезагрузить` + `/authadmin ...` |
| `es` | `/registro`, `/entrar` (+ `/register`, `/login`) | `/autadmin desregistrar\|forzarentrada\|cambiarpassword\|recargar` + `/authadmin ...` |

The configured language's commands are registered at runtime; the English commands
are always available as a second option. There are no short aliases.

## Features

- Argon2id password hashing (via BouncyCastle, loaded by Paper's library loader)
- Fully isolated void auth world (`trauth_auth`) on an invisible barrier platform - F3 cannot leak the real position
- Inventory + armor + offhand + XP are taken before login and restored afterwards (persisted to disk, crash-safe)
- Full pre-auth restriction: movement, chat, commands, blocks, items, inventories, damage, portals
- Timeout kick, wrong-attempt lockout (3 attempts, persisted), weak-password blacklist
- Max accounts per IP (configurable, bypass permission `trauth.bypass-ip-limit`)
- Anti-bot join rate limit per IP (`anti-bot` config, bypass `trauth.bypass-anti-bot`)
- Math captcha before registration only - `+`, `-`, `×`, `÷` with single-digit numbers (`captcha.enabled`, bypass `trauth.bypass-captcha`)
- Optional IP-based session auto-login (off by default - NAT caveat)
- 4 bundled languages (`en`, `tr`, `ru`, `es`) - add more by dropping a file into `lang/`
- Big on-screen titles + chat messages with sounds, all customizable
- Custom join/quit chat messages (`[+]` green / `[-]` red)
- Automatic `users.yml` backups (last 5) and optional bStats

## Permissions

| Permission | Default | Description |
|---|---|---|
| `trauth.admin` | op | Admin commands |
| `trauth.bypass-ip-limit` | op | Bypass the per-IP account limit |
| `trauth.bypass-captcha` | op | Bypass the math captcha |
| `trauth.bypass-anti-bot` | op | Bypass the join rate limit |

## Language files

Language files are versioned (`lang-version`). When the plugin ships a newer
version, the local file is upgraded automatically and the old one is kept as
`<file>.old`.

## Notes

- Non-ASCII command names (e.g. Cyrillic) work but may not be typeable on every
  client - the English command is always registered as a second option.
- Changing the language requires a restart (command names are registered at startup).
- `config.yml` is never overwritten - new options fall back to their defaults until you add them manually.
- First startup needs internet so Paper can download the Argon2 library (cached afterwards).
