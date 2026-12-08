package app.yechan.naju.global.security

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.authority.SimpleGrantedAuthority
import java.util.UUID

data class AuthenticatedUser(
    val id: UUID,
    val sessionId: UUID,
) {
    fun toAuthentication(): Authentication = authenticated(this, SecurityConfig.USER_ROLE)
}

data class AuthenticatedAdministrator(
    val id: UUID,
    val sessionId: UUID,
) {
    fun toAuthentication(): Authentication = authenticated(this, SecurityConfig.ADMINISTRATOR_ROLE)
}

private fun authenticated(
    principal: Any,
    role: String,
): Authentication =
    UsernamePasswordAuthenticationToken.authenticated(principal, null, listOf(SimpleGrantedAuthority("ROLE_$role")))
