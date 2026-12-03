package adapter.out.jpa

import application.port.out.ResourceRepository
import application.port.out.StorageConnectionException
import application.port.out.StorageQueryException
import application.port.out.UserRepository
import domain.model.User
import org.springframework.dao.DataAccessException
import org.springframework.dao.DataAccessResourceFailureException
import org.springframework.stereotype.Repository
import org.springframework.transaction.CannotCreateTransactionException

@Repository
class JpaUserStorage(
    private val users: UserJpaRepository,
    private val permissions: PermissionJpaRepository
) : UserRepository {
    override fun findByLogin(login: String): User? = readFromStorage {
        val user = users.findByUsername(login) ?: return@readFromStorage null
        val grants = permissions.findAllByUserId(requireNotNull(user.id))
            .groupBy({ it.resource.title }, { it.action })
            .mapValues { (_, actions) -> actions.toSet() }
        User(user.salt, user.passwordHash, grants)
    }
}

@Repository
class JpaResourceStorage(private val resources: ResourceJpaRepository) : ResourceRepository {
    override fun findMaximumVolume(path: String): Int? =
        readFromStorage { resources.findByTitle(path)?.maximumVolume }
}

private inline fun <T> readFromStorage(read: () -> T): T = try {
    read()
} catch (failure: CannotCreateTransactionException) {
    throw StorageConnectionException(failure)
} catch (failure: DataAccessResourceFailureException) {
    throw StorageConnectionException(failure)
} catch (failure: DataAccessException) {
    throw StorageQueryException(failure)
}
