# NajuTravel-server

Backend API server for NajuTravel. For the project overview, see [NajuTravel-client](https://github.com/yechan0616/NajuTravel-client).

## Tech Stack

| Category | Stack |
| --- | --- |
| Language | Kotlin 2.3, Java 25 |
| Framework | Spring Boot 4.1, Spring Security, Spring Data JPA |
| Database | PostgreSQL 18, Flyway |
| Infra & Deployment | Docker Compose (local PostgreSQL) · Deployment: TODO |
| Etc. | springdoc-openapi, Nimbus JOSE, Argon2id (Bouncy Castle), JUnit 5, Testcontainers, ArchUnit, Spotless (ktlint) |

## Architecture

A single Spring Boot app serves two clients: the Expo mobile app and the Next.js admin web. The code is split into domain packages (`auth`, `user`, `event`, `stamp`, `banner`, `media`), each layered `controller → service → repository / entity`. APIs are grouped by access level: `public` (no auth), app session (`auth`, `me`), and `admin`.

## Technical Highlights

- **Apple identity token verification** — Checks the signature against Apple's JWKS plus `iss`, `aud`, `exp`/`iat`, and a SHA-256 `nonce`, so the server never trusts a client-side login result.
- **Opaque session tokens** — Issues random tokens (`nu_` for app, `na_` for admin) and stores only their SHA-256 hash, so a leaked DB doesn't leak usable sessions.
- **Idempotent QR stamps** — QR codes carry an unguessable code that is invalidated on reissue; duplicate scans keep a single record via `on conflict do nothing`.
- **Safe image uploads** — Detects the format (JPEG, PNG, WebP) from file contents, strips EXIF/XMP metadata including location, and deduplicates files by SHA-256.
- **Enforced layering** — ArchUnit tests keep dependencies one-way and block cross-domain access except through services.

## API Overview

| Method | Endpoint | Description |
| --- | --- | --- |
| POST | `/api/v1/auth/apple` | Sign in with Apple |
| GET | `/api/v1/public/events` | List events |
| GET | `/api/v1/public/stamps` | List stamp places |
| GET | `/api/v1/public/banners` | List home banners |
| GET | `/api/v1/me` | Get my profile |
| POST | `/api/v1/me/stamps` | Collect a stamp with a QR code |
| POST | `/api/v1/admin/auth/sign-in` | Admin sign-in |
| POST | `/api/v1/admin/stamps/{id}/qr-code` | Reissue a stamp's QR code |
| POST | `/api/v1/admin/assets` | Upload an image |

Full spec: `/swagger-ui/index.html` after starting the server.

## Project Structure

```
src/main/kotlin/app/yechan/naju
├── domain/      auth, user, event, stamp, banner, media
│   └── <name>/  controller, service, repository, entity, dto, exception
└── global/      security, error handling, shared config
src/main/resources/db/migration   Flyway migrations
src/test/kotlin/.../architecture  ArchUnit rules
deploy/                           Local Docker Compose
```

