package app.yechan.naju.domain.auth.service

import app.yechan.naju.domain.auth.dto.AppleSignInRequest
import app.yechan.naju.domain.auth.dto.UserSessionResponse
import app.yechan.naju.domain.user.service.Users
import org.springframework.stereotype.Service

// No transaction here: the Apple key fetch must not hold a database connection.
@Service
class AppleSignIn(
    private val verifier: AppleIdentityTokenVerifier,
    private val users: Users,
    private val sessions: UserSessions,
) {
    fun signIn(request: AppleSignInRequest): UserSessionResponse {
        val identity = verifier.verify(request.identityToken, request.rawNonce)
        val signedUp = users.signUpOrFind(identity.subject, identity.email, request.fullName?.toNickname())
        val session = sessions.open(signedUp.user.id)
        return UserSessionResponse(session.token, session.expiresAt, signedUp.user, signedUp.isNew)
    }

    private fun AppleSignInRequest.FullName.toNickname(): String? =
        listOfNotNull(familyName?.trim(), givenName?.trim()).joinToString("").ifEmpty { null }
}
