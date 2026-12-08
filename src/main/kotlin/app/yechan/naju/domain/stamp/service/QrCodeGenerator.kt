package app.yechan.naju.domain.stamp.service

import org.springframework.stereotype.Component
import java.security.SecureRandom

@Component
class QrCodeGenerator {
    private val random = SecureRandom()

    fun generate(): String = String(CharArray(LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] })

    companion object {
        const val LENGTH = 22
        private const val ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
        val FORMAT = Regex("^[0-9A-Za-z]{$LENGTH}$")
    }
}
