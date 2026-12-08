package app.yechan.naju

import app.yechan.naju.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get

class NajuApplicationTests : IntegrationTest() {
    @Test
    fun `헬스 체크는 인증 없이 UP을 반환한다`() {
        mockMvc.get("/actuator/health").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("UP") }
        }
    }

    @Test
    fun `me와 admin 경로는 토큰 없이 401을 반환한다`() {
        listOf("/api/v1/me", "/api/v1/admin/events").forEach { path ->
            mockMvc.get(path).andExpect {
                status { isUnauthorized() }
                jsonPath("$.code") { value("UNAUTHORIZED") }
            }
        }
    }

    @Test
    fun `OpenAPI 명세는 Kotlin 이름과 null 여부를 그대로 반영한다`() {
        mockMvc.get("/v3/api-docs").andExpect {
            status { isOk() }
            jsonPath("$.components.schemas.AdminEventResponse.properties.isVisible") { exists() }
            jsonPath("$.components.schemas.AdminEventResponse.properties.visible") { doesNotExist() }
            jsonPath(
                "$.components.schemas.UserSessionResponse.required",
            ) { value(org.hamcrest.Matchers.hasItem("isNewUser")) }
            jsonPath("$.components.schemas.EventResponse.required") {
                value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem("location")))
            }
        }
    }

    @Test
    fun `test 프로필에서는 OpenAPI 명세를 그룹별로 제공한다`() {
        listOf("public", "app", "admin").forEach { group ->
            mockMvc.get("/v3/api-docs/$group").andExpect {
                status { isOk() }
            }
        }
    }
}
