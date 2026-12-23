package com.fasterxml.uuid.impl;

import java.security.SecureRandom;
import java.util.Arrays;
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
        Arrays.fill(bytes, 8, 16, (byte) 0xFF);
        UUID uuid = Generators.randomBasedGenerator(new FixedSecureRandom(bytes)).generate();

        assertEquals(4, uuid.version());
        assertEquals(2, uuid.variant());
        assertEquals("00000000-0000-4000-bfff-ffffffffffff", uuid.toString());

        // ... and the last byte is no exception
        bytes[15] = (byte) 0x00;
        UUID uuid2 = Generators.randomBasedGenerator(new FixedSecureRandom(bytes)).generate();

        assertEquals("00000000-0000-4000-bfff-ffffffffff00", uuid2.toString());
        assertNotEquals(uuid, uuid2);
    }
}
