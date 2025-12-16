package tn.esprit.spring.event.demo.Auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.spring.event.demo.Model.Event;
import tn.esprit.spring.event.demo.Model.UserRegisterToken;
import tn.esprit.spring.event.demo.Repository.UserRegisterTokenRepository;
import tn.esprit.spring.event.demo.Service.EventService;
import tn.esprit.spring.event.demo.Service.UserDetailsServiceImpl;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Controller for handling authentication-related operations.
 * Manages user registration, authentication, token refresh, logout,
 * and token-based client registration.
 */
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@RestController
@RequestMapping("/apii/auth")
public class AuthenticationController {

    private final AuthenticationService authService; // Service for core authentication logic
    private final UserRegisterTokenRepository userRegisterTokenRepository; // Repository for user registration tokens
    private final UserDetailsServiceImpl userDetailsService; // Custom user details service implementation
    private final EventService eventService; // Service for event-related operations

    // ------------------------- //
    // GET ALL EVENTS //
    // ------------------------- //
    // Endpoint to retrieve all events from the database
    @GetMapping
    public List<Event> all() {
        return eventService.findAll();
    }

    // ------------------------- //
    // REGISTER //
    // ------------------------- //
    // Endpoint to register a new user and return authentication response
    @PostMapping("/register")
    public ResponseEntity<AuthenticationResponse> register(@RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    // ------------------------- //
    // AUTHENTICATE //
    // ------------------------- //
    // Endpoint to authenticate a user with credentials and return JWT token
    @PostMapping("/authenticate")
    public ResponseEntity<AuthenticationResponse> authenticate(@RequestBody AuthenticationRequest request) {
        return ResponseEntity.ok(authService.authenticate(request));
    }

    // ------------------------- //
    // REFRESH TOKEN //
    // ------------------------- //
    // Endpoint to refresh the JWT token using the refresh token
    @PostMapping("/refresh-token")
    public void refreshToken(HttpServletRequest request, HttpServletResponse response) throws IOException {
        authService.refreshToken(request, response);
    }

    // ------------------------- //
    // LOGOUT //
    // ------------------------- //
    // Endpoint to invalidate the current user's session and token
    @PostMapping("/logout")
    public ResponseEntity<String> logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(request, response);
        return ResponseEntity.ok("Logged out successfully");
    }

    // ------------------------- //
    // REGISTER CLIENT WITH TOKEN //
    // ------------------------- //
    // Endpoint to register a client using a valid registration token
    // Validates token presence, validity, and expiration before proceeding
    @PostMapping("/register-client")
    public ResponseEntity<?> registerClient(
            HttpServletRequest request,
            @RequestBody RegisterRequest registerRequest
    ) {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid token");
        }
        String token = authHeader.substring(7);
        Optional<UserRegisterToken> userRegisterTokenOpt = userRegisterTokenRepository.findByToken(token);
        if (userRegisterTokenOpt.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid token");
        }
        UserRegisterToken registerToken = userRegisterTokenOpt.get();
        if (userDetailsService.hasExipred(registerToken.getExpiryDateTime())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Token expired");
        }
        // Register the client
        AuthenticationResponse response = authService.registerClient(registerRequest);
        return ResponseEntity.ok(response);
    }

    // ------------------------- //
    // GET DATA BY REGISTRATION TOKEN //
    // ------------------------- //
    // Endpoint to retrieve user data associated with a registration token
    // Throws exception if token is invalid
    @GetMapping("/registration-data/{token}")
    public ResponseEntity<?> getRegistrationData(@PathVariable String token) {
        Optional<UserRegisterToken> userRegisterTokenOpt = userRegisterTokenRepository.findByToken(token);
        if (userRegisterTokenOpt.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid token");
        }
        UserRegisterToken userRegisterToken = userRegisterTokenOpt.get();
        return ResponseEntity.ok(authService.getUserByToken(userRegisterToken));
    }
}