package tn.esprit.spring.event.demo.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import tn.esprit.spring.event.demo.Repository.TokenRepository;

/**
 * Service implementation of LogoutHandler for handling JWT token revocation during logout.
 * This service is triggered by Spring Security's logout process to invalidate the user's access token
 * by marking it as expired and revoked in the database, ensuring the token cannot be reused.
 */
@Service
@RequiredArgsConstructor
public class LogoutService implements LogoutHandler {

    /**
     * Repository for managing Token entities.
     * Used to query and update token status (e.g., mark as expired/revoked).
     */
    private final TokenRepository tokenRepository;

    /**
     * Handles the logout process by revoking the JWT token from the Authorization header.
     * Extracts the token, finds it in the database, and updates its status to prevent reuse.
     * If no valid token is found, the method exits gracefully without errors.
     * @param request HTTP request containing the Authorization header with Bearer token
     * @param response HTTP response (not modified in this implementation)
     * @param authentication Current authentication object (not used directly here)
     */
    public void logout  (
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) {
        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return; // No valid Bearer token present, exit early
        }
        jwt = authHeader.substring(7); // Extract JWT token after "Bearer "
        var storedToken = tokenRepository.findByToken(jwt)
                .orElse(null);
        if (storedToken != null) {
            storedToken.setExpired(true); // Mark token as expired
            storedToken.setRevoked(true); // Mark token as revoked
            tokenRepository.save(storedToken); // Persist the updated token status
        }
    }
}