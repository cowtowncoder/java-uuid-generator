package com.fasterxml.uuid.impl;

import java.util.Random;
import java.util.UUID;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.NoArgGenerator;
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

    // Shared `UUIDTimer` (v1, v6) may run ahead of system clock by up to this much
    final static long MAX_TIMER_ADVANCE_MSECS = 100L;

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
    public void testExtractTimestampUUIDTimeBasedCurrentTimemillis() {
        TimeBasedGenerator generator = Generators.timeBasedGenerator();
        _verifyCurrentTimestamp(generator, MAX_TIMER_ADVANCE_MSECS);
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
    public void testExtractTimestampUUIDTimeBasedReorderedCurrentTimeMillis() {
        NoArgGenerator generator = Generators.timeBasedReorderedGenerator();
        _verifyCurrentTimestamp(generator, MAX_TIMER_ADVANCE_MSECS);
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
    public void testExtractTimestampUUIDEpochBasedCurrentTimeMillis() {
        NoArgGenerator generator = Generators.timeBasedEpochGenerator();
        _verifyCurrentTimestamp(generator, 0L);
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

    // Clock may tick between calls so cannot expect an exact match
    private void _verifyCurrentTimestamp(NoArgGenerator generator, long maxAdvance) {
        final long before = System.currentTimeMillis();
        final UUID uuid = generator.generate();
        final long after = System.currentTimeMillis();
        final long actual = UUIDUtil.extractTimestamp(uuid);

        assertTrue(actual >= before && actual <= after + maxAdvance,
                () -> "Timestamp "+actual+" not within ["+before+", "+after+" + "+maxAdvance+"]");
    }
}
