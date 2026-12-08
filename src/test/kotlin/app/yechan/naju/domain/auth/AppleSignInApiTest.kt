package app.yechan.naju.domain.auth

import app.yechan.naju.support.FakeApple
import app.yechan.naju.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppleSignInApiTest : IntegrationTest() {
    @Test
    fun `처음 로그인하면 사용자를 만들고 토큰으로 내 정보를 볼 수 있다`() {
        val response =
            signIn(
                FakeApple.token(email = "x@privaterelay.appleid.com"),
                fullName =
                    mapOf(
                        "familyName" to "김",
                        "givenName" to "나주",
                    ),
            ).andExpect {
                status { isOk() }
                header { string(HttpHeaders.CACHE_CONTROL, "no-store") }
                jsonPath("$.isNewUser") { value(true) }
                jsonPath("$.user.nickname") { value("김나주") }
                jsonPath("$.user.email") { value("x@privaterelay.appleid.com") }
            }.andReturn()
        val token = json.readTree(response.response.contentAsString).get("token").asString()

        assertTrue(token.startsWith("nu_"))
        mockMvc
            .get("/api/v1/me") { header(HttpHeaders.AUTHORIZATION, "Bearer $token") }
            .andExpect { jsonPath("$.nickname") { value("김나주") } }
        assertEquals(
            0,
            jdbc.queryForObject(
                "select count(*) from user_session where token_hash = convert_to(?, 'UTF8')",
                Int::class.java,
                token,
            ),
        )
    }

    @Test
    fun `같은 애플 계정으로 다시 로그인하면 같은 사용자이고 isNewUser는 false다`() {
        val first = userId(signIn(FakeApple.token(subject = "sub-1")))
        val again = signIn(FakeApple.token(subject = "sub-1")).andExpect { jsonPath("$.isNewUser") { value(false) } }

        assertEquals(first, userId(again))
    }

    @Test
    fun `aud, iss, nonce, 만료, 서명 중 하나라도 틀리면 AUTH_APPLE_TOKEN_INVALID를 반환한다`() {
        listOf(
            FakeApple.token(audience = "host.exp.Exponent"),
            FakeApple.token(issuer = "https://evil.example"),
            FakeApple.token(nonce = FakeApple.hash("other-nonce-0123456789")),
            FakeApple.token(expiresAt = Instant.now().minusSeconds(120)),
            FakeApple.token(signingKeys = FakeApple.generate()),
            "not-a-jwt",
        ).forEach { token ->
            signIn(token).andExpect {
                status { isUnauthorized() }
                jsonPath("$.code") { value("AUTH_APPLE_TOKEN_INVALID") }
            }
        }
        assertEquals(0, jdbc.queryForObject("select count(*) from app_user", Int::class.java))
    }

    @Test
    fun `rawNonce가 너무 짧으면 INVALID_INPUT을 반환한다`() {
        signIn(FakeApple.token(), rawNonce = "short").andExpect {
            status { isBadRequest() }
            jsonPath("$.errors[0].field") { value("rawNonce") }
        }
    }

    @Test
    fun `로그아웃하면 그 토큰은 더 이상 쓸 수 없다`() {
        val token = token(signIn(FakeApple.token()))

        mockMvc.post("/api/v1/auth/sign-out") { header(HttpHeaders.AUTHORIZATION, "Bearer $token") }.andExpect {
            status { isNoContent() }
        }
        mockMvc.get("/api/v1/me") { header(HttpHeaders.AUTHORIZATION, "Bearer $token") }.andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `오래 쓰지 않은 세션과 만료된 세션은 거부한다`() {
        val idle = token(signIn(FakeApple.token(subject = "idle")))
        val expired = token(signIn(FakeApple.token(subject = "expired")))
        jdbc.update(
            "update user_session set last_used_at = now() - interval '31 days' where user_id = (select id from app_user where apple_user_id = 'idle')",
        )
        jdbc.update(
            "update user_session set expires_at = now() - interval '1 second' where user_id = (select id from app_user where apple_user_id = 'expired')",
        )

        listOf(idle, expired).forEach { token ->
            mockMvc.get("/api/v1/me") { header(HttpHeaders.AUTHORIZATION, "Bearer $token") }.andExpect {
                status { isUnauthorized() }
            }
        }
    }

    @Test
    fun `사용자 토큰으로 관리 API를 호출하면 403을 반환한다`() {
        val token = token(signIn(FakeApple.token()))

        mockMvc.get("/api/v1/admin/events") { header(HttpHeaders.AUTHORIZATION, "Bearer $token") }.andExpect {
            status { isForbidden() }
        }
    }

    @Test
    fun `탈퇴하면 세션도 함께 사라진다`() {
        val token = token(signIn(FakeApple.token()))

        mockMvc
            .delete("/api/v1/me") {
                header(HttpHeaders.AUTHORIZATION, "Bearer $token")
            }.andExpect { status { isNoContent() } }

        assertEquals(0, jdbc.queryForObject("select count(*) from user_session", Int::class.java))
        mockMvc
            .get("/api/v1/me") {
                header(HttpHeaders.AUTHORIZATION, "Bearer $token")
            }.andExpect { status { isUnauthorized() } }
    }

    private fun signIn(
        identityToken: String,
        rawNonce: String = FakeApple.RAW_NONCE,
        fullName: Map<String, String>? = null,
    ) = mockMvc.post("/api/v1/auth/apple") {
        contentType = MediaType.APPLICATION_JSON
        content =
            json.writeValueAsString(
                mapOf(
                    "identityToken" to identityToken,
                    "rawNonce" to rawNonce,
                    "fullName" to fullName,
                ),
            )
    }

    private fun token(result: org.springframework.test.web.servlet.ResultActionsDsl): String =
        json.readTree(result.andReturn().response.contentAsString).get("token").asString()

    private fun userId(result: org.springframework.test.web.servlet.ResultActionsDsl): String =
        json
            .readTree(result.andReturn().response.contentAsString)
            .get("user")
            .get("id")
            .asString()
}
