package db.migration

import org.flywaydb.core.api.migration.BaseJavaMigration
import org.flywaydb.core.api.migration.Context
import org.springframework.core.io.ClassPathResource
import org.springframework.jdbc.datasource.init.ScriptUtils
import java.sql.Connection
import java.util.zip.CRC32

class V3__import_or_seed : BaseJavaMigration() {
    private companion object {
        val legacyTables = setOf("APP_USERS", "RESOURCES", "PERMISSIONS")
        val seedFile = ClassPathResource("db/seed.sql")
        val importStatements = listOf(
            """INSERT INTO access_users (username, password_salt, password_hash)
               SELECT login, password_salt, password_hash FROM app_users""",
            """INSERT INTO access_resources (title, maximum_volume)
               SELECT path, maximum_volume FROM resources""",
            """INSERT INTO access_permissions (user_id, resource_id, action)
               SELECT (SELECT u.id FROM access_users u WHERE u.username = p.login),
                      (SELECT r.id FROM access_resources r WHERE r.title = p.resource_path),
                      p.action FROM permissions p"""
        )
    }

    override fun getChecksum(): Int = CRC32().apply {
        update(seedFile.inputStream.use { it.readBytes() })
        importStatements.forEach { update(it.toByteArray(Charsets.UTF_8)) }
    }.value.toInt()

    override fun migrate(context: Context) {
        val connection = context.connection
        val legacy = findLegacyTables(connection)
        if (legacy.isEmpty()) {
            ScriptUtils.executeSqlScript(connection, seedFile)
        } else {
            check(legacy == legacyTables) { "Legacy H2 schema is incomplete. Restore its missing tables before migrating." }
            connection.createStatement().use { statement ->
                importStatements.forEach { statement.executeUpdate(it) }
            }
        }
    }

    private fun findLegacyTables(connection: Connection): Set<String> = buildSet {
        connection.metaData.getTables(null, connection.schema, null, arrayOf("TABLE")).use { tables ->
            while (tables.next()) {
                val name = tables.getString("TABLE_NAME")
                if (name in legacyTables) add(name)
            }
        }
    }
}
