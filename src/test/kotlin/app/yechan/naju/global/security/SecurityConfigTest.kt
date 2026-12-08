package app.yechan.naju.global.security

import app.yechan.naju.support.ADMIN_TOKEN
import app.yechan.naju.support.ProbeController
import app.yechan.naju.support.USER_TOKEN
import app.yechan.naju.support.WebLayerTestConfig
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.options
import org.springframework.test.web.servlet.post

@WebMvcTest(controllers = [ProbeController::class])
@ActiveProfiles("test")
@Import(WebLayerTestConfig::class)
class SecurityConfigTest(
    @Autowired private val mockMvc: MockMvc,
) {
    @Test
    fun `me API는 토큰이 없으면 Problem Details 401을 반환한다`() {
        mockMvc.get("/api/v1/me/probe").andExpect {
            status { isUnauthorized() }
            content { contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.code") { value("UNAUTHORIZED") }
        }
    }

    @Test
    fun `사용자 토큰으로 me API를 호출할 수 있다`() {
        mockMvc
            .get("/api/v1/me/probe") {
                header(HttpHeaders.AUTHORIZATION, "Bearer $USER_TOKEN")
            }.andExpect {
                status { isOk() }
            }
    }

    @Test
    fun `알 수 없는 토큰과 Bearer가 아닌 헤더는 인증되지 않는다`() {
        listOf("Bearer unknown", "Bearer ", "Basic $USER_TOKEN", USER_TOKEN).forEach { value ->
            mockMvc
                .get("/api/v1/me/probe") {
                    header(HttpHeaders.AUTHORIZATION, value)
                }.andExpect {
                    status { isUnauthorized() }
                }
        }
    }

    @Test
    fun `사용자 토큰으로 admin API를 호출하면 403을 반환한다`() {
        mockMvc
            .post("/api/v1/admin/probe") {
                header(HttpHeaders.AUTHORIZATION, "Bearer $USER_TOKEN")
                contentType = MediaType.APPLICATION_JSON
                content = """{"title":"x"}"""
            }.andExpect {
                status { isForbidden() }
                jsonPath("$.code") { value("FORBIDDEN") }
            }
    }

    @Test
    fun `관리자 토큰으로 me API를 호출하면 403을 반환한다`() {
        mockMvc
            .get("/api/v1/me/probe") {
                header(HttpHeaders.AUTHORIZATION, "Bearer $ADMIN_TOKEN")
            }.andExpect {
                status { isForbidden() }
            }
    }

    @Test
    fun `관리자 토큰으로 admin API를 호출할 수 있다`() {
        mockMvc
            .post("/api/v1/admin/probe") {
                header(HttpHeaders.AUTHORIZATION, "Bearer $ADMIN_TOKEN")
                contentType = MediaType.APPLICATION_JSON
                content = """{"title":"x"}"""
            }.andExpect {
                status { isOk() }
            }
    }

    @Test
    fun `public 경로라도 GET 이외의 메서드는 인증이 필요하다`() {
        mockMvc.post("/api/v1/public/probe/business").andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `정해지지 않은 경로는 관리자 토큰이 있어도 거부한다`() {
        mockMvc
            .get("/api/v1/other") {
                header(HttpHeaders.AUTHORIZATION, "Bearer $ADMIN_TOKEN")
            }.andExpect {
                status { isForbidden() }
            }
    }

    @Test
    fun `CORS preflight는 허용하지 않는다`() {
        mockMvc
            .options("/api/v1/public/probe/business") {
                header(HttpHeaders.ORIGIN, "https://evil.example")
                header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
            }.andExpect {
                header { doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN) }
            }
    }

    @Test
    fun `보안 헤더가 기본으로 포함된다`() {
        mockMvc.get("/api/v1/public/probe/business").andExpect {
            header { string("X-Content-Type-Options", "nosniff") }
            header { exists("X-Frame-Options") }
        }
    }
}
