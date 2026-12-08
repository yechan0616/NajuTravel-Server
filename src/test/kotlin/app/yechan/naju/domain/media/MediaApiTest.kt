package app.yechan.naju.domain.media

import app.yechan.naju.domain.media.service.MediaAssets
import app.yechan.naju.support.Images
import app.yechan.naju.support.IntegrationTest
import app.yechan.naju.support.asAdmin
import app.yechan.naju.support.asUser
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpHeaders
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.multipart
import java.time.Duration
import java.time.Instant
import java.util.UUID
import kotlin.random.Random
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class MediaApiTest : IntegrationTest() {
    @Autowired
    private lateinit var assets: MediaAssets

    @Test
    fun `관리자가 이미지를 올리면 201과 크기, 공개 URL을 준다`() {
        val png = Images.encode("png", 32, 16)

        mockMvc
            .multipart("/api/v1/admin/assets") {
                file("file", png)
                with(asAdmin())
            }.andExpect {
                status { isCreated() }
                header { exists(HttpHeaders.LOCATION) }
                jsonPath("$.width") { value(32) }
                jsonPath("$.height") { value(16) }
                jsonPath(
                    "$.url",
                ) { value(org.hamcrest.Matchers.startsWith("http://localhost:8080/api/v1/public/assets/")) }
            }
    }

    @Test
    fun `같은 파일을 다시 올리면 200과 기존 asset을 준다`() {
        val png = Images.encode("png", 8, 8, seed = 7)
        val first = upload(png)

        mockMvc
            .multipart("/api/v1/admin/assets") {
                file("file", png)
                with(asAdmin())
            }.andExpect {
                status { isOk() }
                jsonPath("$.id") { value(first.toString()) }
            }
    }

    @Test
    fun `이미지가 아니거나 GIF면 ASSET_TYPE_NOT_ALLOWED를 반환한다`() {
        listOf("<svg xmlns='http://www.w3.org/2000/svg'/>".toByteArray(), Images.encode("gif", 4, 4)).forEach { bytes ->
            mockMvc
                .multipart("/api/v1/admin/assets") {
                    file("file", bytes)
                    with(asAdmin())
                }.andExpect {
                    status { isUnsupportedMediaType() }
                    jsonPath("$.code") { value("ASSET_TYPE_NOT_ALLOWED") }
                }
        }
    }

    @Test
    fun `빈 파일은 ASSET_EMPTY, 제한보다 크면 ASSET_TOO_LARGE를 반환한다`() {
        mockMvc
            .multipart("/api/v1/admin/assets") {
                file("file", ByteArray(0))
                with(asAdmin())
            }.andExpect {
                status { isBadRequest() }
                jsonPath("$.code") { value("ASSET_EMPTY") }
            }
        mockMvc
            .multipart("/api/v1/admin/assets") {
                file("file", Random(1).nextBytes(1024 * 1024 + 1))
                with(asAdmin())
            }.andExpect {
                status { isEqualTo(413) }
                jsonPath("$.code") { value("ASSET_TOO_LARGE") }
            }
    }

    @Test
    fun `업로드는 관리자만 할 수 있다`() {
        mockMvc
            .multipart("/api/v1/admin/assets") {
                file("file", Images.encode("png", 4, 4))
            }.andExpect { status { isUnauthorized() } }
        mockMvc
            .multipart("/api/v1/admin/assets") {
                file("file", Images.encode("png", 4, 4))
                with(asUser(UUID.randomUUID()))
            }.andExpect { status { isForbidden() } }
    }

    @Test
    fun `공개 경로로 파일을 내려받으면 형식과 오래 캐시하는 헤더를 붙인다`() {
        val jpeg = Images.encode("jpg", 10, 10)
        val id = upload(jpeg)

        val result =
            mockMvc
                .get("/api/v1/public/assets/$id")
                .andExpect {
                    status { isOk() }
                    content { contentType("image/jpeg") }
                    header { string(HttpHeaders.CACHE_CONTROL, "max-age=31536000, public, immutable") }
                }.andReturn()

        assertContentEquals(jpeg, result.response.contentAsByteArray)
    }

    @Test
    fun `없는 asset은 ASSET_NOT_FOUND를 반환한다`() {
        mockMvc.get("/api/v1/public/assets/${UUID.randomUUID()}").andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("ASSET_NOT_FOUND") }
        }
    }

    @Test
    fun `정리 작업은 기준 시각 전에 만든 미사용 asset만 지운다`() {
        val id = upload(Images.encode("png", 5, 5, seed = 3))

        assertEquals(0, assets.deleteUnusedCreatedBefore(Instant.now().minus(Duration.ofDays(1))))
        assertEquals(1, assets.deleteUnusedCreatedBefore(Instant.now().plusSeconds(1)))

        mockMvc.get("/api/v1/public/assets/$id").andExpect { status { isNotFound() } }
    }

    private fun upload(bytes: ByteArray): UUID = assets.upload(bytes).asset.id
}
