package app.yechan.naju.domain.user

import app.yechan.naju.domain.media.service.MediaAssets
import app.yechan.naju.domain.user.service.Users
import app.yechan.naju.support.Images
import app.yechan.naju.support.IntegrationTest
import app.yechan.naju.support.asUser
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.multipart
import org.springframework.test.web.servlet.patch
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MeApiTest : IntegrationTest() {
    @Autowired
    private lateinit var users: Users

    @Autowired
    private lateinit var assets: MediaAssets

    @Test
    fun `내 정보를 조회한다`() {
        val id = createUser("홍길동")

        mockMvc.get("/api/v1/me") { with(asUser(id)) }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(id.toString()) }
            jsonPath("$.nickname") { value("홍길동") }
            jsonPath("$.profileImage") { value(null) }
        }
    }

    @Test
    fun `닉네임은 앞뒤 공백을 지우고 1~20자만 허용한다`() {
        val id = createUser()

        rename(id, "  나주러버  ").andExpect {
            status { isOk() }
            jsonPath("$.nickname") { value("나주러버") }
        }
        listOf(" ", "가".repeat(21), "탭\t이름").forEach { nickname ->
            rename(id, nickname).andExpect {
                status { isBadRequest() }
                jsonPath("$.code") { value("USER_NICKNAME_INVALID") }
            }
        }
        rename(id, "가".repeat(20)).andExpect { status { isOk() } }
    }

    @Test
    fun `프로필 이미지를 바꾸고 지울 수 있다`() {
        val id = createUser()

        mockMvc
            .multipart(HttpMethod.PUT, "/api/v1/me/profile-image") {
                file("file", Images.encode("jpg", 30, 30))
                with(asUser(id))
            }.andExpect {
                status { isOk() }
                jsonPath("$.profileImage.width") { value(30) }
            }

        assertEquals(0, assets.deleteUnusedCreatedBefore(Instant.now().plusSeconds(1)))

        mockMvc.delete("/api/v1/me/profile-image") { with(asUser(id)) }.andExpect {
            status { isOk() }
            jsonPath("$.profileImage") { value(null) }
        }
        assertEquals(1, assets.deleteUnusedCreatedBefore(Instant.now().plusSeconds(1)))
    }

    @Test
    fun `프로필 이미지가 이미지가 아니면 ASSET_TYPE_NOT_ALLOWED를 반환한다`() {
        mockMvc
            .multipart(HttpMethod.PUT, "/api/v1/me/profile-image") {
                file("file", "<svg/>".toByteArray())
                with(asUser(createUser()))
            }.andExpect {
                jsonPath("$.code") { value("ASSET_TYPE_NOT_ALLOWED") }
            }
    }

    @Test
    fun `탈퇴하면 사용자와 모은 스탬프 기록이 함께 지워진다`() {
        val id = createUser()
        insertStampRecord(id)

        mockMvc.delete("/api/v1/me") { with(asUser(id)) }.andExpect { status { isNoContent() } }

        assertEquals(0, jdbc.queryForObject("select count(*) from stamp_record", Int::class.java))
        mockMvc.get("/api/v1/me") { with(asUser(id)) }.andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("USER_NOT_FOUND") }
        }
    }

    @Test
    fun `애플 계정으로 처음이면 만들고, 다시 오면 같은 사용자를 준다`() {
        val first = users.signUpOrFind("apple-sub-1", null, "김나주")
        val again = users.signUpOrFind("apple-sub-1", "a@privaterelay.appleid.com", "무시됨")

        assertTrue(first.isNew)
        assertFalse(again.isNew)
        assertEquals(first.user.id, again.user.id)
        assertEquals("김나주", again.user.nickname)
        assertEquals("a@privaterelay.appleid.com", users.get(first.user.id).email)
    }

    @Test
    fun `이름을 쓸 수 없으면 기본 닉네임을 만든다`() {
        listOf(null, " ", "긴이름".repeat(10)).forEachIndexed { index, suggested ->
            val nickname = users.signUpOrFind("apple-$index", null, suggested).user.nickname
            assertTrue(nickname.length in 1..20, nickname)
        }
        assertTrue(
            users
                .signUpOrFind("apple-x", null, null)
                .user.nickname
                .startsWith("나주 여행자 "),
        )
    }

    private fun rename(
        id: UUID,
        nickname: String,
    ) = mockMvc.patch("/api/v1/me") {
        with(asUser(id))
        contentType = MediaType.APPLICATION_JSON
        content = json.writeValueAsString(mapOf("nickname" to nickname))
    }

    private fun insertStampRecord(userId: UUID) {
        val category = UUID.randomUUID()
        val stamp = UUID.randomUUID()
        jdbc.update(
            "insert into stamp_category values (?, 'history', '역사', '', 0, 0, now(), now())",
            category,
        )
        jdbc.update(
            """
            insert into stamp (id, category_id, name, address, description, qr_code, position, is_visible, revision, created_at, updated_at)
            values (?, ?, '금성관', '나주', '', ?, 0, true, 0, now(), now())
            """.trimIndent(),
            stamp,
            category,
            "A".repeat(22),
        )
        jdbc.update(
            "insert into stamp_record values (?, ?, ?, now(), now(), now())",
            UUID.randomUUID(),
            userId,
            stamp,
        )
    }
}
