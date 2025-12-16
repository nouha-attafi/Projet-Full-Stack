package tn.esprit.spring.event.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.LogoutHandler;

import lombok.RequiredArgsConstructor;

import static tn.esprit.spring.event.demo.Model.Role.ADMIN;
import static tn.esprit.spring.event.demo.Model.Role.CLIENT;

/**
 * Spring Security configuration class for JWT-based authentication.
 * Enables web security, method-level security, and configures the security filter chain.
 * Sets up CORS, disables CSRF, defines authorization rules, stateless sessions,
 * JWT filter integration, and custom logout handling.
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
@EnableMethodSecurity
public class SecurityConfiguration {

    /**
     * Custom JWT authentication filter for validating tokens in requests.
     */
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * Provider for handling authentication against the user database.
     */
    private final AuthenticationProvider authenticationProvider;

    /**
     * Handler for custom logout logic, including token revocation.
     */
    private final LogoutHandler logoutHandler;

    /**
     * Bean definition for the main SecurityFilterChain.
     * Configures HTTP security settings including CORS, CSRF, authorization rules,
     * session management, authentication provider, JWT filter, and logout.
     * @param http HttpSecurity builder for configuring security
     * @return Configured SecurityFilterChain instance
     * @throws Exception if security configuration fails
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                // Enable CORS (nouvelle syntaxe) - Allows cross-origin requests from any origin
                .cors(cors -> {})

                // Disable CSRF for JWT - Stateless API doesn't need CSRF protection
                .csrf(csrf -> csrf.disable())

                // Authorization rules - Permit public access to auth endpoints, require roles for API, authenticate others
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/apii/auth/**", "/Reset-Password-Request", "/resetPassword", "/register", "/authenticate")
                        .permitAll()
                        .requestMatchers("/api/**")
                        .hasAnyRole(ADMIN.name(), CLIENT.name())
                        .anyRequest()
                        .authenticated()
                )

                // Stateless session - No server-side session storage for JWT-based auth
                .sessionManagement(sess ->
                        sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // Authentication provider - Uses custom DaoAuthenticationProvider for DB lookup
                .authenticationProvider(authenticationProvider)

                // Add JWT filter - Inserts before UsernamePasswordAuthenticationFilter to validate tokens early
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)

                // Logout configuration - Custom URL, handler for token revocation, clear security context on success
                .logout(log -> log
                        .logoutUrl("/apii/auth/logout")
                        .addLogoutHandler(logoutHandler)
                        .logoutSuccessHandler((request, response, authentication) -> {
                            SecurityContextHolder.clearContext();
                        })
                );

        return http.build();
    }
}