package com.example.demo.crypto.dto;

import lombok.Data;

@Data
public class CryptoRequestDto {
	
	// 크립토종류코드
    private String cryptoTypeCode; // 01:주민번호, 02:계좌번호, 03:핸드폰번호
    
    // 크립토문자
    private String cryptoText;
	
}
