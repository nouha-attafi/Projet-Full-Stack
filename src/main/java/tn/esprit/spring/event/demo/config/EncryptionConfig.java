package tn.esprit.spring.event.demo.config;

import org.jasypt.contrib.org.apache.commons.codec_1_3.DecoderException;
import org.jasypt.encryption.StringEncryptor;
import org.jasypt.encryption.pbe.StandardPBEStringEncryptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Spring configuration class for setting up Jasypt encryption beans.
 * Configures a StandardPBEStringEncryptor for encrypting/decrypting sensitive data
 * using properties from the application environment.
 * Integrates with Spring's dependency injection for secure configuration.
 */
@Configuration
public class EncryptionConfig {

    /**
     * Spring Environment for accessing application properties.
     * Used to retrieve the encryption password from configuration.
     */
    @Autowired
    private Environment environment;

    /**
     * Bean definition for StringEncryptor using Jasypt's StandardPBEStringEncryptor.
     * Configures the encryptor with a password from environment properties,
     * a specific algorithm, and a random salt generator for enhanced security.
     * @return Configured StringEncryptor instance for encryption/decryption operations
     * @throws DecoderException if there's an issue decoding configuration values
     */
    @Bean(name = "stringEncryptor")
    public StringEncryptor stringEncryptor() throws DecoderException{
        StandardPBEStringEncryptor encryptor = new StandardPBEStringEncryptor();
        // Set the encryption password from application properties (e.g., application.yml)
        encryptor.setPassword(environment.getProperty("jasypt.encryptor.password"));
        // Configure the encryption algorithm (PBEWithMD5AndDES is a standard choice; alternatives like PBEWithHMACSHA512AndAES_256 can be used for stronger security)
        encryptor.setAlgorithm("PBEWithMD5AndDES"); // You can use other algorithms if needed
        // Use a random salt generator to add uniqueness to each encryption operation
        encryptor.setSaltGenerator(new org.jasypt.salt.RandomSaltGenerator());
        return encryptor;
    }
}