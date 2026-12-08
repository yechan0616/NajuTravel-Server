package app.yechan.naju.domain.event

import app.yechan.naju.domain.media.service.MediaAssets
import app.yechan.naju.support.Images
import app.yechan.naju.support.IntegrationTest
import app.yechan.naju.support.asAdmin
import app.yechan.naju.support.asUser
import org.hamcrest.Matchers.hasSize
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals

class EventApiTest : IntegrationTest() {
    @Autowired
    private lateinit var assets: MediaAssets

    @Test
    fun `공개 목록은 기간과 겹치는 공개 행사만 시작일 순으로 준다`() {
        create(title = "영산포 홍어축제", startsOn = "2025-05-23", endsOn = "2025-05-25")
        create(title = "해맞이", startsOn = "2025-01-01", endsOn = "2025-01-01")
        create(title = "정원페스티벌", startsOn = "2025-05-01", endsOn = "2025-05-31")
        create(title = "비공개 행사", startsOn = "2025-05-24", endsOn = "2025-05-24", isVisible = false)

        mockMvc.get("/api/v1/public/events?from=2025-05-19&to=2025-05-25").andExpect {
            status { isOk() }
            jsonPath("$", hasSize<Any>(2))
            jsonPath("$[0].title") { value("정원페스티벌") }
            jsonPath("$[1].title") { value("영산포 홍어축제") }
            jsonPath("$[1].startsOn") { value("2025-05-23") }
            jsonPath("$[0].isVisible") { doesNotExist() }
        }
    }

    @Test
    fun `조회 범위가 거꾸로면 EVENT_RANGE_INVALID, 62일을 넘으면 EVENT_RANGE_TOO_LONG을 반환한다`() {
        mockMvc.get("/api/v1/public/events?from=2025-05-02&to=2025-05-01").andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("EVENT_RANGE_INVALID") }
        }
        mockMvc.get("/api/v1/public/events?from=2025-01-01&to=2025-03-05").andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("EVENT_RANGE_TOO_LONG") }
        }
        mockMvc.get("/api/v1/public/events?from=2025-01-01&to=2025-03-04").andExpect { status { isOk() } }
        mockMvc.get("/api/v1/public/events?from=2025-01-01").andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_INPUT") }
        }
    }

    @Test
    fun `관리자는 행사를 만들고 이미지와 함께 조회할 수 있다`() {
        val imageId = assets.upload(Images.encode("png", 12, 6)).asset.id

        val id = create(title = "  나주영산강축제  ", startsOn = "2025-10-08", endsOn = "2025-10-12", imageId = imageId)

        mockMvc
            .get("/api/v1/admin/events/$id") { with(asAdmin()) }
            .andExpect {
                status { isOk() }
                jsonPath("$.title") { value("나주영산강축제") }
                jsonPath("$.image.id") { value(imageId.toString()) }
                jsonPath("$.image.width") { value(12) }
                jsonPath("$.isVisible") { value(true) }
                jsonPath("$.revision") { value(0) }
            }
    }

    @Test
    fun `종료일이 시작일보다 빠르면 EVENT_PERIOD_INVALID, 제목이 비면 INVALID_INPUT을 반환한다`() {
        post(body(title = "x", startsOn = "2025-04-05", endsOn = "2025-04-04")).andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("EVENT_PERIOD_INVALID") }
        }
        post(body(title = " ", startsOn = "2025-04-04", endsOn = "2025-04-04")).andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_INPUT") }
            jsonPath("$.errors[0].field") { value("title") }
        }
        post(body(title = "x".repeat(101), startsOn = "2025-04-04", endsOn = "2025-04-04")).andExpect {
            jsonPath("$.code") { value("INVALID_INPUT") }
        }
    }

    @Test
    fun `없는 이미지를 지정하면 ASSET_NOT_FOUND를 반환한다`() {
        post(body(title = "x", startsOn = "2025-04-04", endsOn = "2025-04-04", imageId = UUID.randomUUID())).andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("ASSET_NOT_FOUND") }
        }
    }

    @Test
    fun `수정은 마지막으로 읽은 revision이 같을 때만 반영되고 revision을 올린다`() {
        val id = create(title = "마라톤", startsOn = "2025-04-06", endsOn = "2025-04-06")

        put(id, body(title = "영산강마라톤", startsOn = "2025-04-06", endsOn = "2025-04-06", revision = 0)).andExpect {
            status { isOk() }
            jsonPath("$.title") { value("영산강마라톤") }
            jsonPath("$.revision") { value(1) }
        }
        put(id, body(title = "늦은 수정", startsOn = "2025-04-06", endsOn = "2025-04-06", revision = 0)).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("EVENT_REVISION_CONFLICT") }
        }
        put(id, body(title = "revision 없음", startsOn = "2025-04-06", endsOn = "2025-04-06")).andExpect {
            status { isBadRequest() }
            jsonPath("$.errors[0].field") { value("revision") }
        }
    }

    @Test
    fun `삭제한 행사는 EVENT_NOT_FOUND를 반환한다`() {
        val id = create(title = "x", startsOn = "2025-04-04", endsOn = "2025-04-04")

        mockMvc.delete("/api/v1/admin/events/$id") { with(asAdmin()) }.andExpect { status { isNoContent() } }

        mockMvc.get("/api/v1/admin/events/$id") { with(asAdmin()) }.andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("EVENT_NOT_FOUND") }
        }
    }

    @Test
    fun `관리 목록은 기간으로 거르고 페이지로 나눈다`() {
        (1..3).forEach { create(title = "4월 $it", startsOn = "2025-04-0$it", endsOn = "2025-04-0$it") }
        create(title = "7월", startsOn = "2025-07-01", endsOn = "2025-07-01")

        mockMvc
            .get("/api/v1/admin/events?from=2025-04-01&to=2025-04-30&size=2") { with(asAdmin()) }
            .andExpect {
                status { isOk() }
                jsonPath("$.items", hasSize<Any>(2))
                jsonPath("$.items[0].title") { value("4월 3") }
                jsonPath("$.totalItems") { value(3) }
                jsonPath("$.totalPages") { value(2) }
            }
        mockMvc.get("/api/v1/admin/events?size=101") { with(asAdmin()) }.andExpect { status { isBadRequest() } }
    }

    @Test
    fun `행사가 쓰는 이미지는 정리 작업에서 지우지 않는다`() {
        val used = assets.upload(Images.encode("png", 3, 3, seed = 1)).asset.id
        val unused = assets.upload(Images.encode("png", 3, 3, seed = 2)).asset.id
        create(title = "x", startsOn = "2025-04-04", endsOn = "2025-04-04", imageId = used)

        assertEquals(1, assets.deleteUnusedCreatedBefore(Instant.now().plusSeconds(1)))

        mockMvc.get("/api/v1/public/assets/$used").andExpect { status { isOk() } }
        mockMvc.get("/api/v1/public/assets/$unused").andExpect { status { isNotFound() } }
    }

    @Test
    fun `사용자 토큰으로는 관리 API를 쓸 수 없다`() {
        mockMvc.get("/api/v1/admin/events") { with(asUser(UUID.randomUUID())) }.andExpect { status { isForbidden() } }
    }

    private fun create(
        title: String,
        startsOn: String,
        endsOn: String,
        isVisible: Boolean = true,
        imageId: UUID? = null,
    ): UUID {
        val result =
            post(body(title, startsOn, endsOn, isVisible, imageId))
                .andExpect { status { isCreated() } }
                .andReturn()
        return UUID.fromString(json.readTree(result.response.contentAsString).get("id").asString())
    }

    private fun body(
        title: String,
        startsOn: String,
        endsOn: String,
        isVisible: Boolean = true,
        imageId: UUID? = null,
        revision: Long? = null,
    ): String =
        json.writeValueAsString(
            mapOf(
                "title" to title,
                "description" to "설명",
                "location" to "나주",
                "startsOn" to startsOn,
                "endsOn" to endsOn,
                "isVisible" to isVisible,
                "imageId" to imageId,
                "revision" to revision,
            ),
        )

    private fun post(body: String) =
        mockMvc.post("/api/v1/admin/events") {
            with(asAdmin())
            contentType = MediaType.APPLICATION_JSON
            content = body
        }

    private fun put(
        id: UUID,
        body: String,
    ) = mockMvc.put("/api/v1/admin/events/$id") {
        with(asAdmin())
        contentType = MediaType.APPLICATION_JSON
        content = body
    }
}
