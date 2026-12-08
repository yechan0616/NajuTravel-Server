package app.yechan.naju.domain.auth.controller

import app.yechan.naju.domain.auth.dto.AdminSessionResponse
import app.yechan.naju.domain.auth.dto.AdminSignInRequest
import app.yechan.naju.domain.auth.dto.AdministratorResponse
import app.yechan.naju.domain.auth.dto.AppleSignInRequest
import app.yechan.naju.domain.auth.dto.UserSessionResponse
import app.yechan.naju.domain.auth.service.AdminSessions
import app.yechan.naju.domain.auth.service.Administrators
import app.yechan.naju.domain.auth.service.AppleSignIn
import app.yechan.naju.domain.auth.service.UserSessions
import app.yechan.naju.global.security.AuthenticatedAdministrator
import app.yechan.naju.global.security.AuthenticatedUser
import jakarta.validation.Valid
import org.springframework.http.CacheControl
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
class AuthController(
    private val appleSignIn: AppleSignIn,
    private val sessions: UserSessions,
) {
    @PostMapping("/api/v1/auth/apple")
    fun apple(
        @Valid @RequestBody request: AppleSignInRequest,
    ): ResponseEntity<UserSessionResponse> =
        ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(appleSignIn.signIn(request))

    @PostMapping("/api/v1/auth/sign-out")
    fun signOut(
        @AuthenticationPrincipal user: AuthenticatedUser,
    ): ResponseEntity<Unit> {
        sessions.close(user.sessionId)
        return ResponseEntity.noContent().build()
    }
}

@RestController
class AdminAuthController(
    private val administrators: Administrators,
    private val sessions: AdminSessions,
) {
    @PostMapping("/api/v1/admin/auth/sign-in")
    fun signIn(
        @Valid @RequestBody request: AdminSignInRequest,
    ): ResponseEntity<AdminSessionResponse> =
        ResponseEntity
            .ok()
            .cacheControl(
                CacheControl.noStore(),
            ).body(administrators.signIn(request.email, request.password))

    @PostMapping("/api/v1/admin/auth/sign-out")
    fun signOut(
        @AuthenticationPrincipal administrator: AuthenticatedAdministrator,
    ): ResponseEntity<Unit> {
        sessions.close(administrator.sessionId)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/api/v1/admin/me")
    fun me(
        @AuthenticationPrincipal administrator: AuthenticatedAdministrator,
    ): AdministratorResponse = administrators.get(administrator.id)
}
