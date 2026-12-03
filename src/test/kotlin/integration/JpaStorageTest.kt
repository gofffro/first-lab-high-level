package tests.integration

import adapter.out.jpa.PermissionJpaRepository
import adapter.out.jpa.ResourceJpaRepository
import adapter.out.jpa.UserJpaRepository
import application.port.`in`.CheckAccessUseCase
import application.port.out.ResourceRepository
import application.port.out.UserRepository
import domain.model.AccessCheckResult
import domain.model.AccessRequest
import domain.model.Action
import domain.model.persistence.PermissionEntity
import domain.model.persistence.ResourceEntity
import domain.model.persistence.UserEntity
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.springframework.dao.DataIntegrityViolationException
import tests.support.JpaTestDatabase
import java.nio.file.Files
import java.nio.file.Path

class JpaStorageTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun createsSchemaAndUsesJpaToPersistAllThreeEntities() {
        val database = JpaTestDatabase(directory.resolve("new"))
        var savedUserId: Long? = null
        database.start().use { context ->
            val migrations = context.getBean(Flyway::class.java).info().applied()
            assertEquals(listOf("1", "2", "3"), migrations.map { it.version.version })
            val users = context.getBean(UserJpaRepository::class.java)
            val resources = context.getBean(ResourceJpaRepository::class.java)
            val permissions = context.getBean(PermissionJpaRepository::class.java)
            assertEquals(2L, users.count())
            assertEquals(6L, resources.count())
            assertEquals(5L, permissions.count())
            assertTrue(resources.existsByTitle("A.B.C"))
            assertFalse(resources.existsByTitle("a.b.c"))
            assertNull(users.findByUsername("Alice"))
            assertNull(users.findByUsername("' OR 1=1 --"))

            val user = users.saveAndFlush(UserEntity("guest", "salt", "0".repeat(64)))
            val resource = resources.saveAndFlush(ResourceEntity("Z", 0))
            val permission = permissions.saveAndFlush(PermissionEntity(user, resource, Action.READ))
            savedUserId = requireNotNull(user.id)
            assertNotNull(resource.id)
            assertNotNull(permission.id)
            assertThrows(DataIntegrityViolationException::class.java) {
                permissions.saveAndFlush(PermissionEntity(user, resource, Action.READ))
            }
            assertThrows(DataIntegrityViolationException::class.java) {
                resources.saveAndFlush(ResourceEntity("Invalid", -1))
            }
        }

        assertTrue(Files.isRegularFile(directory.resolve("new.mv.db")))
        database.start().use { context ->
            val users = context.getBean(UserRepository::class.java)
            val resources = context.getBean(ResourceRepository::class.java)
            val permission = context.getBean(PermissionJpaRepository::class.java)
                .findAllByUserId(requireNotNull(savedUserId)).single()
            assertEquals("Z", permission.resource.title)
            assertEquals(mapOf("Z" to setOf(Action.READ)), users.findByLogin("guest")?.permissions)
            assertEquals(0, resources.findMaximumVolume("Z"))
            assertNull(resources.findMaximumVolume("Z.child"))
            assertEquals(3L, context.getBean(UserJpaRepository::class.java).count())
            assertEquals(6L, context.getBean(PermissionJpaRepository::class.java).count())
        }
    }

    @Test
    fun importsLegacyDataWithoutRestoringRevokedGrantsOrDefaults() {
        val database = JpaTestDatabase(directory.resolve("legacy"))
        database.createLegacy()
        database.execute("UPDATE resources SET maximum_volume = 5 WHERE path = 'A.B.C'")
        database.execute("DELETE FROM permissions WHERE login = 'alice' AND action = 'EXECUTE'")
        database.execute("INSERT INTO app_users VALUES ('guest', 'custom-salt', REPEAT('0', 64))")

        repeat(2) {
            database.start().use { context ->
                val users = context.getBean(UserRepository::class.java)
                val useCase = context.getBean(CheckAccessUseCase::class.java)
                assertEquals("custom-salt", users.findByLogin("guest")?.salt)
                assertEquals(emptyMap<String, Set<Action>>(), users.findByLogin("guest")?.permissions)
                assertEquals(
                    AccessCheckResult.VOLUME_LIMIT_EXCEEDED,
                    useCase.execute(AccessRequest("alice", "qwerty", "read", "A.B.C", "6"))
                )
                assertEquals(
                    AccessCheckResult.ACCESS_DENIED,
                    useCase.execute(AccessRequest("alice", "qwerty", "execute", "A.B.C", "1"))
                )
                assertEquals(4L, context.getBean(PermissionJpaRepository::class.java).count())
            }
        }
    }

    @Test
    fun mapsAnOrmQueryFailureAfterStartupToTheExistingApplicationResult() {
        val database = JpaTestDatabase(directory.resolve("broken"))
        database.start().use { context ->
            database.execute("ALTER TABLE access_resources RENAME COLUMN maximum_volume TO broken_volume")
            val useCase = context.getBean(CheckAccessUseCase::class.java)
            assertEquals(
                AccessCheckResult.DATABASE_QUERY_ERROR,
                useCase.execute(AccessRequest("alice", "qwerty", "read", "A", "1"))
            )
        }
    }
}
