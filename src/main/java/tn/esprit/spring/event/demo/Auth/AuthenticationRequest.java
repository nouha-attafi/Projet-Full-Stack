package tn.esprit.spring.event.demo.Auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object (DTO) for authentication requests.
 * Contains user credentials (email and password) required for user login.
 * Used in the authentication endpoint to capture incoming request data.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthenticationRequest {

    /**
     * User's email address for authentication.
     * This field is required and used to identify the user.
     */
    private String email;

    /**
     * User's password for authentication.
     * This field is required and used to verify the user's credentials.
     * Note: In production, ensure passwords are hashed and transmitted securely.
     */
    String password;
}