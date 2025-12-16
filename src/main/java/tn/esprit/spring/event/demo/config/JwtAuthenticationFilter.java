package tn.esprit.spring.event.demo.config;

import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;


import io.micrometer.common.lang.NonNull;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import tn.esprit.spring.event.demo.Repository.TokenRepository;

/**
 * JWT Authentication Filter that extends OncePerRequestFilter.
 * Processes incoming requests to validate JWT tokens from the Authorization header.
 * Sets the authentication context if the token is valid and not expired/revoked.
 * Skips authentication for /api/auth endpoints.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /**
     * Service for JWT token operations like extraction and validation.
     */
    private final JwtService jwtService;

    /**
     * Service for loading user details by username (email).
     */
    private final UserDetailsService userDetailsService;

    /**
     * Repository for managing token entities (validation of expiration/revocation).
     */
    private final TokenRepository tokenRepository;

    /**
     * Core filter logic executed once per request.
     * Extracts and validates JWT token from Authorization header (Bearer scheme).
     * Loads user details, checks token validity and database status,
     * and sets SecurityContext if authenticated.
     * @param request HTTP request
     * @param response HTTP response
     * @param filterChain Filter chain to continue processing
     * @throws ServletException if servlet processing fails
     * @throws IOException if I/O operations fail
     */
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        // Skip authentication for auth-related endpoints to avoid infinite loops
        if (request.getServletPath().contains("/api/auth")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Extract Authorization header
        final String authHeader = request.getHeader("Authorization");
        final String jwt ;
        final String username ;

        // Check if header is present and starts with Bearer
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Extract JWT token from header
        jwt = authHeader.substring(7);

        // Extract username (email) from JWT token
        username = jwtService.ExtractUsername(jwt) ;

        // Proceed only if username is present and no existing authentication
        if  (username != null && SecurityContextHolder.getContext().getAuthentication()==null) {

            // Load user details by username
            UserDetails userDetails = this.userDetailsService.loadUserByUsername(username);

            // Check if token exists in database and is not expired/revoked
            var isTokenValid = tokenRepository.findByToken(jwt)
                    . map(t -> !t.isExpired() && !t.isRevoked())
                    .orElse(false);

            // Validate token signature and contents, and check DB status
            if (jwtService.isTokenValid(jwt,userDetails)&& isTokenValid){

                // Create authentication token with user details and authorities
                UsernamePasswordAuthenticationToken authenticationToken= new UsernamePasswordAuthenticationToken(userDetails, null,userDetails.getAuthorities()
                );

                // Set request details (e.g., session ID) to authentication token
                authenticationToken.setDetails(new WebAuthenticationDetailsSource()
                        .buildDetails(request)
                );

                // Set authentication in SecurityContext for the request
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            }
        }

        // Continue to next filter in chain
        filterChain.doFilter(request, response);
    }
}