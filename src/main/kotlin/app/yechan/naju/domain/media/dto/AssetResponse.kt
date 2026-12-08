package app.yechan.naju.domain.media.dto

import org.springframework.core.io.Resource
import java.util.UUID

data class AssetResponse(
    val id: UUID,
    val url: String,
    val width: Int,
    val height: Int,
)

class UploadedAsset(
    val asset: AssetResponse,
    val isCreated: Boolean,
)

class AssetFile(
    val resource: Resource,
    val contentType: String,
    val byteSize: Long,
)
