package tn.esprit.spring.event.demo.Auth;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object (DTO) for authentication responses.
 * Contains JWT access token and refresh token returned after successful authentication or registration.
 * Used to send token data back to the client for session management.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthenticationResponse {

    /**
     * JWT access token for user authentication.
     * This token is used in subsequent requests for authorization (e.g., in Bearer header).
     * Typically short-lived (e.g., 15-60 minutes expiration).
     */
    @JsonProperty("access_token")
    private String accessToken;

    /**
     * JWT refresh token for renewing the access token.
     * This token is long-lived and used to obtain a new access token without re-authentication.
     * Stored securely on the client side.
     */
    @JsonProperty("refresh_token")
    private String refreshToken;

}