package adapter.out.jpa

import domain.model.persistence.PermissionEntity
import domain.model.persistence.ResourceEntity
import domain.model.persistence.UserEntity
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository

interface UserJpaRepository : JpaRepository<UserEntity, Long> {
    fun findByUsername(username: String): UserEntity?
}

interface ResourceJpaRepository : JpaRepository<ResourceEntity, Long> {
    fun findByTitle(title: String): ResourceEntity?
    fun existsByTitle(title: String): Boolean
}

interface PermissionJpaRepository : JpaRepository<PermissionEntity, Long> {
    @EntityGraph(attributePaths = ["resource"])
    fun findAllByUserId(userId: Long): List<PermissionEntity>
}
