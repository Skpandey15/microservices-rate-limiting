package com.myapp.progress.util;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Decodes JWT payload without cryptographic verification.
 * The API gateway (upstream) already validates the JWT signature.
 * This utility simply extracts claims from the trusted token.
 */
public class JwtUtil {

    private JwtUtil() {}

    /**
     * Extracts the email (sub claim) from a Bearer JWT token.
     * @param authorizationHeader  e.g. "Bearer eyJ..."
     * @return the email address from the sub claim
     */
    public static String extractEmail(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new IllegalArgumentException("Missing or invalid Authorization header");
        }
        String token = authorizationHeader.substring(7);
        return extractSubFromToken(token);
    }

    private static String extractSubFromToken(String token) {
        String[] parts = token.split("\\.");
        if (parts.length < 2) {
            throw new IllegalArgumentException("Invalid JWT format");
        }
        try {
            // Decode the payload (second part)
            String payloadBase64 = parts[1];
            // Add padding if needed
            int padding = payloadBase64.length() % 4;
            if (padding == 2) payloadBase64 += "==";
            else if (padding == 3) payloadBase64 += "=";

            byte[] decodedBytes = Base64.getUrlDecoder().decode(payloadBase64);
            String payload = new String(decodedBytes, StandardCharsets.UTF_8);

            // Simple JSON extraction of "sub" field
            return extractJsonField(payload, "sub");
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to decode JWT payload: " + e.getMessage());
        }
    }

    private static String extractJsonField(String json, String field) {
        String search = "\"" + field + "\"";
        int idx = json.indexOf(search);
        if (idx == -1) {
            throw new IllegalArgumentException("Field '" + field + "' not found in JWT payload");
        }
        int colonIdx = json.indexOf(':', idx + search.length());
        int startQuote = json.indexOf('"', colonIdx + 1);
        int endQuote = json.indexOf('"', startQuote + 1);
        return json.substring(startQuote + 1, endQuote);
    }
}
