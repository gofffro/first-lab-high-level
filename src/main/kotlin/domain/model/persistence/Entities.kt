package domain.model.persistence

import domain.model.Action
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes

@Entity
@Table(name = "access_users")
class UserEntity(
    @field:Column(nullable = false, unique = true, length = 128)
    val username: String,
    @field:Column(name = "password_salt", nullable = false, length = 128)
    val salt: String,
    @field:Column(name = "password_hash", nullable = false, length = 64)
    val passwordHash: String
) {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set
}

@Entity
@Table(name = "access_resources")
class ResourceEntity(
    @field:Column(nullable = false, unique = true, length = 1024)
    val title: String,
    @field:Column(name = "maximum_volume", nullable = false)
    val maximumVolume: Int
) {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set
}

@Entity
@Table(
    name = "access_permissions",
    uniqueConstraints = [UniqueConstraint(columnNames = ["user_id", "resource_id", "action"])]
)
class PermissionEntity(
    @field:ManyToOne(fetch = FetchType.LAZY, optional = false)
    @field:JoinColumn(name = "user_id", nullable = false)
    val user: UserEntity,
    @field:ManyToOne(fetch = FetchType.LAZY, optional = false)
    @field:JoinColumn(name = "resource_id", nullable = false)
    val resource: ResourceEntity,
    @field:Enumerated(EnumType.STRING)
    @field:JdbcTypeCode(SqlTypes.VARCHAR)
    @field:Column(nullable = false, length = 16)
    val action: Action
) {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set
}
