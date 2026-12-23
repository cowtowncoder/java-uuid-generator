package com.fasterxml.uuid.impl;

import java.io.IOException;
import java.util.Random;
import java.util.UUID;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.UUIDClock;
import com.fasterxml.uuid.UUIDTimer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class focusing on verifying functionality provided by
 * {@link UUIDUtil}.
 *<p>
 * NOTE: some of {@code UUIDUtil} testing is via main
 * {@link com.fasterxml.uuid.UUIDTest}.
 */
public class UUIDUtilTest
{
    final static int TEST_REPS = 1_000_000;

    // Fixed clock so that timestamps can be verified exactly
    private final static long FIXED_TIME_MSECS = 1_700_000_000_123L;

    private final static UUIDClock FIXED_CLOCK = new UUIDClock() {
        @Override
        public long currentTimeMillis() {
            return FIXED_TIME_MSECS;
        }
    };

    @Test
    public void testNilUUID() {
        UUID nil = UUIDUtil.nilUUID();
        // Should be all zeroes:
        assertEquals(0L, nil.getMostSignificantBits());
        assertEquals(0L, nil.getLeastSignificantBits());
    }

    @Test
    public void testMaxUUID() {
        UUID max = UUIDUtil.maxUUID();
        // Should be all ones:
        assertEquals(~0, max.getMostSignificantBits());
        assertEquals(~0, max.getLeastSignificantBits());
    }

    @Test
    public void testExtractTimestampUUIDTimeBased() {
        TimeBasedGenerator generator = Generators.timeBasedGenerator();
        final Random rnd = new Random(1);
        for (int i = 0; i < TEST_REPS; i++) {
            long rawTimestamp = rnd.nextLong() >>> 4;
            UUID uuid = generator.construct(rawTimestamp);
            assertEquals(rawTimestamp, UUIDUtil._getRawTimestampFromUuidV1(uuid));
        }
    }

    @Test
    public void testExtractTimestampUUIDTimeBasedFixedClock() throws IOException {
        UUID uuid = Generators.timeBasedGenerator(null, new UUIDTimer(new Random(1), null, FIXED_CLOCK)).generate();
        assertEquals(FIXED_TIME_MSECS, UUIDUtil.extractTimestamp(uuid));
    }


    @Test
    public void testExtractTimestampUUIDTimeBasedReordered() {
        TimeBasedReorderedGenerator generator = Generators.timeBasedReorderedGenerator();
        final Random rnd = new Random(2);
        for (int i = 0; i < TEST_REPS; i++) {
            long rawTimestamp = rnd.nextLong() >>> 4;
            UUID uuid = generator.construct(rawTimestamp);
            assertEquals(rawTimestamp, UUIDUtil._getRawTimestampFromUuidV6(uuid));
        }
    }

    @Test
    public void testExtractTimestampUUIDTimeBasedReorderedFixedClock() throws IOException {
        UUID uuid = Generators.timeBasedReorderedGenerator(null, new UUIDTimer(new Random(1), null, FIXED_CLOCK)).generate();
        assertEquals(FIXED_TIME_MSECS, UUIDUtil.extractTimestamp(uuid));
    }

    @Test
    public void testExtractTimestampUUIDEpochBased() {
        TimeBasedEpochGenerator generator = Generators.timeBasedEpochGenerator();
        final Random rnd = new Random(3);
        for (int i = 0; i < TEST_REPS; i++) {
            long rawTimestamp = rnd.nextLong() >>> 16;
            UUID uuid = generator.construct(rawTimestamp);
            assertEquals(rawTimestamp, UUIDUtil.extractTimestamp(uuid));
        }
    }

    @Test
    public void testExtractTimestampUUIDEpochBasedFixedClock() {
        UUID uuid = Generators.timeBasedEpochGenerator(null, FIXED_CLOCK).generate();
        assertEquals(FIXED_TIME_MSECS, UUIDUtil.extractTimestamp(uuid));
    }


    @Test
    public void testExtractTimestampUUIDEpochRandomBased() {
        TimeBasedEpochRandomGenerator generator = Generators.timeBasedEpochRandomGenerator();
        final Random rnd = new Random(3);
        for (int i = 0; i < TEST_REPS; i++) {
            long rawTimestamp = rnd.nextLong() >>> 16;
            UUID uuid = generator.construct(rawTimestamp);
            assertEquals(rawTimestamp, UUIDUtil.extractTimestamp(uuid));
        }
    }

    @Test
    public void testExtractTimestampUUIDOnOtherValues() {
        assertEquals(0L, UUIDUtil.extractTimestamp(null));
        assertEquals(0L, UUIDUtil.extractTimestamp(UUID.fromString("00000000-0000-0000-0000-000000000000")));
        assertEquals(0L, UUIDUtil.extractTimestamp(UUIDUtil.nilUUID()));
        assertEquals(0L, UUIDUtil.extractTimestamp(UUIDUtil.maxUUID()));
    }
}
