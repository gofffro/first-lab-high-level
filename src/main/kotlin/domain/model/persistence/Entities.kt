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
    username: String,
    salt: String,
    passwordHash: String
) {
    @field:Column(nullable = false, unique = true, length = 128)
    var username: String = username
        protected set

    @field:Column(name = "password_salt", nullable = false, length = 128)
    var salt: String = salt
        protected set

    @field:Column(name = "password_hash", nullable = false, length = 64)
    var passwordHash: String = passwordHash
        protected set

    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set
}

@Entity
@Table(name = "access_resources")
class ResourceEntity(
    title: String,
    maximumVolume: Int
) {
    @field:Column(nullable = false, unique = true, length = 1024)
    var title: String = title
        protected set

    @field:Column(name = "maximum_volume", nullable = false)
    var maximumVolume: Int = maximumVolume
        protected set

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
    user: UserEntity,
    resource: ResourceEntity,
    action: Action
) {
    @field:ManyToOne(fetch = FetchType.LAZY, optional = false)
    @field:JoinColumn(name = "user_id", nullable = false)
    var user: UserEntity = user
        protected set

    @field:ManyToOne(fetch = FetchType.LAZY, optional = false)
    @field:JoinColumn(name = "resource_id", nullable = false)
    var resource: ResourceEntity = resource
        protected set

    @field:Enumerated(EnumType.STRING)
    @field:JdbcTypeCode(SqlTypes.VARCHAR)
    @field:Column(nullable = false, length = 16)
    var action: Action = action
        protected set

    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set
}
