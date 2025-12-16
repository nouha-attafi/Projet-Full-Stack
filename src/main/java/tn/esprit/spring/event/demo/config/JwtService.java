package tn.esprit.spring.event.demo.config;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

/**
 * Service class for handling JSON Web Token (JWT) operations.
 * Provides methods for generating, validating, and extracting claims from JWT tokens.
 * Uses HS256 algorithm with a base64-encoded secret key for signing.
 * Manages access tokens (24-hour expiration) and refresh tokens (7-day expiration).
 */
@Service
public class JwtService {

    /**
     * Base64-encoded secret key for signing JWT tokens.
     * This key should be securely managed and rotated periodically in production.
     * Length must be at least 256 bits for HS256 algorithm.
     */
    private static final String SECRET_KEY ="SZKocK5l8aTvUXxordS5P7RqIh6/CRzvz/P6xwICRT2cTZx+oSwIYjYnJx5uL0N/wENxYFBApEkO1pggqaj7x0vprdMSBv0ePWZeyoFHUN5ETDp7OMtntwCs/b1tLdTlKR8FVjPc25GiLdTQ00/pDM0nPSVyW0MAOCT9Nf/QBelvdQwqnY5zpbJ3voxlX72SFKS6Qu9z7Z54OzNbQxifoUmNaP62EVSN0WcwJdzDGN0As0NSoRRZvsPv9C+5rBvb4UmU3Nuebtc7uMvwkCQlk8XxPhWIx5Dx2oljZrZvrabiqpxPU2rYZO/scZw9yjJrayiOCOJY1vADns4PIQ5WrRRvVUjq6FlcmX+iypXQFUo=" ;

    /**
     * Expiration time for access tokens in milliseconds (24 hours).
     * Determines the validity duration of short-lived access tokens.
     */
    private static final long EXPIRATION = 86400000 ;

    /**
     * Expiration time for refresh tokens in milliseconds (7 days).
     * Determines the validity duration of long-lived refresh tokens.
     */
    private static final long REFRESH_TOKEN = 604800000;

    /**
     * Extracts the username (subject) claim from the JWT token.
     * @param token The JWT token string
     * @return Username (email) from the token's subject claim
     */
    public String ExtractUsername(String token) {
        return  extractClaim(token, Claims::getSubject ) ;
    }

    /**
     * Generic method to extract a specific claim from the JWT token using a resolver function.
     * @param <T> Type of the claim to extract
     * @param token The JWT token string
     * @param claimsResolver Function to resolve the claim from Claims object
     * @return Extracted claim value
     */
    public <T>  T extractClaim(String  token, Function<Claims,T> claimsResolver){
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Builds a JWT token with extra claims, user details, and specified expiration.
     * Signs the token using the secret key and HS256 algorithm.
     * @param extraClaims Additional claims to include in the token
     * @param userDetails User details for the token subject and issuance
     * @param expiration Token expiration time in milliseconds
     * @return Signed JWT token string
     */
    private String buildToken(
            Map <String , Object> extraClaims ,
            UserDetails userDetails,
            long expiration ){
        return Jwts
                .builder()
                .setClaims(extraClaims)
                .setSubject(userDetails.getUsername())
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration( new Date( System.currentTimeMillis()+expiration))
                .signWith( getSignInKey(),SignatureAlgorithm.HS256)
                .compact();

    }

    /**
     * Generates an access token with extra claims for the user.
     * Uses the standard expiration time.
     * @param extraClaims Additional claims (e.g., roles) to include
     * @param userDetails User details for the token
     * @return Generated access token string
     */
    public String generateToken(
            Map<String, Object> extraClaims,
            UserDetails userDetails

    ) {
        return buildToken(extraClaims, userDetails, EXPIRATION);
    }

    /**
     * Generates an access token without extra claims for the user.
     * Convenience method calling the overloaded generateToken.
     * @param userDetails User details for the token
     * @return Generated access token string
     */
    public String generateToken(UserDetails userDetails){
        return generateToken(new HashMap<>(),userDetails);
    }

    /**
     * Generates a refresh token for the user.
     * Uses the refresh token expiration time.
     * @param userDetails User details for the token
     * @return Generated refresh token string
     */
    public String generateRefreshToken(UserDetails  userDetails){
        return buildToken(new HashMap<>(), userDetails, REFRESH_TOKEN);
    }

    /**
     * Validates a JWT token against user details.
     * Checks if the token's subject matches the username and is not expired.
     * @param Token The JWT token string
     * @param userDetails User details to validate against
     * @return True if token is valid, false otherwise
     */
    public Boolean isTokenValid(String Token, UserDetails  userDetails) {
        final String username = ExtractUsername(Token);
        return( username.equals(userDetails.getUsername())&&!isTokenExpired(Token));
    }

    /**
     * Checks if the JWT token is expired.
     * @param token The JWT token string
     * @return True if token is expired, false otherwise
     */
    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    /**
     * Extracts the expiration date claim from the JWT token.
     * @param token The JWT token string
     * @return Expiration Date from the token
     */
    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * Extracts all claims from the JWT token.
     * Parses and verifies the token signature using the secret key.
     * @param token The JWT token string
     * @return Claims object containing all token data
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSignInKey())
                .build()
                .parseClaimsJws(token)
                .getBody();

    }

    /**
     * Generates the signing key from the base64-encoded secret.
     * Uses HMAC-SHA algorithm for key derivation.
     * @return Key object for signing JWT tokens
     */
    private Key getSignInKey() {
        byte[] keyByte = Decoders.BASE64.decode(SECRET_KEY);
        return Keys.hmacShaKeyFor(keyByte);
    }

}