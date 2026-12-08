package app.yechan.naju.domain.auth

import app.yechan.naju.domain.auth.config.AuthConfig
import app.yechan.naju.domain.auth.config.AuthProperties
import app.yechan.naju.domain.auth.service.AppleIdentityTokenVerifier
import app.yechan.naju.global.error.BusinessException
import app.yechan.naju.support.FakeApple
import org.junit.jupiter.api.Test
import java.net.URI
import java.time.Clock
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AppleIdentityTokenVerifierTest {
    @Test
    fun `애플 키를 받을 수 없으면 AUTH_PROVIDER_UNAVAILABLE을 반환한다`() {
        val properties =
            AuthProperties(
                apple =
                    AuthProperties.Apple(
                        FakeApple.ISSUER,
                        URI.create("http://127.0.0.1:1/keys"),
                        listOf(FakeApple.AUDIENCE),
                    ),
                userSession = AuthProperties.SessionPolicy(Duration.ofDays(1), Duration.ofDays(2)),
                adminSession = AuthProperties.SessionPolicy(Duration.ofDays(1), Duration.ofDays(2)),
            )
        val verifier =
            AppleIdentityTokenVerifier(AuthConfig().appleJwtDecoder(properties), properties, Clock.systemUTC())

        val error = assertFailsWith<BusinessException> { verifier.verify(FakeApple.token(), FakeApple.RAW_NONCE) }

        assertEquals("AUTH_PROVIDER_UNAVAILABLE", error.errorCode.code)
    }

    @Test
    fun `유휴 시간이 최대 시간보다 길면 설정을 거부한다`() {
        assertFailsWith<IllegalArgumentException> {
            AuthProperties.SessionPolicy(
                Duration.ofDays(3),
                Duration.ofDays(2),
            )
        }
    }
}
