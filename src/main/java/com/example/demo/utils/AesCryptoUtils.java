package com.example.demo.utils;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AesCryptoUtils {

    // AES-GCM: 암호화 + 변조 검증(인증 태그)을 함께 제공, 패딩 불필요
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;    // GCM 권장 IV 길이(바이트)
    private static final int TAG_LENGTH = 128;  // 인증 태그 길이(비트)

    private final SecureRandom secureRandom = new SecureRandom();
    private final SecretKeySpec keySpec;

    // 키는 소스에 두지 않고 환경변수 CRYPTO_AES_KEY(Base64 인코딩된 32바이트)로 주입
    // 값이 없으면 애플리케이션 기동 시점에 바로 실패함
    public AesCryptoUtils(@Value("${crypto.aes.key}") String base64Key) {
        byte[] key = Base64.getDecoder().decode(base64Key);
        if (key.length != 32) {
            throw new IllegalArgumentException("AES-256 키는 32바이트여야 합니다. (현재 " + key.length + "바이트)");
        }
        this.keySpec = new SecretKeySpec(key, "AES");
    }

    // 암호화: 호출할 때마다 새 IV 생성 → 같은 평문도 매번 다른 암호문
    // aad: 암호문에 저장되지 않지만 복호화 때 같은 값이어야 함 (타입 구분용)
    public String encrypt(String plainText, String aad) {
        if (plainText == null || plainText.isBlank()) return plainText;
        try {
            byte[] iv = new byte[IV_LENGTH];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new GCMParameterSpec(TAG_LENGTH, iv));
            cipher.updateAAD(aad.getBytes(StandardCharsets.UTF_8)); // doFinal 전에 호출
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            // 저장 형식: [IV 12바이트][암호문 + 태그] → Base64
            ByteBuffer buffer = ByteBuffer.allocate(iv.length + encrypted.length);
            buffer.put(iv).put(encrypted);
            String result = Base64.getEncoder().encodeToString(buffer.array());
            return result;
        } catch (Exception e) {
            throw new RuntimeException("Encryption failed", e);
        }
    }
    
    // 복호화: AAD가 다르거나 암호문이 변조되면 예외 발생
    public String decrypt(String cipherText, String aad) {
        if (cipherText == null || cipherText.isBlank()) return cipherText;
        try {
            ByteBuffer buffer = ByteBuffer.wrap(Base64.getDecoder().decode(cipherText));

            byte[] iv = new byte[IV_LENGTH];
            buffer.get(iv);
            byte[] encrypted = new byte[buffer.remaining()];
            buffer.get(encrypted);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, new GCMParameterSpec(TAG_LENGTH, iv));
            cipher.updateAAD(aad.getBytes(StandardCharsets.UTF_8));
            byte[] decrypted = cipher.doFinal(encrypted);
            String result = new String(decrypted, StandardCharsets.UTF_8);
            return result;
        } catch (Exception e) {
            throw new RuntimeException("Decryption failed", e);
        }
    }
}