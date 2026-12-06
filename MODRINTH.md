# Modrinth Listing - TrAuth

- **Summary:** Lock it down: Argon2id, F3-proof auth room, full pre-login lockdown, crash-safe inventory/XP restore, anti-bot, captcha, per-IP limits, 4 languages. Paper/Purpur 1.21+.
- **Loaders:** Paper, Purpur
- **Game versions:** 1.21 - 26.3
- **License:** MIT
- **Categories:** Management, Utility
- **Links:** Source: https://github.com/EymenAkcan/TrAuth · bStats: https://bstats.org/plugin/bukkit/TrAuth/35900

---

# TrAuth

Secure authentication for Minecraft servers running on Paper/Purpur 1.21+.

On cracked servers anyone can join with any username. TrAuth makes sure only the
real owner can play - Argon2id security, an isolated auth room and full lockdown
until the player proves their identity.

> **Türkçe**
>
> Paper/Purpur 1.21+ üzerinde çalışan Minecraft sunucuları için güvenli kimlik doğrulama.
> Crack sunucularda herkes herhangi bir kullanıcı adıyla girebilir. TrAuth, sadece gerçek
> sahibin oynayabildiğinden emin olur - Argon2id güvenliği, izole auth odası ve oyuncu
> kimliğini kanıtlayana kadar tam kısıtlama.

## Compatibility / Uyumluluk

- **Paper and Purpur 1.21+** - a single jar for all versions
- Java **21+** (Paper 26.x requires Java 25 to run)

> **Türkçe**
>
> - **Paper ve Purpur 1.21+** - tüm sürümler için tek jar
> - Java **21+** (Paper 26.x çalışmak için Java 25 gerekli)

## Features / Özellikler

- **Argon2id** password hashing (OWASP recommended) - passwords are never stored in plain text
- **Isolated auth room** - while logging in you are teleported to a separate void world on an invisible barrier platform; your real base location can never leak (not even via F3)
- **Everything is protected** - inventory, armor, offhand and XP are taken before login and given back afterwards (crash-safe, persisted to disk)
- **Full pre-login lockdown** - no movement, chat, commands, block breaking, item usage, inventory, damage or portals
- **Multi-language** - English, Turkish, Russian and Spanish; even command names change with the language (e.g. `/kayit` in Turkish, `/registro` in Spanish). English commands always work as a second option.
- Timeout kick, attempt limit + lockout, weak password blacklist, per-IP account limit and anti-bot join rate limit
- Optional IP session auto-login, math captcha, sounds, big titles and custom join/quit messages (`[+]` green / `[-]` red) - all configurable

> **Türkçe**
>
> - **Argon2id** şifre hash'leme (OWASP önerisi) - şifreler asla düz metin saklanmaz
> - **İzole auth odası** - giriş sırasında ayrı bir void dünyasına, görünmez barrier platforma ışınlanırsın; gerçek üs konumun asla sızmaz (F3 ile bile)
> - **Her şey korunur** - envanter, zırh, offhand ve XP giriş öncesi alınır, sonrasında geri verilir (çökme güvenli, diske yazılır)
> - **Giriş öncesi tam kısıtlama** - hareket, chat, komutlar, blok kırma, item kullanımı, envanter, hasar ve portal yok
> - **Çok dilli** - İngilizce, Türkçe, Rusça ve İspanyolca; komut adları bile dile göre değişir (örn. Türkçede `/kayit`, İspanyolcada `/registro`). İngilizce komutlar her zaman ikinci seçenek olarak çalışır.
> - Timeout kick, deneme limiti + kilitlenme, zayıf şifre kara listesi, IP başına hesap limiti ve anti-bot giriş hız limiti
> - Opsiyonel IP session otomatik giriş, matematik captcha, sesler, büyük title'lar ve özel join/quit mesajları (`[+]` yeşil / `[-]` kırmızı) - hepsi ayarlanabilir

## Commands / Komutlar

| Language / Dil | Player / Oyuncu | Admin |
|---|---|---|
| `en` | `/register`, `/login` | `/authadmin <unregister\|forcelogin\|changepassword\|reload>` |
| `tr` | `/kayit`, `/giris` (+ `/register`, `/login`) | `/yetkili <kayitsil\|zorlagiris\|sifredegistir\|yenile>` + `/authadmin ...` |
| `ru` | `/регистрация`, `/вход` (+ `/register`, `/login`) | `/админ <удалить\|зайти\|сменитьпароль\|перезагрузить>` + `/authadmin ...` |
| `es` | `/registro`, `/entrar` (+ `/register`, `/login`) | `/autadmin <desregistrar\|forzarentrada\|cambiarpassword\|recargar>` + `/authadmin ...` |

## Permissions / İzinler

| Permission / İzin | Default / Varsayılan | Description / Açıklama |
|---|---|---|
| `trauth.admin` | op | Admin commands / Admin komutları |
| `trauth.bypass-ip-limit` | op | Bypass the per-IP account limit / IP başına hesap limitini atla |
| `trauth.bypass-captcha` | op | Bypass the math captcha / Matematik captcha'yı atla |
| `trauth.bypass-anti-bot` | op | Bypass the join rate limit / Giriş hız limitini atla |

## Installation / Kurulum

1. Drop the jar into `plugins/`
2. Start the server once - `plugins/TrAuth/` with `config.yml` and `lang/` is generated
3. Edit `plugins/TrAuth/config.yml` (language, timeout, limits, ...)
4. Restart

> **Türkçe**
>
> 1. Jar'ı `plugins/` klasörüne at
> 2. Sunucuyu bir kez başlat - `plugins/TrAuth/` içinde `config.yml` ve `lang/` oluşur
> 3. `plugins/TrAuth/config.yml`'i düzenle (dil, timeout, limitler...)
> 4. Yeniden başlat

## Live Stats / Canlı İstatistikler

![bStats](https://bstats.org/signatures/bukkit/TrAuth.svg)

## Notes / Notlar

- The auth room is a separate void world (`trauth_auth`) - players return to their exact position after login.
- Language files are versioned and update automatically (the old file is kept as `.old`).
- `config.yml` is never overwritten by updates.

> **Türkçe**
>
> - Auth odası ayrı bir void dünyadır (`trauth_auth`) - oyuncular girişten sonra tam konumlarına döner.
> - Dil dosyaları sürümlüdür ve otomatik güncellenir (eski dosya `.old` olarak saklanır).
> - `config.yml` güncellemelerle asla üzerine yazılmaz.
