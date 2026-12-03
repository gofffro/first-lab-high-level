package config

import domain.policy.DefaultActionParser
import domain.policy.NonNegativeVolumeValidator
import domain.policy.PrefixPermissionPolicy
import domain.policy.RegexResourcePathValidator
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
class AccessConfiguration {
    @Bean
    fun actionParser() = DefaultActionParser()

    @Bean
    fun resourcePathValidator() = RegexResourcePathValidator()

    @Bean
    fun volumeValidator() = NonNegativeVolumeValidator()

    @Bean
    fun permissionPolicy() = PrefixPermissionPolicy()
}
