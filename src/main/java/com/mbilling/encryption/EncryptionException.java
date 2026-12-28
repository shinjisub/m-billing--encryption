package com.mbilling.encryption;

/** 메시지는 로그에 남으므로 평문을 담지 않는다. */
public class EncryptionException extends RuntimeException {

    public EncryptionException(String message) {
        super(message);
    }
}
