package com.mbilling.encryption;

/**
 * 암호화 솔루션 호출부. 큐브원 API는 이 인터페이스의 구현체 한 곳에서만 부른다.
 * 여러 스레드가 동시에 호출한다. 솔루션이 오류 코드를 주면 EncryptionException으로 바꿔 던진다.
 */
public interface Encryptor {

    String encrypt(String plain);

    String decrypt(String cipher);
}
