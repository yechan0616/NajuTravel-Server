package app.yechan.naju.domain.media.service

import app.yechan.naju.domain.media.config.MediaProperties
import org.springframework.core.io.FileSystemResource
import org.springframework.core.io.Resource
import org.springframework.stereotype.Component
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

interface AssetStorage {
    fun put(
        key: String,
        bytes: ByteArray,
    )

    fun read(key: String): Resource

    fun delete(key: String)
}

@Component
class LocalDiskAssetStorage(
    properties: MediaProperties,
) : AssetStorage {
    private val root: Path = properties.root.toAbsolutePath().normalize()

    override fun put(
        key: String,
        bytes: ByteArray,
    ) {
        val target = resolve(key)
        Files.createDirectories(target.parent)
        val temp = Files.createTempFile(target.parent, ".upload-", ".tmp")
        try {
            Files.write(temp, bytes)
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    override fun read(key: String): Resource = FileSystemResource(resolve(key))

    override fun delete(key: String) {
        Files.deleteIfExists(resolve(key))
    }

    private fun resolve(key: String): Path {
        val path = root.resolve(key).normalize()
        require(path.startsWith(root) && path != root) { "Storage key escapes the media root" }
        return path
    }
}
