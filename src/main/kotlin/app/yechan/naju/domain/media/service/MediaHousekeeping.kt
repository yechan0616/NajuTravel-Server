package app.yechan.naju.domain.media.service

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration

@Component
class MediaHousekeeping(
    private val assets: MediaAssets,
    private val clock: Clock,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    // Recent uploads are skipped: they may belong to a form that has not been saved yet.
    @Scheduled(cron = "0 30 4 * * *", zone = "Asia/Seoul")
    fun deleteUnusedAssets() {
        val deleted = assets.deleteUnusedCreatedBefore(clock.instant().minus(GRACE))
        if (deleted > 0) log.info("Deleted {} unused assets", deleted)
    }

    private companion object {
        val GRACE: Duration = Duration.ofDays(1)
    }
}
