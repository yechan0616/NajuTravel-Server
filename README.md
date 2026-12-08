# NajuTravel-server

나주 여행 앱(행사 일정, QR 스탬프 투어)의 API 서버입니다.
클라이언트(Expo 앱, 관리자 웹)는 [NajuTravel-client](https://github.com/yechan0616/NajuTravel-client)에 있습니다.

## 기술 스택

| | |
| --- | --- |
| 언어·프레임워크 | Kotlin 2.3, Spring Boot 4.1, Java 25 |
| 데이터 | PostgreSQL 18, Spring Data JPA, Flyway |
| 보안 | Spring Security (Bearer 토큰), Nimbus JOSE (애플 identity token), Argon2id |
| 문서 | springdoc-openapi (`public` / `app` / `admin` 그룹) |
| 품질 | JUnit 5, Testcontainers, ArchUnit, ktlint (Spotless) |

## 구조

```
app.yechan.naju
├── domain/
│   ├── auth     애플 로그인, 관리자 로그인, 세션
│   ├── user     프로필, 탈퇴
│   ├── event    행사 일정
│   ├── stamp    스탬프 카테고리, 스탬프(QR), 수집 기록
│   ├── banner   홈 배너
│   └── media    이미지 업로드·제공
└── global/      보안, 예외 처리(Problem Details), 공통 요청
```

도메인마다 `controller → service → repository / entity` 한 방향으로만 의존합니다. `global`은 `domain`을 모르고, controller는 repository·엔티티를 직접 다루지 않으며, 다른 도메인에는 service로만 접근하고, 도메인 사이에 순환이 없다는 규칙을 ArchUnit 테스트로 지킵니다.

| API | 인증 | 용도 |
| --- | --- | --- |
| `/api/v1/public/**` | 없음 | 행사, 스탬프, 배너, 이미지 |
| `/api/v1/auth/**`, `/api/v1/me/**` | 앱 세션 | 애플 로그인, 프로필, 스탬프 수집 |
| `/api/v1/admin/**` | 관리자 세션 | 콘텐츠 관리, QR 발급 |

## 구현하면서 신경 쓴 것

- **애플 로그인 검증** — identity token의 서명(애플 JWKS), `iss`, `aud`(번들 ID 목록), `exp`·`iat`(시계 오차 60초), `nonce`(앱이 보낸 원문의 SHA-256)를 직접 확인합니다.
- **세션 토큰** — 추측할 수 없는 불투명 토큰(앱 `nu_`, 관리자 `na_` 접두사)을 발급하고 DB에는 SHA-256 해시만 저장합니다. 오래 안 쓴 세션은 매일 정리합니다.
- **관리자 로그인** — 비밀번호는 Argon2id로 저장하고, 5번 틀리면 15분 동안 잠급니다. 실패 기록은 예외로 끝나는 요청에서도 남깁니다.
- **QR 스탬프** — QR에는 추측할 수 없는 코드만 담고, 관리자가 재발급하면 이전 QR은 바로 쓸 수 없습니다. 같은 스탬프를 두 번 찍어도 기록은 하나만 남습니다(`on conflict do nothing`).
- **이미지 업로드** — 확장자가 아니라 파일 내용으로 형식(JPEG, PNG, WebP)과 크기를 확인하고, 다시 인코딩하지 않고 EXIF·XMP 같은 메타데이터(위치 정보 포함)를 지웁니다. 같은 파일은 SHA-256으로 한 번만 저장하고, 어디에도 안 쓰는 이미지는 매일 지웁니다. 제공할 때는 1년 immutable 캐시를 붙입니다.
- **동시 수정** — 관리자 수정 요청은 `revision`을 받아, 그 사이 다른 사람이 바꿨으면 덮어쓰지 않고 충돌로 응답합니다.
- **오류 응답** — 모든 오류를 RFC 9457 Problem Details + 고정된 `code`로 돌려줘서, 클라이언트가 문구를 코드별로 고릅니다.
- **쿼리** — 목록은 fetch join으로 한 번에 읽고, 개수는 집계 쿼리로, 이미지는 ID를 모아 한 번에 조회합니다.

## 실행

Docker와 JDK 25가 필요합니다.

```bash
cp deploy/.env.example deploy/.env   # 첫 관리자 계정 이메일·비밀번호
./gradlew bootRun                    # deploy/compose.local.yaml의 PostgreSQL이 같이 뜹니다
./gradlew check                      # 포맷, 테스트, 아키텍처 규칙
```

API 명세는 실행 후 http://localhost:8080/swagger-ui/index.html 에서 볼 수 있습니다.
