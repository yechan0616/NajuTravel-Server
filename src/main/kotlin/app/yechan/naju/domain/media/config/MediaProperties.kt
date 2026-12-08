package app.yechan.naju.domain.media.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.util.unit.DataSize
import java.nio.file.Path

@ConfigurationProperties(prefix = "app.media")
data class MediaProperties(
    val root: Path,
    val publicUrl: String,
    val maxFileSize: DataSize,
) {
    init {
        require(publicUrl.startsWith("https://") || publicUrl.startsWith("http://")) {
            "app.media.public-url must be an absolute URL"
        }
        require(!publicUrl.endsWith("/")) { "app.media.public-url must not end with /" }
        require(maxFileSize.toBytes() in 1..MAX_FILE_SIZE.toBytes()) {
            "app.media.max-file-size must be at most $MAX_FILE_SIZE"
        }
    }

    private companion object {
        val MAX_FILE_SIZE: DataSize = DataSize.ofMegabytes(10)
    }
}
