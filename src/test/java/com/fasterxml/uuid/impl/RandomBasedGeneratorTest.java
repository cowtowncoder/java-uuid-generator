package com.fasterxml.uuid.impl;

import java.security.SecureRandom;
import java.util.UUID;

import com.fasterxml.uuid.Generators;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class focusing on verifying functionality provided by
 * {@link RandomBasedGenerator}.
 *
 * @since 5.2.1
 */
public class RandomBasedGeneratorTest
{
    /**
     * {@link SecureRandom} that hands out a caller-supplied byte sequence, so that
     * generation becomes deterministic.
     */
    static class FixedSecureRandom extends SecureRandom
    {
        private static final long serialVersionUID = 1L;

        private final byte[] _bytes;

        public FixedSecureRandom(byte[] bytes) { _bytes = bytes; }

        @Override
        public void nextBytes(byte[] buffer) {
            System.arraycopy(_bytes, 0, buffer, 0, buffer.length);
        }
    }

    /**
     * Each of the 16 bytes taken from the {@link SecureRandom} has to end up in the
     * generated UUID: the high 64 bits are built from the first 8 bytes and the low
     * 64 bits from the last 8 bytes (version and variant bits excepted).
     */
    @Test
    public void testAllRandomBytesUsed()
    {
        byte[] bytes = new byte[16];
        for (int i = 0; i < bytes.length; ++i) {
            bytes[i] = (byte) (0xF0 + i);
        }
        UUID uuid = Generators.randomBasedGenerator(new FixedSecureRandom(bytes)).generate();

        // all bytes in order, except for version (byte 6) and variant (byte 8) bits
        assertEquals("f0f1f2f3-f4f5-46f7-b8f9-fafbfcfdfeff", uuid.toString());
    }
}
