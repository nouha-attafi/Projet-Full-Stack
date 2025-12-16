package tn.esprit.spring.event.demo.Auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.spring.event.demo.Model.*;
import tn.esprit.spring.event.demo.Repository.TokenRepository;
import tn.esprit.spring.event.demo.Repository.UserRegisterTokenRepository;
import tn.esprit.spring.event.demo.Repository.UserRepository;
import tn.esprit.spring.event.demo.config.JwtService;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service class responsible for handling authentication operations.
 * This includes user registration, authentication, token management,
 * refresh token logic, logout, and utility methods for encryption/decryption.
 * Integrates with JWT service for token generation and validation.
 */
@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final UserRepository userRepository; // Repository for User entity operations
    private final UserRegisterTokenRepository userRegisterTokenRepository; // Repository for UserRegisterToken entity operations
    private final PasswordEncoder passwordEncoder; // Encoder for hashing user passwords
    private final JwtService jwtService; // Service for JWT token generation and validation
    private final TokenRepository tokenRepository; // Repository for Token entity operations
    private final AuthenticationManager authenticationManager; // Spring Security's authentication manager

    @Autowired
    private StringEncryptor stringEncryptor; // Jasypt encryptor for sensitive data handling

    // -------------------------
    // REGISTER (NORMAL)
    // -------------------------
    /**
     * Registers a new user with the provided details.
     * Determines the user role based on email, builds the User entity,
     * saves it to the repository, generates JWT tokens, and saves the access token.
     * @param request Registration request containing user details
     * @return AuthenticationResponse with access and refresh tokens
     */
    public AuthenticationResponse register(RegisterRequest request) {

        Role role = determineUserRole(request); // Determine role based on email

        // Utiliser directement l'objet Address envoyé par le client
        Address address = request.getAddress();

        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .address(address)
                .phones(request.getPhones() != null ? request.getPhones() : new ArrayList<>())
                .datebirth(request.getDatebirth())
                .build();

        userRepository.save(user); // Persist the new user

        Map<String, Object> extraClaims = Map.of(
                "roles", user.getAuthorities().stream()
                        .map(auth -> auth.getAuthority())
                        .collect(Collectors.toList())
        );

        String jwtToken = jwtService.generateToken(extraClaims, user);
        String refreshToken = jwtService.generateRefreshToken(user);
        saveUserToken(user, jwtToken); // Save the access token in database

        return AuthenticationResponse.builder()
                .accessToken(jwtToken)
                .refreshToken(refreshToken)
                .build();
    }

    /**
     * Determines the role for the user based on email.
     * Defaults to CLIENT unless email matches admin pattern.
     * @param request Registration request
     * @return Role enum (ADMIN or CLIENT)
     */
    private Role determineUserRole(RegisterRequest request) {
        if (request.getEmail() == null) return Role.CLIENT;
        return "admin@gmail.com".equalsIgnoreCase(request.getEmail()) ? Role.ADMIN : Role.CLIENT;
    }

    /**
     * Parses a comma-separated address string into an Address object.
     * Expects format: street,city,state,zip
     * @param addressStr Comma-separated address string
     * @return Built Address object or null if invalid
     */
    private Address parseAddress(String addressStr) {
        if (addressStr == null || addressStr.isEmpty()) return null;
        String[] parts = addressStr.split(",");
        if (parts.length < 4) return null;

        return Address.builder()
                .street(parts[0].trim())
                .city(parts[1].trim())
                .state(parts[2].trim())
                .zip(parts[3].trim())
                .build();
    }

    // -------------------------
    // AUTHENTICATE
    // -------------------------
    /**
     * Authenticates the user with email and password.
     * Validates credentials via AuthenticationManager, revokes existing tokens,
     * generates new JWT tokens, and saves the new access token.
     * @param request Authentication request with email and password
     * @return AuthenticationResponse with new access and refresh tokens
     * @throws ResponseStatusException if user not found
     */
    public AuthenticationResponse authenticate(AuthenticationRequest request) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        revokeAllUserTokens(user); // Revoke any existing valid tokens

        Map<String, Object> extraClaims = Map.of(
                "roles", user.getAuthorities().stream()
                        .map(auth -> auth.getAuthority())
                        .collect(Collectors.toList())
        );

        String jwtToken = jwtService.generateToken(extraClaims, user);
        String refreshToken = jwtService.generateRefreshToken(user);
        saveUserToken(user, jwtToken); // Save new access token

        return AuthenticationResponse.builder()
                .accessToken(jwtToken)
                .refreshToken(refreshToken)
                .build();
    }

    // -------------------------
    // REGISTER CLIENT (TOKEN)
    // -------------------------
    /**
     * Registers a client user (default role CLIENT) without role determination.
     * Builds and saves the user, generates tokens, and saves the access token.
     * @param request Registration request for client
     * @return AuthenticationResponse with access and refresh tokens
     */
    public AuthenticationResponse registerClient(RegisterRequest request) {

        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.CLIENT)
                .build();

        userRepository.save(user); // Persist the client user

        String jwtToken = jwtService.generateToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        saveUserToken(user, jwtToken); // Save access token

        return AuthenticationResponse.builder()
                .accessToken(jwtToken)
                .refreshToken(refreshToken)
                .build();
    }

    // -------------------------
    // GET USER DATA BY TOKEN
    // -------------------------
    /**
     * Retrieves user data associated with a registration token.
     * Includes email, names, expiry date, and token validity status.
     * @param token UserRegisterToken entity
     * @return Map containing user details and token status
     */
    public Map<String, Object> getUserByToken(UserRegisterToken token) {

        Map<String, Object> data = new HashMap<>();
        data.put("email", token.getUser().getEmail());
        data.put("firstname", token.getUser().getFirstName());
        data.put("lastname", token.getUser().getLastName());
        data.put("expiryDate", token.getExpiryDateTime());
        data.put("tokenValid", token.getExpiryDateTime().isAfter(LocalDateTime.now()));

        return data;
    }

    // -------------------------
    // TOKEN MANAGEMENT
    // -------------------------
    /**
     * Revokes all valid tokens associated with a user.
     * Marks them as expired and revoked in the database.
     * @param user User entity whose tokens to revoke
     */
    private void revokeAllUserTokens(User user) {
        var validTokens = tokenRepository.findAllValidTokenByUser(user.getId());
        validTokens.forEach(token -> {
            token.setExpired(true);
            token.setRevoked(true);
        });
        tokenRepository.saveAll(validTokens);
    }

    /**
     * Saves a new token for the user in the database.
     * @param user User entity
     * @param jwtToken JWT access token string
     */
    private void saveUserToken(User user, String jwtToken) {
        Token token = Token.builder()
                .user(user)
                .token(jwtToken)
                .tokenType(TokenType.BEARER)
                .expired(false)
                .revoked(false)
                .build();
        tokenRepository.save(token);
    }

    // -------------------------
    // REFRESH TOKEN
    // -------------------------
    /**
     * Refreshes the access token using a valid refresh token.
     * Extracts user email from refresh token, validates it, generates new access token,
     * revokes old tokens, saves new one, and writes response to output stream.
     * @param request HTTP request containing Authorization header
     * @param response HTTP response for writing JSON
     * @throws IOException if writing to response fails
     */
    public void refreshToken(HttpServletRequest request, HttpServletResponse response) throws IOException {

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return;

        String refreshToken = authHeader.substring(7);
        String userEmail = jwtService.ExtractUsername(refreshToken);

        if (userEmail == null) return;

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (!jwtService.isTokenValid(refreshToken, user)) return;

        String newAccessToken = jwtService.generateToken(user);
        revokeAllUserTokens(user);
        saveUserToken(user, newAccessToken);

        AuthenticationResponse authResponse = AuthenticationResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken)
                .build();

        new ObjectMapper().writeValue(response.getOutputStream(), authResponse);
    }

    // -------------------------
    // LOGOUT
    // -------------------------
    /**
     * Logs out the user by revoking all valid tokens associated with the provided token.
     * Extracts user from token and revokes if valid.
     * @param request HTTP request containing Authorization header
     * @param response HTTP response (not used in this implementation)
     */
    public void logout(HttpServletRequest request, HttpServletResponse response) {

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return;

        String token = authHeader.substring(7);
        String userEmail = jwtService.ExtractUsername(token);

        if (userEmail == null) return;

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (jwtService.isTokenValid(token, user)) {
            revokeAllUserTokens(user);
        }
    }

    // -------------------------
    // ENCRYPT / DECRYPT UTIL
    // -------------------------
    /**
     * Encrypts a plaintext string using Jasypt encryptor.
     * @param plaintext String to encrypt
     * @return Encrypted string
     */
    public String encrypt(String plaintext) {
        return stringEncryptor.encrypt(plaintext);
    }

    /**
     * Decrypts an encrypted string using Jasypt encryptor.
     * @param encryptedText Encrypted string to decrypt
     * @return Decrypted plaintext
     */
    public String decrypt(String encryptedText) {
        return stringEncryptor.decrypt(encryptedText);
    }
}