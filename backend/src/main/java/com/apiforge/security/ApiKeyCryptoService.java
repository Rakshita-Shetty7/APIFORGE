package com.apiforge.security;

import com.apiforge.entity.EnvironmentType;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

@Service
public class ApiKeyCryptoService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    public record GeneratedKey(String rawKey, String keyPrefix, String keyHash) {}

    public GeneratedKey generateKey(EnvironmentType envType) {
        String envTag = switch (envType) {
            case DEVELOPMENT -> "dev";
            case STAGING -> "stg";
            case PRODUCTION -> "prod";
        };
        byte[] prefixBytes = new byte[6];
        byte[] secretBytes = new byte[24];
        SECURE_RANDOM.nextBytes(prefixBytes);
        SECURE_RANDOM.nextBytes(secretBytes);

        String publicId = HEX.formatHex(prefixBytes);
        String secret = HEX.formatHex(secretBytes);
        String keyPrefix = "af_" + envTag + "_" + publicId;
        String rawKey = keyPrefix + "_" + secret;
        String keyHash = sha256Hex(rawKey);
        return new GeneratedKey(rawKey, keyPrefix, keyHash);
    }

    public String extractPrefix(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) return null;
        String[] parts = rawKey.split("_", 4);
        if (parts.length < 4 || !"af".equals(parts[0])) {
            return null;
        }
        return parts[0] + "_" + parts[1] + "_" + parts[2];
    }

    public boolean verifyKey(String rawKey, String storedHash) {
        if (rawKey == null || storedHash == null) return false;
        String computed = sha256Hex(rawKey);
        return MessageDigest.isEqual(
                computed.getBytes(StandardCharsets.UTF_8),
                storedHash.getBytes(StandardCharsets.UTF_8)
        );
    }

    public String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HEX.formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
