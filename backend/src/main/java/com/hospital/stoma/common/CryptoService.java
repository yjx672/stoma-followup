package com.hospital.stoma.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

/** 手机号脱敏、哈希与可逆加密；严禁日志输出明文手机号。 */
@Component
public class CryptoService {
    private final String salt;
    private final String aesKey;

    public CryptoService(@Value("${app.phone-salt:stoma-phone-salt}") String salt,
                         @Value("${app.aes-key:stoma-followup-aes-key-change-me}") String aesKey) {
        this.salt = salt;
        this.aesKey = aesKey;
    }

    public String sha256Hex(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 计算失败", e);
        }
    }

    public String phoneHash(String phone) {
        return sha256Hex(salt + phone);
    }

    public String maskPhone(String phone) {
        if (phone == null) return null;
        String p = phone.trim();
        if (p.length() >= 7) {
            return p.substring(0, 3) + "****" + p.substring(p.length() - 4);
        }
        return "***";
    }

    public void validatePhone(String phone) {
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw BizException.badRequest("请输入正确的11位手机号");
        }
    }

    public String encryptPhone(String plain) {
        if (plain == null) return null;
        try {
            byte[] keyBytes = Arrays.copyOf(MessageDigest.getInstance("SHA-256").digest(aesKey.getBytes(StandardCharsets.UTF_8)), 32);
            byte[] iv = new byte[12];
            new SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(keyBytes, "AES"), new GCMParameterSpec(128, iv));
            byte[] cipherText = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] merged = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, merged, 0, iv.length);
            System.arraycopy(cipherText, 0, merged, iv.length, cipherText.length);
            return Base64.getEncoder().encodeToString(merged);
        } catch (Exception e) {
            throw new IllegalStateException("手机号加密失败", e);
        }
    }

    public String decryptPhone(String cipherText) {
        if (cipherText == null) return null;
        try {
            byte[] merged = Base64.getDecoder().decode(cipherText);
            byte[] iv = Arrays.copyOfRange(merged, 0, 12);
            byte[] data = Arrays.copyOfRange(merged, 12, merged.length);
            byte[] keyBytes = Arrays.copyOf(MessageDigest.getInstance("SHA-256").digest(aesKey.getBytes(StandardCharsets.UTF_8)), 32);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(keyBytes, "AES"), new GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(data), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }
}