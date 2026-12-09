[English](#english) | [한국어](#korean)

<a id="english"></a>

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

> Diagram: TODO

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

---

<a id="korean"></a>

# NajuTravel-server

NajuTravel의 백엔드 API 서버입니다. 프로젝트 소개는 [NajuTravel-client](https://github.com/yechan0616/NajuTravel-client)에서 볼 수 있습니다.

## 기술 스택

| 분류 | 스택 |
| --- | --- |
| 언어 | Kotlin 2.3, Java 25 |
| 프레임워크 | Spring Boot 4.1, Spring Security, Spring Data JPA |
| 데이터베이스 | PostgreSQL 18, Flyway |
| 인프라·배포 | Docker Compose(로컬 PostgreSQL) · 배포: TODO |
| 기타 | springdoc-openapi, Nimbus JOSE, Argon2id(Bouncy Castle), JUnit 5, Testcontainers, ArchUnit, Spotless(ktlint) |

## 아키텍처

> 다이어그램: TODO

Spring Boot 앱 하나가 Expo 모바일 앱과 Next.js 관리자 웹을 함께 받습니다. 코드는 도메인 패키지(`auth`, `user`, `event`, `stamp`, `banner`, `media`)로 나누고, 각 도메인은 `controller → service → repository / entity` 순서로 계층을 나눴습니다. API는 접근 권한에 따라 `public`(인증 없음), 앱 세션(`auth`, `me`), `admin`으로 구분합니다.

## 기술적 특징

- **애플 identity token 검증** — 애플 JWKS로 서명을 확인하고 `iss`, `aud`, `exp`·`iat`, SHA-256 `nonce`까지 서버가 직접 검증합니다. 클라이언트의 로그인 결과를 그대로 믿지 않습니다.
- **불투명 세션 토큰** — 무작위 토큰(앱 `nu_`, 관리자 `na_`)을 발급하고 DB에는 SHA-256 해시만 저장해, DB가 유출돼도 세션을 쓸 수 없게 했습니다.
- **중복 없는 QR 스탬프** — QR에는 추측할 수 없는 코드만 담고 재발급하면 이전 코드는 바로 무효가 됩니다. 같은 QR을 여러 번 찍어도 `on conflict do nothing`으로 기록은 하나만 남습니다.
- **안전한 이미지 업로드** — 확장자가 아니라 파일 내용으로 형식(JPEG, PNG, WebP)을 판별하고, 위치 정보를 포함한 EXIF·XMP 메타데이터를 지우며, 같은 파일은 SHA-256으로 한 번만 저장합니다.
- **계층 규칙 강제** — ArchUnit 테스트로 의존 방향을 한쪽으로 고정하고, 다른 도메인에는 service를 통해서만 접근하게 합니다.

## API 개요

| Method | Endpoint | 설명 |
| --- | --- | --- |
| POST | `/api/v1/auth/apple` | 애플 로그인 |
| GET | `/api/v1/public/events` | 행사 목록 |
| GET | `/api/v1/public/stamps` | 스탬프 장소 목록 |
| GET | `/api/v1/public/banners` | 홈 배너 목록 |
| GET | `/api/v1/me` | 내 프로필 조회 |
| POST | `/api/v1/me/stamps` | QR 코드로 스탬프 수집 |
| POST | `/api/v1/admin/auth/sign-in` | 관리자 로그인 |
| POST | `/api/v1/admin/stamps/{id}/qr-code` | 스탬프 QR 재발급 |
| POST | `/api/v1/admin/assets` | 이미지 업로드 |

전체 명세는 서버 실행 후 `/swagger-ui/index.html`에서 볼 수 있습니다.

## 프로젝트 구조

```
src/main/kotlin/app/yechan/naju
├── domain/      auth, user, event, stamp, banner, media
│   └── <name>/  controller, service, repository, entity, dto, exception
└── global/      보안, 예외 처리, 공통 설정
src/main/resources/db/migration   Flyway 마이그레이션
src/test/kotlin/.../architecture  ArchUnit 규칙
deploy/                           로컬 Docker Compose
```
