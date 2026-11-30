package com.example.demo.crypto;

public enum CryptoType {

    // 코드, 이름, AAD, 최소길이, 최대길이
    // AAD 값은 한 번 정하면 절대 바꾸면 안 됨 (바꾸면 기존 암호문 복호화 불가)
    RRN("01", "주민번호", "RRN_V1", 13, 13),
    ACCOUNT("02", "계좌번호", "ACCOUNT_V1", 10, 14),
    PHONE("03", "핸드폰번호", "PHONE_V1", 10, 11);

    private final String code;
    private final String label;
    private final String aad;
    private final int minLength;
    private final int maxLength;

    CryptoType(String code, String label, String aad, int minLength, int maxLength) {
        this.code = code;
        this.label = label;
        this.aad = aad;
        this.minLength = minLength;
        this.maxLength = maxLength;
    }

    public static CryptoType fromCode(String code) {
        for (CryptoType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("지원하지 않는 코드값입니다: " + code);
    }

    public void validate(String text) {
        if (text.length() < minLength || text.length() > maxLength) {
            String range = (minLength == maxLength) ? minLength + "자리" : minLength + "~" + maxLength + "자리";
            throw new IllegalArgumentException(label + "는 " + range + "여야 합니다.");
        }
    }

    public String aad() {
        return aad;
    }

    public String label() {
        return label;
    }
}