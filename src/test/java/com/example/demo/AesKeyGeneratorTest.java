package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.security.SecureRandom;
import java.util.Base64;

import org.junit.jupiter.api.Test;


class AesKeyGeneratorTest {
	
    @Test
    void generateAes256Key() {
        byte[] key = new byte[32];              // AES-256 = 32바이트
        new SecureRandom().nextBytes(key);      // 암호학적으로 안전한 난수
        String base64Key = Base64.getEncoder().encodeToString(key);

        System.out.println("CRYPTO_AES_KEY=" + base64Key);

        // 디코딩했을 때 32바이트인지 확인 
        assertEquals(32, Base64.getDecoder().decode(base64Key).length);
        
        // Run As > Run Configurations > Spring Boot App > 프로젝트 > Environment 탭 > Add
        
    }
}
