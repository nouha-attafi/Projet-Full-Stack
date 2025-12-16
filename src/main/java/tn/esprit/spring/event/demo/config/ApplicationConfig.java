package tn.esprit.spring.event.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import lombok.RequiredArgsConstructor;
import tn.esprit.spring.event.auditing.ApplicationAuditAware;
import tn.esprit.spring.event.demo.Repository.UserRepository;

/**
 * Spring configuration class for setting up security and auditing beans.
 * Configures UserDetailsService for loading user details, AuthenticationProvider,
 * PasswordEncoder for hashing passwords, AuthenticationManager, and AuditorAware for auditing.
 */
@Configuration
@RequiredArgsConstructor
public class ApplicationConfig {

    private final UserRepository rep; // Repository for User entity operations

    /**
     * Bean definition for UserDetailsService.
     * Implements custom logic to load user details by email from the database.
     * Throws UsernameNotFoundException if user is not found.
     * @return Custom UserDetailsService implementation
     */
    @Bean
    public UserDetailsService userDetailsService(){
        return new UserDetailsService() {
            @Override
            public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
                return rep.findByEmail(username)
                        .orElseThrow(()->new UsernameNotFoundException("User Not Found!"));
            }
        };
    }

    /**
     * Bean definition for AuthenticationProvider.
     * Uses DaoAuthenticationProvider with custom UserDetailsService and PasswordEncoder.
     * Handles authentication against the database.
     * @return Configured DaoAuthenticationProvider
     */
    @Bean
    public AuthenticationProvider authenticationProvider( ){
        DaoAuthenticationProvider authenticationProvider= new DaoAuthenticationProvider();
        authenticationProvider.setUserDetailsService(userDetailsService());
        authenticationProvider.setPasswordEncoder(passwordEncoder());
        return authenticationProvider;
    }

    /**
     * Bean definition for PasswordEncoder.
     * Uses BCryptPasswordEncoder for secure password hashing.
     * Recommended for storing and verifying passwords.
     * @return BCryptPasswordEncoder instance
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Bean definition for AuthenticationManager.
     * Retrieves the default AuthenticationManager from Spring Security configuration.
     * Used for authenticating users during login.
     * @param config AuthenticationConfiguration
     * @return AuthenticationManager instance
     * @throws Exception if configuration fails
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception{
        return config.getAuthenticationManager();
    }

    /**
     * Bean definition for AuditorAware.
     * Provides the current auditor (user) for JPA auditing purposes.
     * Integrates with ApplicationAuditAware for tracking entity changes.
     * @return AuditorAware<Long> implementation
     */
    @Bean
    public AuditorAware<Long> auditorAware() {
        return new ApplicationAuditAware();
    }
}