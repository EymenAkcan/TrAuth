# Modrinth Listing Draft - TrAuth

## Basic info

- **Name:** TrAuth
- **Slug:** trauth
- **Summary (max 256):** Lock it down: Argon2id, isolated F3-proof auth room, full pre-login lockdown, crash-safe inventory/XP restore, anti-bot, captcha, per-IP limits, lockouts, titles & sounds, English/Turkish/Russian/Spanish. Paper/Purpur 1.21+.
- **License:** MIT
- **Loaders:** Paper, Purpur
- **Game versions:** 1.21 - 26.3
- **Categories:** Management, Utility

## Description

# TrAuth

Secure authentication for **cracked** (offline-mode) Minecraft servers on Paper/Purpur 1.21+.

## Why TrAuth?

On offline-mode servers anyone can join with any username - TrAuth makes sure only the real owner can play:

- **Argon2id** password hashing (OWASP recommended) - passwords are never stored in plain text
- **Isolated auth room** - while logging in you are moved to a separate void world on an invisible barrier platform, so your real base location can never be leaked (not even via F3)
- **Everything is protected** - inventory, armor, offhand and XP are taken before login and given back afterwards (crash-safe, persisted to disk)
- **Full pre-auth lockdown** - no movement, chat, commands, block breaking, item handling, inventory, damage or portals
- **Multi-language** - English, Turkish, Russian and Spanish; even the command names follow the language (e.g. `/kayit` in Turkish, `/registro` in Spanish)
- Timeout kick, attempt limit with lockout, weak-password blacklist, per-IP account limit and anti-bot join rate limit
- Optional IP session auto-login, math captcha, sounds, big titles and custom join/quit messages (`[+]` green / `[-]` red) - all configurable

## Commands

| Language | Player | Admin |
|---|---|---|
| `en` | `/register`, `/login` | `/authadmin unregister\|forcelogin\|changepassword\|reload` |
| `tr` | `/kayit`, `/giris` (+ `/register`, `/login`) | `/yetkili kayitsil\|zorlagiris\|sifredegistir\|yenile` + `/authadmin ...` |
| `ru` | `/регистрация`, `/вход` (+ `/register`, `/login`) | `/админ удалить\|зайти\|сменитьпароль\|перезагрузить` + `/authadmin ...` |
| `es` | `/registro`, `/entrar` (+ `/register`, `/login`) | `/autadmin desregistrar\|forzarentrada\|cambiarpassword\|recargar` + `/authadmin ...` |

English commands are always registered as a second option. There are no short aliases.

## Permissions

| Permission | Default | Description |
|---|---|---|
| `trauth.admin` | op | Admin commands |
| `trauth.bypass-ip-limit` | op | Bypass the per-IP account limit |
| `trauth.bypass-captcha` | op | Bypass the math captcha |
| `trauth.bypass-anti-bot` | op | Bypass the join rate limit |

## Requirements

- Paper or Purpur **1.21+** (tested on 1.21.11, 26.2 and 26.3)
- Java **21+** (Paper 26.x itself requires Java 25)
- `online-mode=false` (cracked server)

## Changelog

### 1.0.2
- Admin commands are now bilingual: localized names plus English `/authadmin` as a second option
- Russian admin commands: `/админ удалить|зайти|сменитьпароль|перезагрузить`
- Russian player commands: `/регистрация`, `/вход`
- English player commands always available as a second option in every language
- Support Paper/Purpur 1.21+ with a single jar (tested on 1.21.11, 26.2, 26.3)

## Notes

- Changing the language requires a restart.
- `config.yml` is never overwritten by updates.
- First startup needs internet once (Argon2 library download, cached afterwards).
