package app.yechan.naju.domain.banner

import app.yechan.naju.domain.media.service.MediaAssets
import app.yechan.naju.support.Images
import app.yechan.naju.support.IntegrationTest
import app.yechan.naju.support.asAdmin
import org.hamcrest.Matchers.hasSize
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlin.test.assertEquals

class BannerApiTest : IntegrationTest() {
    @Autowired
    private lateinit var assets: MediaAssets

    private val today: LocalDate = LocalDate.now(ZoneId.of("Asia/Seoul"))

    @Test
    fun `공개 배너는 공개되고 오늘이 기간 안인 것만 순서대로 준다`() {
        val image = image()
        create(mapOf("title" to "상시", "imageId" to image))
        create(mapOf("title" to "기간 중", "imageId" to image, "startsOn" to today, "endsOn" to today))
        create(mapOf("title" to "끝남", "imageId" to image, "endsOn" to today.minusDays(1)))
        create(mapOf("title" to "예정", "imageId" to image, "startsOn" to today.plusDays(1)))
        create(mapOf("title" to "비공개", "imageId" to image, "isVisible" to false))

        mockMvc.get("/api/v1/public/banners").andExpect {
            status { isOk() }
            jsonPath("$", hasSize<Any>(2))
            jsonPath("$[0].title") { value("상시") }
            jsonPath("$[1].title") { value("기간 중") }
            jsonPath("$[0].image.id") { value(image.toString()) }
        }
    }

    @Test
    fun `링크는 https 주소만 허용한다`() {
        val image = image()
        listOf(
            "http://naju.go.kr",
            "javascript:alert(1)",
            "https:///evil",
            "https://\\evil",
            "https://a b",
            "https://a\u0000b",
        ).forEach { url ->
            save(mapOf("title" to "x", "imageId" to image, "linkUrl" to url)).andExpect {
                status { isBadRequest() }
                jsonPath("$.errors[0].field") { value("linkUrl") }
            }
        }
        save(mapOf("title" to "x", "imageId" to image, "linkUrl" to "https://www.naju.go.kr/tour")).andExpect {
            status { isCreated() }
        }
    }

    @Test
    fun `이미지가 없거나 존재하지 않으면 실패하고, 기간이 거꾸로면 BANNER_PERIOD_INVALID를 반환한다`() {
        save(mapOf("title" to "x")).andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_INPUT") }
        }
        save(mapOf("title" to "x", "imageId" to UUID.randomUUID())).andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("ASSET_NOT_FOUND") }
        }
        save(
            mapOf("title" to "x", "imageId" to image(), "startsOn" to today, "endsOn" to today.minusDays(1)),
        ).andExpect {
            jsonPath("$.code") { value("BANNER_PERIOD_INVALID") }
        }
    }

    @Test
    fun `순서를 바꾸면 공개 목록 순서도 바뀌고, 수정은 revision을 확인한다`() {
        val image = image()
        val first = create(mapOf("title" to "첫째", "imageId" to image))
        val second = create(mapOf("title" to "둘째", "imageId" to image))

        mockMvc
            .put("/api/v1/admin/banners/order") {
                with(asAdmin())
                contentType = MediaType.APPLICATION_JSON
                content = json.writeValueAsString(mapOf("ids" to listOf(second, first)))
            }.andExpect { status { isNoContent() } }
        mockMvc.get("/api/v1/public/banners").andExpect { jsonPath("$[0].title") { value("둘째") } }

        update(first, mapOf("title" to "첫째 (수정)", "imageId" to image, "revision" to 0)).andExpect {
            status { isOk() }
            jsonPath("$.revision") { value(1) }
        }
        update(first, mapOf("title" to "늦은 수정", "imageId" to image, "revision" to 0)).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("BANNER_REVISION_CONFLICT") }
        }
    }

    @Test
    fun `배너가 쓰는 이미지는 정리 작업에서 지우지 않는다`() {
        val image = image()
        create(mapOf("title" to "x", "imageId" to image))

        assertEquals(0, assets.deleteUnusedCreatedBefore(Instant.now().plusSeconds(1)))
    }

    private fun image(): UUID = assets.upload(Images.encode("png", 20, 10)).asset.id

    private fun create(body: Map<String, Any?>): UUID {
        val result = save(body).andExpect { status { isCreated() } }.andReturn()
        return UUID.fromString(json.readTree(result.response.contentAsString).get("id").asString())
    }

    private fun save(body: Map<String, Any?>) =
        mockMvc.post("/api/v1/admin/banners") {
            with(asAdmin())
            contentType = MediaType.APPLICATION_JSON
            content = json.writeValueAsString(body)
        }

    private fun update(
        id: UUID,
        body: Map<String, Any?>,
    ) = mockMvc.put("/api/v1/admin/banners/$id") {
        with(asAdmin())
        contentType = MediaType.APPLICATION_JSON
        content = json.writeValueAsString(body)
    }
}
