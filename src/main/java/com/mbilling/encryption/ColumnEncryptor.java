package com.mbilling.encryption;

import java.util.regex.Pattern;

/**
 * 휴대폰·계좌 컬럼의 저장/조회 규칙. 화면 서비스는 EncryptTypeHandler를 거치고, 배치는 직접 호출한다.
 *
 * 전환 중에는 한 컬럼에 평문과 암호문이 섞인다. 숫자와 전화번호 기호로만 된 값은 평문,
 * 나머지는 암호문으로 본다. 그래서 이름처럼 글자가 들어가는 컬럼에는 쓸 수 없다.
 */
public class ColumnEncryptor {

    private static final Pattern PLAIN = Pattern.compile("[0-9+() -]*");

    private final Encryptor encryptor;
    private final boolean writeEnabled;

    /** @param writeEnabled false면 평문 그대로 저장한다. 조회는 항상 평문과 암호문을 모두 읽는다. */
    public ColumnEncryptor(Encryptor encryptor, boolean writeEnabled) {
        this.encryptor = encryptor;
        this.writeEnabled = writeEnabled;
    }

    public String toColumn(String value) {
        if (!writeEnabled || value == null || value.isEmpty()) {
            return value;
        }
        if (!isPlain(value)) {
            // 이미 암호화된 값을 또 암호화하는 것도 여기서 막힌다
            throw new EncryptionException("번호 형식이 아닌 값은 암호화할 수 없음 (길이 " + value.length() + ")");
        }
        String cipher = encryptor.encrypt(value);
        if (cipher == null || isPlain(cipher)) {
            throw new EncryptionException("암호화 결과가 비었거나 암호문이 아님");
        }
        return cipher;
    }

    public String fromColumn(String value) {
        if (value == null || isPlain(value)) {
            return value;
        }
        String plain = encryptor.decrypt(value);
        if (plain == null || plain.isEmpty() || !isPlain(plain)) {
            throw new EncryptionException("복호화 결과가 비었거나 번호 형식이 아님");
        }
        return plain;
    }

    private static boolean isPlain(String value) {
        return PLAIN.matcher(value).matches();
    }
}
