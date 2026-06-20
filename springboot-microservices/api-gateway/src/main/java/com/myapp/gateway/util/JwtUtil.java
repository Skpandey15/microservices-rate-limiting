package com.myapp.gateway.util;

import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Date;

@Component
@Slf4j
public class JwtUtil {

    @Value("${jwt.public-key-location}")
    private String publicKeyLocation;

    private RSAPublicKey publicKey;

    private RSAPublicKey getPublicKey() {
        if (publicKey == null) {
            publicKey = loadPublicKey();
        }
        return publicKey;
    }

    private String loadKeyContent(String location) throws IOException {
        if (location.startsWith("file:")) {
            String filePath = location.substring(5);
            return Files.readString(Paths.get(filePath), StandardCharsets.UTF_8);
        } else {
            String classpathLocation = location.replace("classpath:", "");
            InputStream inputStream = getClass().getClassLoader().getResourceAsStream(classpathLocation);
            if (inputStream == null) {
                throw new RuntimeException("Key file not found at: " + location);
            }
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private RSAPublicKey loadPublicKey() {
        try {
            String keyContent = loadKeyContent(publicKeyLocation);
            keyContent = keyContent
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replaceAll("\\s+", "");

            byte[] keyBytes = Base64.getDecoder().decode(keyContent);
            X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            PublicKey pk = keyFactory.generatePublic(spec);
            return (RSAPublicKey) pk;
        } catch (IOException | NoSuchAlgorithmException | InvalidKeySpecException e) {
                throw new RuntimeException("Key file not found at: " + location);
            }
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException | NoSuchAlgorithmException | InvalidKeySpecException e) { // CB-FIX: CWE-UNKNOWN — define-dedicated-exception
            throw new RuntimeException("Failed to load public key", e);
        }
    }
            JWSVerifier verifier = new RSASSAVerifier(getPublicKey());

            if (!signedJWT.verify(verifier)) {
                log.warn("JWT signature verification failed");
                return false;
            }

            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
            Date expirationTime = claims.getExpirationTime();
            if (expirationTime != null && expirationTime.before(new Date())) {
                log.warn("JWT token has expired");
                return false;
            }

            return true;
        } catch (Exception e) {
            log.error("JWT validation error: {}", e.getMessage());
            return false;
        }
    }

    public JWTClaimsSet extractClaims(String token) {
        try {
            SignedJWT signedJWT = SignedJWT.parse(token);
            return signedJWT.getJWTClaimsSet();
        } catch (Exception e) {
            throw new RuntimeException("Failed to extract JWT claims", e);
        }
    }

    public String extractEmail(String token) {
        try {
            return signedJWT.getJWTClaimsSet();
        } catch (ParseException e) { // CB-FIX: CWE-UNKNOWN — define-dedicated-exception
            throw new RuntimeException("Failed to extract JWT claims", e);
        }
    }
    }

    public String extractUserId(String token) {
        try {
            return (String) extractClaims(token).getClaim("userId");
        } catch (Exception e) {
            log.error("Failed to extract userId from token: {}", e.getMessage());
            return null;
        }
    }

    public String extractRole(String token) {
        try {
            return (String) extractClaims(token).getClaim("role");
        } catch (Exception e) {
            log.error("Failed to extract role from token: {}", e.getMessage());
            return null;
        }
    }
}
