package tests.support

import config.AccessApplication
import org.springframework.boot.SpringApplication
import org.springframework.context.ApplicationContextInitializer
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.core.env.MapPropertySource
import org.springframework.core.io.ClassPathResource
import org.springframework.jdbc.datasource.init.ScriptUtils
import java.nio.file.Path
import java.sql.DriverManager

class JpaTestDatabase(private val file: Path) {
    val url: String = "jdbc:h2:file:" + file.toAbsolutePath().toString().replace('\\', '/')

    fun start(): ConfigurableApplicationContext =
        SpringApplication(AccessApplication::class.java).apply {
            setRegisterShutdownHook(false)
            setAddCommandLineProperties(false)
            addInitializers(ApplicationContextInitializer<ConfigurableApplicationContext> { context ->
                context.environment.propertySources.addFirst(
                    MapPropertySource("testDatabase", mapOf("spring.datasource.url" to url))
                )
            })
        }.run("--init-db")

    fun createLegacy() {
        DriverManager.getConnection(url, "sa", "").use { connection ->
            for (fileName in listOf("init.sql", "fill.sql")) {
                ScriptUtils.executeSqlScript(connection, ClassPathResource("legacy/$fileName"))
            }
        }
    }

    fun execute(sql: String) {
        DriverManager.getConnection(url, "sa", "").use { connection ->
            connection.createStatement().use { it.executeUpdate(sql) }
        }
    }
}
