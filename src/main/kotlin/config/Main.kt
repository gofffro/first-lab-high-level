package config

import adapter.`in`.cli.CliResultPresenter
import adapter.`in`.cli.HelpPrinter
import domain.model.persistence.UserEntity
import adapter.out.jpa.UserJpaRepository
import org.springframework.boot.SpringApplication
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.data.jpa.repository.config.EnableJpaRepositories
import java.sql.SQLException
import java.sql.SQLNonTransientConnectionException
import kotlin.system.exitProcess

@SpringBootApplication(proxyBeanMethods = false, scanBasePackages = ["config", "adapter", "application"])
@EntityScan(basePackageClasses = [UserEntity::class])
@EnableJpaRepositories(basePackageClasses = [UserJpaRepository::class])
class AccessApplication

fun main(args: Array<String>) {
    if (args.any { it == "--help" || it == "-h" }) {
        HelpPrinter.print()
        exitProcess(CliResultPresenter.HELP_REQUESTED)
    }

    val application = SpringApplication(AccessApplication::class.java).apply {
        setAddCommandLineProperties(false)
    }
    val code = try {
        val context = application.run(*args)
        SpringApplication.exit(context)
    } catch (failure: Exception) {
        // Spring Boot reports startup failures through the file logger.
        val connectionFailed = generateSequence<Throwable>(failure) { it.cause }
            .filterIsInstance<SQLException>()
            .any { it is SQLNonTransientConnectionException || it.sqlState?.startsWith("08") == true }
        if (connectionFailed) CliResultPresenter.DATABASE_CONNECTION_ERROR else 11
    }
    exitProcess(code)
}
