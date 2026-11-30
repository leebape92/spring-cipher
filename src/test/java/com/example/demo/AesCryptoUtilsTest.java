package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Base64;

import org.junit.jupiter.api.Test;

import com.example.demo.utils.AesCryptoUtils;

import lombok.extern.slf4j.Slf4j;

@Slf4j
class AesCryptoUtilsTest {

    // 테스트용 32바이트 키 (운영 키 아님)
    private final AesCryptoUtils utils =
            new AesCryptoUtils(Base64.getEncoder().encodeToString(new byte[32]));

    @Test
    void 같은_AAD로_복호화하면_원문() {
        String enc = utils.encrypt("1234567890123", "RRN_V1");
        assertEquals("1234567890123", utils.decrypt(enc, "RRN_V1"));
    }

    @Test
    void 다른_AAD로_복호화하면_실패() {
        String enc = utils.encrypt("1234567890123", "RRN_V1");
        try {
            utils.decrypt(enc, "ACCOUNT_V1");
            fail("다른 AAD인데 복호화가 성공했습니다.");
        } catch (RuntimeException e) {
            // 예외가 발생해야 정상
        }
    }

    @Test
    void 같은_평문도_매번_다른_암호문() {
        String a = utils.encrypt("1234567890123", "RRN_V1");
        String b = utils.encrypt("1234567890123", "RRN_V1");
        assertNotEquals(a, b);
    }

    @Test
    void 키가_32바이트가_아니면_생성_실패() {
        String shortKey = Base64.getEncoder().encodeToString(new byte[16]);
        try {
            new AesCryptoUtils(shortKey);
            fail("16바이트 키인데 생성이 성공했습니다.");
        } catch (IllegalArgumentException e) {
            // 예외가 발생해야 정상
        }
    }
}