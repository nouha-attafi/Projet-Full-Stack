package tn.esprit.spring.event.demo.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.multipart.MultipartResolver;
import org.springframework.web.multipart.support.StandardServletMultipartResolver;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.Arrays;

/**
 * Spring configuration class for web-related settings.
 * Configures CORS (Cross-Origin Resource Sharing) to allow requests from specified origins
 * and sets up multipart resolver for handling file uploads in requests.
 * Enables WebMvc for advanced web configuration.
 */
@Configuration
@EnableWebMvc
public class WebConfig {

    /**
     * Maximum age for CORS preflight requests in seconds (1 hour).
     * Determines how long browsers cache preflight responses.
     */
    private static final Long MAX_AGE = 3600L;

    /**
     * Injected property for allowed CORS origins from application configuration.
     * Used to dynamically configure allowed origins (though hardcoded in CORS config below).
     */
    @Value("${cors.allowed.origins}")
    private String URL_CORS;

    /**
     * Bean definition for CORS filter.
     * Configures Cross-Origin Resource Sharing to allow requests from localhost:4200 (Angular dev server),
     * specifies allowed headers and HTTP methods, and sets max age for caching.
     * Applies to all endpoints (/**).
     * @return Configured CorsFilter instance
     */
    @Bean
    public CorsFilter corsFilter() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowCredentials(true);
        config.addAllowedOrigin("http://localhost:4200");
        config.setAllowedHeaders(Arrays.asList(
                HttpHeaders.AUTHORIZATION,
                HttpHeaders.CONTENT_TYPE,
                HttpHeaders.ACCEPT));
        config.setAllowedMethods(Arrays.asList(
                HttpMethod.GET.name(),
                HttpMethod.PATCH.name(),
                HttpMethod.POST.name(),
                HttpMethod.PUT.name(),
                HttpMethod.PATCH.name(),
                HttpMethod.DELETE.name()));
        config.setMaxAge(MAX_AGE);
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }

    /**
     * Bean definition for multipart resolver.
     * Enables handling of multipart/form-data requests for file uploads.
     * Uses Spring's standard implementation for servlet-based multipart resolution.
     * @return StandardServletMultipartResolver instance
     */
    @Bean
    public MultipartResolver multipartResolver() {
        return new StandardServletMultipartResolver();
    }
}