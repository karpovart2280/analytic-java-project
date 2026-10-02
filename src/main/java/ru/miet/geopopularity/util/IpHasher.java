package ru.miet.geopopularity.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class IpHasher {
    private static final String SALT = "miet-geopopularity-secret-salt-2026";
    
    public static String hash(String ip) {
        if (ip == null || ip.isBlank()) {
            return "UNKNOWN";
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update((ip + SALT).getBytes());
            byte[] digest = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Ошибка хеширования IP", e);
        }
    }
}
