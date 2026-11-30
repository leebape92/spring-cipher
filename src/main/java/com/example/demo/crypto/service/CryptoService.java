package com.example.demo.crypto.service;

import org.springframework.stereotype.Service;

import com.example.demo.crypto.CryptoType;
import com.example.demo.crypto.dto.CryptoRequestDto;
import com.example.demo.utils.AesCryptoUtils;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CryptoService {

    private final AesCryptoUtils aesCryptoUtils; // 공통 암복호화 유틸

    // 암호화 통합 진입점
    public String encrypt(CryptoRequestDto cryptoRequestDto) {
    	
        if (cryptoRequestDto.getCryptoTypeCode() == null || cryptoRequestDto.getCryptoTypeCode().isBlank()) {
            throw new IllegalArgumentException("암호화할 코드가 없습니다.");
        }
    	
        if (cryptoRequestDto.getCryptoText() == null || cryptoRequestDto.getCryptoText().isBlank()) {
            throw new IllegalArgumentException("암호화할 데이터가 없습니다.");
        }

        CryptoType cryptoType = CryptoType.fromCode(cryptoRequestDto.getCryptoTypeCode());
        cryptoType.validate(cryptoRequestDto.getCryptoText());

        // 타입별 AAD를 넣어서 암호화 → 다른 타입으로는 복호화 불가
        String encryptedText = aesCryptoUtils.encrypt(cryptoRequestDto.getCryptoText(), cryptoType.aad());
        return encryptedText;
    }

    // 복호화 통합 진입점
    public String decrypt(CryptoRequestDto cryptoRequestDto) {
    	
        if (cryptoRequestDto.getCryptoTypeCode() == null || cryptoRequestDto.getCryptoTypeCode().isBlank()) {
            throw new IllegalArgumentException("복호화할 코드가 없습니다.");
        }
    	
        if (cryptoRequestDto.getCryptoText() == null || cryptoRequestDto.getCryptoText().isBlank()) {
            throw new IllegalArgumentException("복호화할 데이터가 없습니다.");
        }

        CryptoType cryptoType = CryptoType.fromCode(cryptoRequestDto.getCryptoTypeCode());
        
        String decryptedText;
        
        try {
        	decryptedText = aesCryptoUtils.decrypt(cryptoRequestDto.getCryptoText(), cryptoType.aad());
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(
            		cryptoType.label() + "(" + cryptoRequestDto.getCryptoTypeCode() + ") 타입에 맞지 않는 암호문이거나 키가 일치하지 않습니다.", e);
        }
        return decryptedText;
    }
}