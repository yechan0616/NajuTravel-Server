package app.yechan.naju.domain.stamp

import app.yechan.naju.support.IntegrationTest
import app.yechan.naju.support.asAdmin
import app.yechan.naju.support.asUser
import org.hamcrest.Matchers.hasSize
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import tools.jackson.databind.JsonNode
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull

class StampApiTest : IntegrationTest() {
    private val userId by lazy { createUser() }

    @Test
    fun `공개 카테고리는 순서대로 공개 스탬프 수와 함께 준다`() {
        val history = category("history", "나주의 역사")
        val market = category("market", "전통시장")
        stamp(history, "금성관")
        stamp(history, "나주향교")
        stamp(history, "비공개", isVisible = false)
        stamp(market, "목사고을시장")

        mockMvc.get("/api/v1/public/stamp-categories").andExpect {
            status { isOk() }
            jsonPath("$", hasSize<Any>(2))
            jsonPath("$[0].slug") { value("history") }
            jsonPath("$[0].stampCount") { value(2) }
            jsonPath("$[1].stampCount") { value(1) }
        }
    }

    @Test
    fun `공개 스탬프 목록은 카테고리로 거르고 QR 코드를 노출하지 않는다`() {
        val history = category("history", "역사")
        val market = category("market", "시장")
        stamp(history, "금성관")
        stamp(market, "목사고을시장")

        mockMvc.get("/api/v1/public/stamps?category=history").andExpect {
            status { isOk() }
            jsonPath("$", hasSize<Any>(1))
            jsonPath("$[0].name") { value("금성관") }
            jsonPath("$[0].category") { value("history") }
            jsonPath("$[0].qrCode") { doesNotExist() }
        }
        mockMvc.get("/api/v1/public/stamps").andExpect { jsonPath("$", hasSize<Any>(2)) }
        mockMvc.get("/api/v1/public/stamps?category=unknown").andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("STAMP_CATEGORY_NOT_FOUND") }
        }
    }

    @Test
    fun `QR을 처음 찍으면 201, 다시 찍으면 200과 같은 기록을 준다`() {
        val qrCode = stamp(category("history", "역사"), "금성관").get("qrCode").asString()

        val first =
            collect(qrCode).andExpect {
                status { isCreated() }
                jsonPath("$.isNew") { value(true) }
                jsonPath("$.stamp.name") { value("금성관") }
            }
        val collectedAt = read(first).get("collectedAt").asString()

        collect(qrCode).andExpect {
            status { isOk() }
            jsonPath("$.isNew") { value(false) }
            jsonPath("$.collectedAt") { value(collectedAt) }
        }
    }

    @Test
    fun `모르는 코드, 형식이 틀린 코드, 비공개 스탬프는 STAMP_NOT_FOUND를 반환한다`() {
        val hidden = stamp(category("history", "역사"), "비공개", isVisible = false).get("qrCode").asString()

        listOf("A".repeat(22), "naju://stamp/x", "short", hidden).forEach { code ->
            collect(code).andExpect {
                status { isNotFound() }
                jsonPath("$.code") { value("STAMP_NOT_FOUND") }
            }
        }
    }

    @Test
    fun `같은 QR을 동시에 두 번 찍어도 기록은 하나다`() {
        val qrCode = stamp(category("history", "역사"), "금성관").get("qrCode").asString()
        assertNotNull(userId)
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(2)

        val statuses =
            (1..2)
                .map {
                    pool.submit<Int> {
                        start.await()
                        collect(qrCode).andReturn().response.status
                    }
                }.also { start.countDown() }
                .map { it.get(10, TimeUnit.SECONDS) }
        pool.shutdown()

        assertEquals(listOf(200, 201), statuses.sorted())
        mockMvc.get("/api/v1/me/stamps") { with(asUser(userId)) }.andExpect { jsonPath("$", hasSize<Any>(1)) }
    }

    @Test
    fun `내 스탬프와 요약은 모은 것과 전체 공개 스탬프 수를 카테고리별로 준다`() {
        val history = category("history", "역사")
        val market = category("market", "시장")
        val first = stamp(history, "금성관").get("qrCode").asString()
        stamp(history, "나주향교")
        stamp(market, "목사고을시장")
        collect(first)

        mockMvc.get("/api/v1/me/stamps") { with(asUser(userId)) }.andExpect {
            status { isOk() }
            jsonPath("$", hasSize<Any>(1))
            jsonPath("$[0].stamp.name") { value("금성관") }
        }
        mockMvc.get("/api/v1/me/stamps/summary") { with(asUser(userId)) }.andExpect {
            jsonPath("$.collected") { value(1) }
            jsonPath("$.total") { value(3) }
            jsonPath("$.byCategory[0].slug") { value("history") }
            jsonPath("$.byCategory[0].collected") { value(1) }
            jsonPath("$.byCategory[0].total") { value(2) }
            jsonPath("$.byCategory[1].collected") { value(0) }
        }
        mockMvc.get("/api/v1/me/stamps/summary") { with(asUser(UUID.randomUUID())) }.andExpect {
            jsonPath("$.collected") { value(0) }
        }
    }

    @Test
    fun `내 스탬프 API는 사용자 토큰이 필요하다`() {
        mockMvc.get("/api/v1/me/stamps").andExpect { status { isUnauthorized() } }
        mockMvc.get("/api/v1/me/stamps") { with(asAdmin()) }.andExpect { status { isForbidden() } }
    }

    @Test
    fun `카테고리 slug는 형식이 맞아야 하고 중복될 수 없다`() {
        category("history", "역사")

        saveCategory(mapOf("slug" to "history", "title" to "다른")).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("STAMP_CATEGORY_SLUG_TAKEN") }
        }
        saveCategory(mapOf("slug" to "Bad Slug", "title" to "x")).andExpect {
            status { isBadRequest() }
            jsonPath("$.errors[0].field") { value("slug") }
        }
    }

    @Test
    fun `스탬프가 있는 카테고리와 모은 기록이 있는 스탬프는 지울 수 없다`() {
        val history = category("history", "역사")
        val stamp = stamp(history, "금성관")
        collect(stamp.get("qrCode").asString())

        mockMvc.delete("/api/v1/admin/stamp-categories/$history") { with(asAdmin()) }.andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("STAMP_CATEGORY_IN_USE") }
        }
        mockMvc.delete("/api/v1/admin/stamps/${stamp.get("id").asString()}") { with(asAdmin()) }.andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("STAMP_IN_USE") }
        }
        val unused = stamp(history, "나주향교").get("id").asString()
        mockMvc.delete("/api/v1/admin/stamps/$unused") { with(asAdmin()) }.andExpect { status { isNoContent() } }
    }

    @Test
    fun `QR 코드를 재발급하면 이전 코드는 더 이상 쓸 수 없다`() {
        val stamp = stamp(category("history", "역사"), "금성관")
        val old = stamp.get("qrCode").asString()

        val result =
            mockMvc
                .post("/api/v1/admin/stamps/${stamp.get("id").asString()}/qr-code") { with(asAdmin()) }
                .andExpect { status { isOk() } }
        val new = read(result).get("qrCode").asString()

        assertNotEquals(old, new)
        collect(old).andExpect { status { isNotFound() } }
        collect(new).andExpect { status { isCreated() } }
    }

    @Test
    fun `스탬프 수정은 revision을 확인하고, 좌표는 둘 다 있거나 둘 다 없어야 한다`() {
        val history = category("history", "역사")
        val id = stamp(history, "금성관").get("id").asString()

        saveStamp(stampBody(history, "금성관 (수정)", revision = 0), id).andExpect {
            status { isOk() }
            jsonPath("$.name") { value("금성관 (수정)") }
            jsonPath("$.revision") { value(1) }
        }
        saveStamp(stampBody(history, "늦은 수정", revision = 0), id).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("STAMP_REVISION_CONFLICT") }
        }
        saveStamp(stampBody(history, "x") + mapOf("latitude" to 35.03)).andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("STAMP_LOCATION_INVALID") }
        }
        saveStamp(stampBody(history, "x") + mapOf("latitude" to 91, "longitude" to 126.7)).andExpect {
            jsonPath("$.errors[0].field") { value("latitude") }
        }
    }

    @Test
    fun `순서 변경은 카테고리의 모든 항목을 한 번씩 받아야 한다`() {
        val history = category("history", "역사")
        val market = category("market", "시장")
        val a = stamp(history, "A").get("id").asString()
        val b = stamp(history, "B").get("id").asString()

        reorder("/api/v1/admin/stamps/order", mapOf("categoryId" to history, "ids" to listOf(b, a))).andExpect {
            status { isNoContent() }
        }
        mockMvc.get("/api/v1/public/stamps?category=history").andExpect { jsonPath("$[0].name") { value("B") } }

        reorder("/api/v1/admin/stamps/order", mapOf("categoryId" to history, "ids" to listOf(a))).andExpect {
            jsonPath("$.code") { value("STAMP_ORDER_INVALID") }
        }
        reorder("/api/v1/admin/stamp-categories/order", mapOf("ids" to listOf(market, history))).andExpect {
            status { isNoContent() }
        }
        mockMvc.get("/api/v1/public/stamp-categories").andExpect { jsonPath("$[0].slug") { value("market") } }
    }

    @Test
    fun `관리 스탬프 목록은 QR 코드와 모은 사람 수를 준다`() {
        val history = category("history", "역사")
        collect(stamp(history, "금성관").get("qrCode").asString())

        mockMvc.get("/api/v1/admin/stamps?categoryId=$history") { with(asAdmin()) }.andExpect {
            status { isOk() }
            jsonPath("$.items[0].collectorCount") { value(1) }
            jsonPath("$.items[0].qrCode") { exists() }
            jsonPath("$.totalItems") { value(1) }
        }
    }

    private fun category(
        slug: String,
        title: String,
    ): UUID {
        val result =
            saveCategory(mapOf("slug" to slug, "title" to title, "description" to "설명")).andExpect {
                status { isCreated() }
            }
        return UUID.fromString(read(result).get("id").asString())
    }

    private fun stamp(
        categoryId: UUID,
        name: String,
        isVisible: Boolean = true,
    ): JsonNode {
        val result = saveStamp(stampBody(categoryId, name, isVisible)).andExpect { status { isCreated() } }
        return read(result)
    }

    private fun stampBody(
        categoryId: UUID,
        name: String,
        isVisible: Boolean = true,
        revision: Long? = null,
    ): Map<String, Any?> =
        mapOf(
            "categoryId" to categoryId,
            "name" to name,
            "address" to "전라남도 나주시",
            "description" to "설명",
            "isVisible" to isVisible,
            "revision" to revision,
        )

    private fun saveCategory(body: Map<String, Any?>) =
        mockMvc.post("/api/v1/admin/stamp-categories") {
            with(asAdmin())
            contentType = MediaType.APPLICATION_JSON
            content = json.writeValueAsString(body)
        }

    private fun saveStamp(
        body: Map<String, Any?>,
        id: String? = null,
    ): ResultActionsDsl {
        val request: org.springframework.test.web.servlet.MockHttpServletRequestDsl.() -> Unit = {
            with(asAdmin())
            contentType = MediaType.APPLICATION_JSON
            content = json.writeValueAsString(body)
        }
        return if (id ==
            null
        ) {
            mockMvc.post("/api/v1/admin/stamps", dsl = request)
        } else {
            mockMvc.put("/api/v1/admin/stamps/$id", dsl = request)
        }
    }

    private fun reorder(
        path: String,
        body: Map<String, Any?>,
    ) = mockMvc.put(path) {
        with(asAdmin())
        contentType = MediaType.APPLICATION_JSON
        content = json.writeValueAsString(body)
    }

    private fun collect(code: String) =
        mockMvc.post("/api/v1/me/stamps") {
            with(asUser(userId))
            contentType = MediaType.APPLICATION_JSON
            content = json.writeValueAsString(mapOf("code" to code))
        }

    private fun read(result: ResultActionsDsl): JsonNode = json.readTree(result.andReturn().response.contentAsString)
}
