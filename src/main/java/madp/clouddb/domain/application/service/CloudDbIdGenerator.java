package madp.clouddb.domain.application.service;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

@Component
public class CloudDbIdGenerator {

    private static final String BASE62_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    public String generate(String projectId) {
        String input = projectId + ":" + System.currentTimeMillis() + ":" + UUID.randomUUID();
        byte[] hash = digestSHA256(input);
        return base62Encode(hash).substring(0, 16).toLowerCase();
    }

    private byte[] digestSHA256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    private String base62Encode(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        int value = 0;
        int bits = 0;
        for (byte b : bytes) {
            value = (value << 8) | (b & 0xFF);
            bits += 8;
            while (bits >= 6) {
                bits -= 6;
                sb.append(BASE62_CHARS.charAt((value >> bits) & 0x3F));
            }
        }
        if (bits > 0) {
            sb.append(BASE62_CHARS.charAt((value << (6 - bits)) & 0x3F));
        }
        return sb.toString();
    }
}
