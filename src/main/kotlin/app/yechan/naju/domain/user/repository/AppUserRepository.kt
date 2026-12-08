package app.yechan.naju.domain.user.repository

import app.yechan.naju.domain.user.entity.AppUser
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.util.UUID

interface AppUserRepository : JpaRepository<AppUser, UUID> {
    fun findByAppleUserId(appleUserId: String): AppUser?

    @Query("select distinct u.profileImageId from AppUser u where u.profileImageId in :ids")
    fun findProfileImageIdsIn(ids: Collection<UUID>): List<UUID>
}
