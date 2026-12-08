package app.yechan.naju.support

import app.yechan.naju.global.security.AuthenticatedAdministrator
import app.yechan.naju.global.security.AuthenticatedUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.web.servlet.request.RequestPostProcessor
import java.util.UUID

fun asUser(id: UUID): RequestPostProcessor = authentication(AuthenticatedUser(id, UUID.randomUUID()).toAuthentication())

fun asAdmin(): RequestPostProcessor =
    authentication(AuthenticatedAdministrator(UUID.randomUUID(), UUID.randomUUID()).toAuthentication())
