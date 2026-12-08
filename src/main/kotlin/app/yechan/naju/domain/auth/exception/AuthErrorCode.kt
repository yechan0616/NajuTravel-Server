package app.yechan.naju.domain.auth.exception

import app.yechan.naju.global.error.ErrorCode
import org.springframework.http.HttpStatus

enum class AuthErrorCode(
    override val status: HttpStatus,
    override val message: String,
) : ErrorCode {
    AUTH_APPLE_TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "Apple identity token is invalid."),
    AUTH_PROVIDER_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Sign-in provider is unavailable. Try again later."),
    AUTH_SIGN_IN_FAILED(HttpStatus.UNAUTHORIZED, "Email or password is incorrect."),
    ;

    override val code: String get() = name
}
