package app.yechan.naju.domain.auth

import app.yechan.naju.domain.auth.service.Administrators
import app.yechan.naju.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdminSignInApiTest : IntegrationTest() {
    @Autowired
    private lateinit var administrators: Administrators

    @Test
    fun `관리자는 이메일 대소문자와 상관없이 로그인하고 토큰으로 관리 API를 쓴다`() {
        administrators.createIfNone("Admin@Naju.dev", PASSWORD)

        val token = token(signIn("  ADMIN@naju.dev ", PASSWORD).andExpect { status { isOk() } })

        assertTrue(token.startsWith("na_"))
        mockMvc.get("/api/v1/admin/me") { header(HttpHeaders.AUTHORIZATION, "Bearer $token") }.andExpect {
            status { isOk() }
            jsonPath("$.email") { value("admin@naju.dev") }
        }
        mockMvc
            .get("/api/v1/admin/events") {
                header(HttpHeaders.AUTHORIZATION, "Bearer $token")
            }.andExpect { status { isOk() } }
        mockMvc
            .get(
                "/api/v1/me",
            ) { header(HttpHeaders.AUTHORIZATION, "Bearer $token") }
            .andExpect { status { isForbidden() } }
    }

    @Test
    fun `없는 이메일과 틀린 비밀번호는 같은 AUTH_SIGN_IN_FAILED를 반환한다`() {
        administrators.createIfNone("admin@naju.dev", PASSWORD)

        listOf("nobody@naju.dev" to PASSWORD, "admin@naju.dev" to "wrong-password-123").forEach { (email, password) ->
            signIn(email, password).andExpect {
                status { isUnauthorized() }
                jsonPath("$.code") { value("AUTH_SIGN_IN_FAILED") }
            }
        }
    }

    @Test
    fun `5번 틀리면 맞는 비밀번호도 거부한다`() {
        administrators.createIfNone("admin@naju.dev", PASSWORD)

        repeat(5) { signIn("admin@naju.dev", "wrong-password-123").andExpect { status { isUnauthorized() } } }

        signIn("admin@naju.dev", PASSWORD).andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("AUTH_SIGN_IN_FAILED") }
        }
        assertEquals(
            1,
            jdbc.queryForObject("select count(*) from administrator where locked_until > now()", Int::class.java),
        )
    }

    @Test
    fun `로그아웃하면 관리자 토큰을 더 이상 쓸 수 없다`() {
        administrators.createIfNone("admin@naju.dev", PASSWORD)
        val token = token(signIn("admin@naju.dev", PASSWORD))

        mockMvc.post("/api/v1/admin/auth/sign-out") { header(HttpHeaders.AUTHORIZATION, "Bearer $token") }.andExpect {
            status { isNoContent() }
        }
        mockMvc
            .get("/api/v1/admin/me") {
                header(HttpHeaders.AUTHORIZATION, "Bearer $token")
            }.andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `첫 관리자는 한 명만 만들고, 비밀번호는 12자 이상이어야 한다`() {
        assertTrue(administrators.createIfNone("first@naju.dev", PASSWORD))
        assertFalse(administrators.createIfNone("second@naju.dev", PASSWORD))
        assertFailsWith<IllegalArgumentException> { administrators.createIfNone("x@naju.dev", "short") }
        assertEquals(1, jdbc.queryForObject("select count(*) from administrator", Int::class.java))
        assertFalse(
            jdbc
                .queryForObject(
                    "select password_hash from administrator",
                    String::class.java,
                ).orEmpty()
                .contains(PASSWORD),
        )
    }

    private fun signIn(
        email: String,
        password: String,
    ) = mockMvc.post("/api/v1/admin/auth/sign-in") {
        contentType = MediaType.APPLICATION_JSON
        content = json.writeValueAsString(mapOf("email" to email, "password" to password))
    }

    private fun token(result: org.springframework.test.web.servlet.ResultActionsDsl): String =
        json.readTree(result.andReturn().response.contentAsString).get("token").asString()

    private companion object {
        const val PASSWORD = "correct-horse-battery"
    }
}
