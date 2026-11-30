package com.example.demo;

import org.jasypt.encryption.pbe.StandardPBEStringEncryptor;

import lombok.extern.log4j.Log4j2;

@Log4j2
public class JasyptTest {
	public static void main(String[] args) {
		
		StandardPBEStringEncryptor jasypt = new StandardPBEStringEncryptor();
	    jasypt.setPassword("testKey"); // -Djasypt.encryptor.password 값
	    jasypt.setAlgorithm("PBEWithMD5AndDES");

	    String target = "12341!"; // 실제 운영 DB 비밀번호
	    
	    //	암호화
	    String encrypted = jasypt.encrypt(target);
	    log.info("encrypted:::" + encrypted); // H0ACLo2FmMwValO+Kt82HA==
	    
	    // 복호화
	    String decrypted = jasypt.decrypt("H0ACLo2FmMwValO+Kt82HA==");
	    log.info("decrypted:::" + decrypted);
	}
	
}
