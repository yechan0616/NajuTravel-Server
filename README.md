# NajuTravel-server

나주 여행 앱(행사 일정, QR 스탬프 투어)의 API 서버입니다.

- Kotlin 2.3, Spring Boot 4.1, Java 25
- PostgreSQL 18, Flyway

## 실행

Docker와 JDK 25가 필요합니다.

```bash
./gradlew bootRun   # deploy/compose.local.yaml의 PostgreSQL이 같이 뜹니다
./gradlew check     # 포맷, 테스트, 아키텍처 규칙
```

API 명세는 실행 후 http://localhost:8080/swagger-ui/index.html 에서 볼 수 있습니다.
