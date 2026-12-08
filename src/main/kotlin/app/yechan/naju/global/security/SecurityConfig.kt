package app.yechan.naju.global.security

import org.springframework.beans.factory.ObjectProvider
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter

@Configuration(proxyBeanMethods = false)
class SecurityConfig(
    private val problemDetailSecurityHandler: ProblemDetailSecurityHandler,
    private val authenticators: ObjectProvider<BearerTokenAuthenticator>,
) {
    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain =
        http
            // Bearer tokens only, no cookies: there is no ambient credential for CSRF to abuse.
            .csrf { it.disable() }
            // No browser calls this API directly; mobile is native and admin calls from its server.
            .cors { it.disable() }
            .httpBasic { it.disable() }
            .formLogin { it.disable() }
            .logout { it.disable() }
            .requestCache { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .addFilterBefore(
                BearerTokenFilter(authenticators.orderedStream().toList()),
                AnonymousAuthenticationFilter::class.java,
            ).exceptionHandling {
                it.authenticationEntryPoint(problemDetailSecurityHandler)
                it.accessDeniedHandler(problemDetailSecurityHandler)
            }.authorizeHttpRequests {
                it.requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                it.requestMatchers(HttpMethod.GET, "$API/public/**").permitAll()
                it.requestMatchers(HttpMethod.POST, "$API/auth/apple", "$API/admin/auth/sign-in").permitAll()
                it.requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                it.requestMatchers("/error").permitAll()
                it.requestMatchers(HttpMethod.POST, "$API/auth/sign-out").hasRole(USER_ROLE)
                it.requestMatchers("$API/me", "$API/me/**").hasRole(USER_ROLE)
                it.requestMatchers("$API/admin/**").hasRole(ADMINISTRATOR_ROLE)
                it.anyRequest().denyAll()
            }.build()

    companion object {
        const val USER_ROLE = "USER"
        const val ADMINISTRATOR_ROLE = "ADMINISTRATOR"
        private const val API = "/api/v1"
    }
}
