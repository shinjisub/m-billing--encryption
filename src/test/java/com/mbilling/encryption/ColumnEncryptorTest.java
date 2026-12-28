package com.mbilling.encryption;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ColumnEncryptorTest {

    private final ColumnEncryptor on = new ColumnEncryptor(new FakeEncryptor(), true);
    private final ColumnEncryptor off = new ColumnEncryptor(new FakeEncryptor(), false);

    @ParameterizedTest
    @ValueSource(strings = {"01012345678", "010-1234-5678", "+82 10-1234-5678", "110-123-456789"})
    void 암호화해서_저장하고_원본으로_읽는다(String plain) {
        String cipher = on.toColumn(plain);
        assertNotEquals(plain, cipher);
        assertEquals(plain, on.fromColumn(cipher));
    }

    @Test
    void 저장_암호화를_꺼도_암호문은_읽는다() {
        assertEquals("01012345678", off.toColumn("01012345678"));
        assertEquals("01012345678", off.fromColumn(on.toColumn("01012345678")));
    }

    @Test
    void 아직_평문인_값은_그대로_읽는다() {
        assertEquals("010-1234-5678", on.fromColumn("010-1234-5678"));
    }

    @Test
    void null과_빈값은_그대로_둔다() {
        assertNull(on.toColumn(null));
        assertNull(on.fromColumn(null));
        assertEquals("", on.toColumn(""));
        assertEquals("", on.fromColumn(""));
    }

    @Test
    void 이미_암호화된_값은_다시_암호화하지_않고_막는다() {
        String cipher = on.toColumn("01012345678");
        EncryptionException e = assertThrows(EncryptionException.class, () -> on.toColumn(cipher));
        assertFalse(e.getMessage().contains(cipher));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "01012345678", "-1"})
    void 솔루션이_암호문이_아닌_값을_주면_저장하지_않는다(String broken) {
        ColumnEncryptor encryptor = new ColumnEncryptor(returning(broken), true);
        assertThrows(EncryptionException.class, () -> encryptor.toColumn("01012345678"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "ERROR"})
    void 복호화_결과가_이상하면_화면에_내보내지_않는다(String broken) {
        ColumnEncryptor encryptor = new ColumnEncryptor(returning(broken), true);
        assertThrows(EncryptionException.class, () -> encryptor.fromColumn("암호문"));
    }

    private static Encryptor returning(String value) {
        return new Encryptor() {
            @Override
            public String encrypt(String plain) {
                return value;
            }

            @Override
            public String decrypt(String cipher) {
                return value;
            }
        };
    }
}
