package com.mbilling.encryption;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** 테스트용 가짜 솔루션. 실제 암호화가 아니다. */
class FakeEncryptor implements Encryptor {

    @Override
    public String encrypt(String plain) {
        return Base64.getEncoder().encodeToString(("enc:" + plain).getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public String decrypt(String cipher) {
        String decoded = new String(Base64.getDecoder().decode(cipher), StandardCharsets.UTF_8);
        return decoded.substring("enc:".length());
    }
}
