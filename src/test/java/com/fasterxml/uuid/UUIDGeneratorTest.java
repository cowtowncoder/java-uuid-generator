/* JUG Java Uuid Generator
 * UUIDGeneratorTest.java
 * Created on July 16, 2003, 11:17 PM
 *
 * Copyright (c) 2003 Eric Bie
 *
 * Licensed under the License specified in the file LICENSE which is
 * included with the source code.
 * You may not use this file except in compliance with the License.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.fasterxml.uuid;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.*;

import org.junit.jupiter.api.Test;

import com.fasterxml.uuid.impl.UUIDUtil;
import com.fasterxml.uuid.impl.NameBasedGenerator;
import com.fasterxml.uuid.impl.RandomBasedGenerator;
import com.fasterxml.uuid.impl.TimeBasedEpochGenerator;
import com.fasterxml.uuid.impl.TimeBasedEpochRandomGenerator;
import com.fasterxml.uuid.impl.TimeBasedReorderedGenerator;
import com.fasterxml.uuid.impl.TimeBasedGenerator;

/**
 * JUnit Test class for the com.fasterxml.uuid.UUIDGenerator class.
 *
 * @author Eric Bie
 * @author Tatu Saloranta
 */
public class UUIDGeneratorTest
{
    // size of the arrays to create for tests using arrays of values
    // 19-Jun-2022, tatu: Reduce from 10000 since that seems to sometimes
    //    trigger timing overflow wrt sanity checks (sanity checks being
    //    simplistic; not exposing an actual issue)
    private static final int SIZE_OF_TEST_ARRAY = 9000;
    
    /**
     * Test of getDummyAddress method,
     * of class com.fasterxml.uuid.UUIDGenerator.
     */
    @Test
    public void testGetDummyAddress()
    {
        // this test will attempt to check for reasonable behavior of the
        // getDummyAddress method

        // for the random UUID generator, we will generate a bunch of
        // dummy ethernet addresses
        // NOTE: although creating a bunch of dummy ethernet addresses
        // is not the normal mode of operation, we'return testing for
        // generally good behavior, so we'll create a bunch to make sure the
        // general patterns are observed
        EthernetAddress ethernet_address_array[] =
            new EthernetAddress[SIZE_OF_TEST_ARRAY];
        
        // now create the array of uuids
        Random rnd = new Random(123L);
        for (int i = 0; i < ethernet_address_array.length; i++) {
            ethernet_address_array[i] = EthernetAddress.constructMulticastAddress(rnd);
        }
        
        EthernetAddress null_ethernet_address = new EthernetAddress(0L);
        for (int i = 0; i < ethernet_address_array.length; i++)
        {
            byte[] ethernet_address = ethernet_address_array[i].asByteArray();
            // check that none of the EthernetAddresses are null
            assertFalse(Arrays.equals(null_ethernet_address.asByteArray(),
                                ethernet_address),
                    "dummy EthernetAddress was null");
            
            // check that the "broadcast" bit is set in the created address
            /* 08-Feb-2004, TSa: Fixed as per fix to actual code; apparently
             *   broadcast bit is LSB, not MSB.
             */
            assertEquals(0x01,
                    (ethernet_address[0] & 0x01),
                    "dummy EthernetAddress was not broadcast");
        }
    }
    
    /**
     * Test of generateRandomBasedUUID method,
     * of class com.fasterxml.uuid.UUIDGenerator.
     */
    @Test
    public void testGenerateRandomBasedUUID()
    {
        // this test will attempt to check for reasonable behavior of the
        // generateRandomBasedUUID method
        
        // we need a instance to use
        RandomBasedGenerator uuid_gen = Generators.randomBasedGenerator();
        assertEquals(uuid_gen.getType(), UUIDType.RANDOM_BASED);

        // for the random UUID generator, we will generate a bunch of
        // random UUIDs
        UUID uuid_array[] = new UUID[SIZE_OF_TEST_ARRAY];
        
        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate();
        }
        
        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);
        
        // check that all the uuids were correct variant and version (type-4)
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.RANDOM_BASED);

        // check that all uuids were unique
        // NOTE: technically, this test 'could' fail, but statistically
        // speaking it should be extremely unlikely unless the implementation
        // of (Secure)Random is bad
        checkUUIDArrayForUniqueness(uuid_array);
    }
    
    /**
     * Test of generateTimeBasedUUID() method,
     * of class com.fasterxml.uuid.UUIDGenerator.
     */
    @Test
    public void testGenerateTimeBasedUUID()
    {
        // this test will attempt to check for reasonable behavior of the
        // generateTimeBasedUUID method
        
        // we need a instance to use
        TimeBasedGenerator uuid_gen = Generators.timeBasedGenerator();
        assertEquals(uuid_gen.getType(), UUIDType.TIME_BASED);

        // first check that given a number of calls to generateTimeBasedUUID,
        // all returned UUIDs order after the last returned UUID
        // we'll check this by generating the UUIDs into one array and sorting
        // then in another and checking the order of the two match
        // change the number in the array statement if you want more or less
        // UUIDs to be generated and tested
        UUID uuid_array[] = new UUID[SIZE_OF_TEST_ARRAY];
        
        // before we generate all the uuids, lets get the start time
        long start_time = System.currentTimeMillis();
        
        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate();
        }
        
        // now capture the end time
        long end_time = System.currentTimeMillis();
        
        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);

        // check that all the uuids were correct variant and version (type-1)
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.TIME_BASED);

        // check that all the uuids were generated with correct order
        checkUUIDArrayForCorrectOrdering(uuid_array);
        
        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);
        
        // check that all uuids have timestamps between the start and end time
        checkUUIDArrayForCorrectCreationTime(uuid_array, start_time, end_time);
    }
    
    /**
     * Test of generateTimeBasedUUID(EthernetAddress) method,
     * of class com.fasterxml.uuid.UUIDGenerator.
     */
    @Test
    public void testGenerateTimeBasedUUIDWithEthernetAddress()
    {
        // this test will attempt to check for reasonable behavior of the
        // generateTimeBasedUUID(EthernetAddress) method
        EthernetAddress ethernet_address =
            new EthernetAddress("87:F5:93:06:D3:0C");
        
        // we need a instance to use
        TimeBasedGenerator uuid_gen = Generators.timeBasedGenerator(ethernet_address);
        assertEquals(uuid_gen.getType(), UUIDType.TIME_BASED);

        // check that given a number of calls to generateTimeBasedUUID,
        // all returned UUIDs order after the last returned UUID
        // we'll check this by generating the UUIDs into one array and sorting
        // then in another and checking the order of the two match
        // change the number in the array statement if you want more or less
        // UUIDs to be generated and tested
        UUID uuid_array[] = new UUID[SIZE_OF_TEST_ARRAY];
        
        // before we generate all the uuids, lets get the start time
        long start_time = System.currentTimeMillis();
        
        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate();
        }
        
        // now capture the end time
        long end_time = System.currentTimeMillis();
        
        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);
        
        // check that all the uuids were correct variant and version (type-1)
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.TIME_BASED);

        // check that all the uuids were generated with correct order
        checkUUIDArrayForCorrectOrdering(uuid_array);
        
        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);
        
        // check that all uuids have timestamps between the start and end time
        checkUUIDArrayForCorrectCreationTime(uuid_array, start_time, end_time);
        
        // check that all UUIDs have the correct ethernet address in the UUID
        checkUUIDArrayForCorrectEthernetAddress(uuid_array, ethernet_address);
    }

    /**
     * Test that time-based generators built in quick succession get distinct
     * clock sequences, instead of one derived from the system clock.
     */
    @Test
    public void testGenerateTimeBasedUUIDClockSequenceIsRandomized()
    {
        EthernetAddress ethernet_address =
            new EthernetAddress("87:F5:93:06:D3:0C");

        Set<Integer> clock_sequences = new HashSet<>();
        for (int i = 0; i < 1000; ++i) {
            TimeBasedGenerator uuid_gen = Generators.timeBasedGenerator(ethernet_address,
                    (TimestampSynchronizer) null);
            clock_sequences.add(uuid_gen.generate().clockSequence());
        }

        // The loop runs within a few milliseconds, so a clock-derived sequence leaves
        // us with just a handful of distinct values
        assertTrue(clock_sequences.size() > 500,
                "Expected close to 1000 distinct clock sequences, got "+clock_sequences.size());
    }

    /**
     * Test that version 1 and 6 generators use the clock sequence the timer switched
     * to on timestamp over-run, and not the one read when the generator was built.
     */
    @Test
    public void testGenerateTimeBasedUUIDFollowsTimerClockSequence() throws Exception
    {
        _verifyClockSequenceFollowsTimer(true);
        _verifyClockSequenceFollowsTimer(false);
    }

    private void _verifyClockSequenceFollowsTimer(boolean version1) throws Exception
    {
        EthernetAddress ethernet_address = new EthernetAddress("87:F5:93:06:D3:0C");
        // Frozen clock, so that the 10000-per-millisecond counter over-runs quickly
        UUIDTimer timer = new UUIDTimer(new Random(1234), null, new UUIDClock() {
            @Override
            public long currentTimeMillis() { return 1700000000000L; }
        });
        NoArgGenerator uuid_gen = version1
                ? Generators.timeBasedGenerator(ethernet_address, timer)
                : Generators.timeBasedReorderedGenerator(ethernet_address, timer);

        int clock_sequence = _clockSequenceOf(uuid_gen.generate());
        assertEquals(timer.getClockSequence() & 0x3FFF, clock_sequence);

        // Over-run takes at most 10000 calls and makes the timer pick a new sequence
        int new_clock_sequence = clock_sequence;
        for (int i = 0; i < 100000 && new_clock_sequence == clock_sequence; ++i) {
            uuid_gen.generate();
            new_clock_sequence = timer.getClockSequence() & 0x3FFF;
        }
        assertNotEquals(clock_sequence, new_clock_sequence,
                "Timer did not switch clock sequence; cannot verify generator");

        assertEquals(new_clock_sequence, _clockSequenceOf(uuid_gen.generate()));
    }

    // Clock sequence bits of either a version 1 or a version 6 UUID; `UUID.clockSequence()`
    // only accepts version 1
    private static int _clockSequenceOf(UUID uuid) {
        return (int) ((uuid.getLeastSignificantBits() >>> 48) & 0x3FFF);
    }

    @Test
    public void testV7value() 
    {
        // Test vector from spec
        UUID testValue = UUID.fromString("017F22E2-79B0-7CC3-98C4-DC0C0C07398F");
        checkUUIDArrayForCorrectCreationTimeEpoch(new UUID[] { testValue }, 1645557742000L, 1645557742010L);
    }
    
    /**
     * Test of generateTimeBasedEpochUUID() method,
     * of class com.fasterxml.uuid.UUIDGenerator.
     */
    @Test
    public void testGenerateTimeBasedEpochUUID() throws Exception
    {
        // this test will attempt to check for reasonable behavior of the
        // generateTimeBasedUUID method

        Random entropy = new Random(0x666);

        // we need a instance to use
        TimeBasedEpochGenerator uuid_gen = Generators.timeBasedEpochGenerator(entropy);
        assertEquals(uuid_gen.getType(), UUIDType.TIME_BASED_EPOCH);

        // first check that given a number of calls to generateTimeBasedEpochUUID,
        // all returned UUIDs order after the last returned UUID
        // we'll check this by generating the UUIDs into one array and sorting
        // then in another and checking the order of the two match
        // change the number in the array statement if you want more or less
        // UUIDs to be generated and tested
        UUID uuid_array[] = new UUID[SIZE_OF_TEST_ARRAY];

        // before we generate all the uuids, lets get the start time
        long start_time = System.currentTimeMillis();
        Thread.sleep(2);  // Clean start time

        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate();
        }
 
        // now capture the end time
        long end_time = System.currentTimeMillis();
        Thread.sleep(2);  // Clean end time

        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);

        // check that all the uuids were correct variant and version (type-1)
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.TIME_BASED_EPOCH);

        // check that all the uuids were generated with correct order
        checkUUIDArrayForCorrectOrdering(uuid_array);

        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);

        // check that all uuids have timestamps between the start and end time
        checkUUIDArrayForCorrectCreationTimeEpoch(uuid_array, start_time, end_time);
    }

    /**
     * Test of generateTimeBasedEpochUUID() method with UUIDClock instance,
     * of class com.fasterxml.uuid.UUIDGenerator.
     */
    @Test
    public void testGenerateTimeBasedEpochUUIDWithUUIDClock() throws Exception
    {
        // this test will attempt to check for reasonable behavior of the
        // generateTimeBasedUUID method

        Random entropy = new Random(0x666);

        // we need a instance to use
        TimeBasedEpochGenerator uuid_gen = Generators.timeBasedEpochGenerator(null, UUIDClock.systemTimeClock());
        assertEquals(uuid_gen.getType(), UUIDType.TIME_BASED_EPOCH);

        // first check that given a number of calls to generateTimeBasedEpochUUID,
        // all returned UUIDs order after the last returned UUID
        // we'll check this by generating the UUIDs into one array and sorting
        // then in another and checking the order of the two match
        // change the number in the array statement if you want more or less
        // UUIDs to be generated and tested
        UUID uuid_array[] = new UUID[SIZE_OF_TEST_ARRAY];

        // before we generate all the uuids, lets get the start time
        long start_time = System.currentTimeMillis();
        Thread.sleep(2);  // Clean start time

        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate();
        }

        // now capture the end time
        long end_time = System.currentTimeMillis();
        Thread.sleep(2);  // Clean end time

        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);

        // check that all the uuids were correct variant and version (type-1)
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.TIME_BASED_EPOCH);

        // check that all the uuids were generated with correct order
        checkUUIDArrayForCorrectOrdering(uuid_array);

        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);

        // check that all uuids have timestamps between the start and end time
        checkUUIDArrayForCorrectCreationTimeEpoch(uuid_array, start_time, end_time);
    }

    /**
     * Test of generateTimeBasedEpochRandomUUID() method,
     * of class com.fasterxml.uuid.UUIDGenerator.
     */
    @Test
    public void testGenerateTimeBasedEpochRandomUUID() throws Exception
    {
        // this test will attempt to check for reasonable behavior of the
        // generateTimeBasedRandomUUID method

        Random entropy = new Random(0x666);

        // we need a instance to use
        TimeBasedEpochRandomGenerator uuid_gen = Generators.timeBasedEpochRandomGenerator(entropy);

        assertEquals(uuid_gen.getType(), UUIDType.TIME_BASED_EPOCH);
        // first check that given a number of calls to generateTimeBasedEpochUUID,
        // all returned UUIDs order after the last returned UUID
        // we'll check this by generating the UUIDs into one array and sorting
        // then in another and checking the order of the two match
        // change the number in the array statement if you want more or less
        // UUIDs to be generated and tested
        UUID uuid_array[] = new UUID[SIZE_OF_TEST_ARRAY];

        // before we generate all the uuids, lets get the start time
        long start_time = System.currentTimeMillis();
        Thread.sleep(2);  // Clean start time

        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate();
        }

        // now capture the end time
        long end_time = System.currentTimeMillis();
        Thread.sleep(2);  // Clean end time

        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);

        // check that all the uuids were correct variant and version (type-1)
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.TIME_BASED_EPOCH);

        // check that all uuids were unique
        // NOTE: technically, this test 'could' fail, but statistically
        // speaking it should be extremely unlikely unless the implementation
        // of (Secure)Random is bad
        checkUUIDArrayForUniqueness(uuid_array);

        // check that all uuids have timestamps between the start and end time
        checkUUIDArrayForCorrectCreationTimeEpoch(uuid_array, start_time, end_time);
    }

    /**
     * Test of generateTimeBasedEpochRandomUUID() method with UUIDClock instance,
     * of class com.fasterxml.uuid.UUIDGenerator.
     */
    @Test
    public void testGenerateTimeBasedEpochRandomUUIDWithUUIDClock() throws Exception
    {
        // this test will attempt to check for reasonable behavior of the
        // generateTimeBasedRandomUUID method

        Random entropy = new Random(0x666);

        // we need a instance to use
        TimeBasedEpochRandomGenerator uuid_gen = Generators.timeBasedEpochRandomGenerator(null, UUIDClock.systemTimeClock());

        assertEquals(uuid_gen.getType(), UUIDType.TIME_BASED_EPOCH);
        // first check that given a number of calls to generateTimeBasedEpochUUID,
        // all returned UUIDs order after the last returned UUID
        // we'll check this by generating the UUIDs into one array and sorting
        // then in another and checking the order of the two match
        // change the number in the array statement if you want more or less
        // UUIDs to be generated and tested
        UUID uuid_array[] = new UUID[SIZE_OF_TEST_ARRAY];

        // before we generate all the uuids, lets get the start time
        long start_time = System.currentTimeMillis();
        Thread.sleep(2);  // Clean start time

        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate();
        }

        // now capture the end time
        long end_time = System.currentTimeMillis();
        Thread.sleep(2);  // Clean end time

        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);

        // check that all the uuids were correct variant and version (type-1)
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.TIME_BASED_EPOCH);

        // check that all uuids were unique
        // NOTE: technically, this test 'could' fail, but statistically
        // speaking it should be extremely unlikely unless the implementation
        // of (Secure)Random is bad
        checkUUIDArrayForUniqueness(uuid_array);

        // check that all uuids have timestamps between the start and end time
        checkUUIDArrayForCorrectCreationTimeEpoch(uuid_array, start_time, end_time);
    }

    // [#70]: allow use of custom UUIDClock
    @Test
    public void testGenerateTimeBasedEpochUUIDWithFixedClock() throws Exception
    {
        final UUIDClock fixedClock = new UUIDClock() {
            @Override
            public long currentTimeMillis() {
                return 123L;
            }
        };
        // we need a instance to use
        TimeBasedEpochGenerator gen = Generators.timeBasedEpochGenerator(new Random(123),
                fixedClock);

        UUID uuid1 = gen.generate();
        UUID uuid2 = gen.generate();
        UUID uuid3 = gen.generate();

        // Alas! Was thinking of comparing fixed value, but even Epoch-based generator
        // forces uniqueness by default. So instead will only test that generation
        // works and produces unique instances

        // First: should be unique (diff contents)
        assertNotEquals(uuid1, uuid2);
        assertNotEquals(uuid2, uuid3);
        assertNotEquals(uuid3, uuid1);

        // Second: should not be same instances either:
        assertNotSame(uuid1, uuid2);
        assertNotSame(uuid2, uuid3);
        assertNotSame(uuid3, uuid1);
    }
    
    /**
     * Test of generateNameBasedUUID(UUID, String)
     * method, of class com.fasterxml.uuid.UUIDGenerator.
     */
    @Test
    public void testGenerateNameBasedUUIDNameSpaceAndName()
    {
        // this test will attempt to check for reasonable behavior of the
        // generateNameBasedUUID method
        
        // we need a instance to use
        NameBasedGenerator uuid_gen = Generators.nameBasedGenerator(NameBasedGenerator.NAMESPACE_URL);
        assertEquals(uuid_gen.getType(), UUIDType.NAME_BASED_SHA1);

        UUID uuid_array[] = new UUID[SIZE_OF_TEST_ARRAY];
        
        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate("test name" + i);
        }
        
        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);
        
        // check that all the uuids were correct variant and version
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.NAME_BASED_SHA1);
        
        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);
        
        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate("test name" + i);
        }
        
        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);
        
        // check that all the uuids were correct variant and version
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.NAME_BASED_SHA1);
        
        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);
        
        // now, lets make sure generating two sets of name based uuid with the
        // same args always gives the same result
        uuid_array = new UUID[SIZE_OF_TEST_ARRAY];

        uuid_gen = Generators.nameBasedGenerator(NameBasedGenerator.NAMESPACE_URL);
        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate("test name" + i);
        }
        
        UUID uuid_array2[] = new UUID[SIZE_OF_TEST_ARRAY];
        uuid_gen = Generators.nameBasedGenerator(NameBasedGenerator.NAMESPACE_URL);
        
        // now create the array of uuids
        for (int i = 0; i < uuid_array2.length; i++) {
            uuid_array2[i] = uuid_gen.generate("test name" + i);
        }
        
        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);
        checkUUIDArrayForNonNullUUIDs(uuid_array2);
        
        // check that all the uuids were correct variant and version
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.NAME_BASED_SHA1);
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array2, UUIDType.NAME_BASED_SHA1);
        
        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);
        checkUUIDArrayForUniqueness(uuid_array2);

        // check that both arrays are equal to one another
        assertTrue(Arrays.equals(uuid_array, uuid_array2),
            "expected both arrays to be equal, they were not!");
    }

    /**
     * Test of generateNameBasedUUID(UUID, String, MessageDigest)
     * method, of class com.fasterxml.uuid.UUIDGenerator.
     */
    @Test
    public void testGenerateNameBasedUUIDNameSpaceNameAndMessageDigest()
    {
        MessageDigest MESSAGE_DIGEST = null;
        try
        {
            MESSAGE_DIGEST = MessageDigest.getInstance("MD5");
        } catch (Exception ex) {
            fail("exception caught getting test digest : " + ex);
        }
        
        // this test will attempt to check for reasonable behavior of the
        // generateNameBasedUUID method

        NameBasedGenerator uuid_gen = Generators.nameBasedGenerator(NameBasedGenerator.NAMESPACE_URL, MESSAGE_DIGEST);
        assertEquals(uuid_gen.getType(), UUIDType.NAME_BASED_MD5);
        UUID uuid_array[] = new UUID[SIZE_OF_TEST_ARRAY];
        
        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++)
        {
            uuid_array[i] = uuid_gen.generate("test name"+i);
        }
        
        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);
        
        // check that all the uuids were correct variant and version
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.NAME_BASED_MD5);
        
        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);
        
        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++)
        {
            uuid_array[i] = uuid_gen.generate("test name" + i);
        }
        
        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);
        
        // check that all the uuids were correct variant and version
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.NAME_BASED_MD5);
        
        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);
        
        // now, lets make sure generating two sets of name based uuid with the
        // same args always gives the same result
        uuid_array = new UUID[SIZE_OF_TEST_ARRAY];
        
        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate("test name" + i);
        }
        
        UUID uuid_array2[] = new UUID[SIZE_OF_TEST_ARRAY];
        
        // now create the array of uuids
        for (int i = 0; i < uuid_array2.length; i++) {
            uuid_array2[i] = uuid_gen.generate("test name" + i);
        }
        
        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);
        checkUUIDArrayForNonNullUUIDs(uuid_array2);
        
        // check that all the uuids were correct variant and version
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.NAME_BASED_MD5);
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array2, UUIDType.NAME_BASED_MD5);
        
        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);
        checkUUIDArrayForUniqueness(uuid_array2);

        // check that both arrays are equal to one another
        assertTrue(Arrays.equals(uuid_array, uuid_array2),
            "expected both arrays to be equal, they were not!");
    }

    /**
     * Test of generateNameBasedUUID()
     * method, of class com.fasterxml.uuid.UUIDGenerator.
     */
    @Test
    public void testGenerateNameBasedUUIDWithDefaults()
    {
        // this test will attempt to check for reasonable behavior of the
        // generateNameBasedUUID method

        NameBasedGenerator uuid_gen = Generators.nameBasedGenerator();
        assertEquals(uuid_gen.getType(), UUIDType.NAME_BASED_SHA1);
        UUID uuid_array[] = new UUID[SIZE_OF_TEST_ARRAY];

        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++)
        {
            uuid_array[i] = uuid_gen.generate("test name"+i);
        }

        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);

        // check that all the uuids were correct variant and version
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.NAME_BASED_SHA1);

        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);

        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++)
        {
            uuid_array[i] = uuid_gen.generate("test name" + i);
        }

        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);

        // check that all the uuids were correct variant and version
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.NAME_BASED_SHA1);

        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);

        // now, lets make sure generating two sets of name based uuid with the
        // same args always gives the same result
        uuid_array = new UUID[SIZE_OF_TEST_ARRAY];

        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate("test name" + i);
        }

        UUID uuid_array2[] = new UUID[SIZE_OF_TEST_ARRAY];

        // now create the array of uuids
        for (int i = 0; i < uuid_array2.length; i++) {
            uuid_array2[i] = uuid_gen.generate("test name" + i);
        }

        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);
        checkUUIDArrayForNonNullUUIDs(uuid_array2);

        // check that all the uuids were correct variant and version
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.NAME_BASED_SHA1);
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array2, UUIDType.NAME_BASED_SHA1);

        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);
        checkUUIDArrayForUniqueness(uuid_array2);

        // check that both arrays are equal to one another
        assertTrue(Arrays.equals(uuid_array, uuid_array2),
            "expected both arrays to be equal, they were not!");
    }

    /**
     * Test of generateTimeBasedReorderedUUID() method,
     * of class com.fasterxml.uuid.UUIDGenerator.
     */
    @Test
    public void testGenerateTimeBasedReorderedUUID()
    {
        // this test will attempt to check for reasonable behavior of the
        // generateTimeBasedUUID method
        
        // we need a instance to use
        TimeBasedReorderedGenerator uuid_gen = Generators.timeBasedReorderedGenerator();
        assertEquals(uuid_gen.getType(), UUIDType.TIME_BASED_REORDERED);

        // first check that given a number of calls to generateTimeBasedReorderedUUID,
        // all returned UUIDs order after the last returned UUID
        // we'll check this by generating the UUIDs into one array and sorting
        // then in another and checking the order of the two match
        // change the number in the array statement if you want more or less
        // UUIDs to be generated and tested
        UUID uuid_array[] = new UUID[SIZE_OF_TEST_ARRAY];
        
        // before we generate all the uuids, lets get the start time
        long start_time = System.currentTimeMillis();
        
        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate();
        }
        
        // now capture the end time
        long end_time = System.currentTimeMillis();
        
        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);

        // check that all the uuids were correct variant and version (type-1)
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.TIME_BASED_REORDERED);

        // check that all the uuids were generated with correct order
        checkUUIDArrayForCorrectOrdering(uuid_array);
        
        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);
        
        // check that all uuids have timestamps between the start and end time
        checkUUIDArrayForCorrectCreationTimeReorder(uuid_array, start_time, end_time);
    }
    
    /**
     * Test of generateTimeBasedReorderedUUID(EthernetAddress) method,
     * of class com.fasterxml.uuid.UUIDGenerator.
     */
    @Test
    public void testGenerateTimeBasedReorderedUUIDWithEthernetAddress()
    {
        // this test will attempt to check for reasonable behavior of the
        // generateTimeBasedUUID(EthernetAddress) method
        EthernetAddress ethernet_address =
            new EthernetAddress("87:F5:93:06:D3:0C");
        
        // we need a instance to use
        TimeBasedReorderedGenerator uuid_gen = Generators.timeBasedReorderedGenerator(ethernet_address);
        assertEquals(uuid_gen.getType(), UUIDType.TIME_BASED_REORDERED);

        // check that given a number of calls to generateTimeBasedReorderedUUID,
        // all returned UUIDs order after the last returned UUID
        // we'll check this by generating the UUIDs into one array and sorting
        // then in another and checking the order of the two match
        // change the number in the array statement if you want more or less
        // UUIDs to be generated and tested
        UUID uuid_array[] = new UUID[SIZE_OF_TEST_ARRAY];
        
        // before we generate all the uuids, lets get the start time
        long start_time = System.currentTimeMillis();
        
        // now create the array of uuids
        for (int i = 0; i < uuid_array.length; i++) {
            uuid_array[i] = uuid_gen.generate();
        }
        
        // now capture the end time
        long end_time = System.currentTimeMillis();
        
        // check that none of the UUIDs are null
        checkUUIDArrayForNonNullUUIDs(uuid_array);
        
        // check that all the uuids were correct variant and version (type-1)
        checkUUIDArrayForCorrectVariantAndVersion(uuid_array, UUIDType.TIME_BASED_REORDERED);

        // check that all the uuids were generated with correct order
        checkUUIDArrayForCorrectOrdering(uuid_array);
        
        // check that all uuids were unique
        checkUUIDArrayForUniqueness(uuid_array);
        
        // check that all uuids have timestamps between the start and end time
        checkUUIDArrayForCorrectCreationTimeReorder(uuid_array, start_time, end_time);
        
        // check that all UUIDs have the correct ethernet address in the UUID
        checkUUIDArrayForCorrectEthernetAddress(uuid_array, ethernet_address);
    }
    
    /**************************************************************************
     * Begin Private Helper Methods for use in tests 
     *************************************************************************/

    class ReverseOrderUUIDComparator implements Comparator<UUID>
    {
        // this Comparator class has a compare which orders reverse of the
        // compareTo methond in UUID (so we can be sure our arrays below are
        // 'not ordered in sorted order' before we sort them.
        @Override
        public int compare(UUID uuid1, UUID uuid2)
        {
            return -uuid1.compareTo(uuid2);
        }
        
        // we are only implementing equals because it's needed, super should do
        @Override
        public boolean equals(Object o)
        {
            return super.equals(o);
        }
    }
    
    private void checkUUIDArrayForCorrectOrdering(UUID[] uuidArray)
    {
        // now we'll clone the array and reverse it
        UUID uuid_sorted_array[] = (UUID[])uuidArray.clone();
        assertEquals(uuidArray.length,
                    uuid_sorted_array.length,
                    "Cloned array length did not match");
        
        ReverseOrderUUIDComparator rev_order_uuid_comp =
            new ReverseOrderUUIDComparator();
        Arrays.sort(uuid_sorted_array, rev_order_uuid_comp);
        
        // let's check that the array is actually reversed
        for (int i = 0; i < uuid_sorted_array.length; i++)
        {
            assertTrue(uuidArray[i].equals(
                    uuid_sorted_array[uuid_sorted_array.length - (1 + i)]),
                "Reverse order check on uuid arrays failed on element " + i);
        }
        
        // now let's sort the reversed array and check that it
        // sorted to the same order as the original
        Arrays.sort(uuid_sorted_array);
        for (int i = 0; i < uuid_sorted_array.length; i++)
        {
            assertTrue(uuidArray[i].equals(uuid_sorted_array[i]),
                "Same order check on uuid arrays failed on element " + i);
        }        
    }
    
    private void checkUUIDArrayForUniqueness(UUID[] uuidArray)
    {
        // here we'll assert that all elements in the list are not equal to
        // each other (aka, there should be no duplicates) we'll do this by
        // inserting all elements into a HashSet and making sure none of them
        //were already present (add will return false if it was already there)
        HashSet<UUID> hash_set = new HashSet<UUID>();
        for (int i = 0; i < uuidArray.length; i++)
        {
            assertTrue(hash_set.add(uuidArray[i]),
                    "Uniqueness test failed on insert into HashSet: index "+i+", value "+uuidArray[i]);
            assertFalse(hash_set.add(uuidArray[i]),
                    "Paranoia Uniqueness test failed (second insert)");
        }
    }
    
    private void checkUUIDArrayForCorrectVariantAndVersion(UUID[] uuidArray,
            UUIDType expectedType)
    {
        // let's check that all the UUIDs are valid type-X UUIDs with the
        // correct variant according to the specification.
        for (int i = 0; i < uuidArray.length; i++) {
            UUIDType actual = UUIDUtil.typeOf(uuidArray[i]);
            if (actual != expectedType) {
                fail("Expected version (type) did not match for UUID '"+uuidArray[i]+"' "+i+" (of "+uuidArray.length+"); expected "
                        +expectedType+", got "+actual);
            }
            // now. let's double check the variant and type from the array
            byte[] temp_uuid = UUIDUtil.asByteArray(uuidArray[i]);
            
            // extract type from the UUID and check for correct type
            int type = (temp_uuid[UUIDUtil.BYTE_OFFSET_TYPE] & 0xFF) >> 4;
            assertEquals(expectedType.raw(),
                        type,
                        "Expected type did not match");
            // extract variant from the UUID and check for correct variant
            int variant = (temp_uuid[UUIDUtil.BYTE_OFFSET_VARIATION] & 0xFF) >> 6;
            assertEquals(2,
                        variant,
                        "Expected variant did not match");            
        }
    }

    private void checkUUIDArrayForCorrectCreationTime(UUID[] uuidArray, long startTime, long endTime)
    {
        // we need to convert from 100-nanosecond units (as used in UUIDs)
        // to millisecond units as used in UTC based time
        final long MILLI_CONVERSION_FACTOR = 10000L;
        // Since System.currentTimeMillis() returns time epoc time
        // (from 1-Jan-1970), and UUIDs use time from the beginning of
        // Gregorian calendar (15-Oct-1582) we have a offset for correction
        final long GREGORIAN_CALENDAR_START_TO_UTC_START_OFFSET =
            122192928000000000L;

        // 21-Feb-2020, tatu: Not sure why this would be checked, as timestamps come from
        //     System.currenTimeMillis()...
        assertTrue(startTime <= endTime,
            "Start time: " + startTime +" was after the end time: " + endTime);

        // let's check that all uuids in the array have a timestamp which lands
        // between the start and end time
        for (int i = 0; i < uuidArray.length; i++){
            byte[] temp_uuid = UUIDUtil.asByteArray(uuidArray[i]);

            // first we'll collect the UUID time stamp which is
            // the number of 100-nanosecond intervals since
            // 00:00:00.00 15 October 1582

            long uuid_time = 0L;
            uuid_time |= ((temp_uuid[3] & 0xF0L) <<  0);
            uuid_time |= ((temp_uuid[2] & 0xFFL) <<  8);
            uuid_time |= ((temp_uuid[1] & 0xFFL) << 16);
            uuid_time |= ((temp_uuid[0] & 0xFFL) << 24);
            uuid_time |= ((temp_uuid[5] & 0xFFL) << 32);
            uuid_time |= ((temp_uuid[4] & 0xFFL) << 40);
            uuid_time |= ((temp_uuid[7] & 0xFFL) << 48);
            uuid_time |= ((temp_uuid[6] & 0x0FL) << 56);
            
            // first we'll remove the gregorian offset
            uuid_time -= GREGORIAN_CALENDAR_START_TO_UTC_START_OFFSET;

            // and convert to milliseconds as the system clock is in millis
            uuid_time /= MILLI_CONVERSION_FACTOR;

            // now check that the times are correct
            assertTrue(startTime  <= uuid_time,
                "Start time: " + startTime +
                    " was not before UUID timestamp: " + uuid_time);
            assertTrue(uuid_time <= endTime,
                "UUID timestamp: " + uuid_time +
                    " was not before the end time: " + endTime);
        }
    }

    // Modified version for Version 6 (reordered timestamps)
    private void checkUUIDArrayForCorrectCreationTimeReorder(UUID[] uuidArray,
            long startTime, long endTime)
    {
        // we need to convert from 100-nanosecond units (as used in UUIDs)
        // to millisecond units as used in UTC based time
        final long MILLI_CONVERSION_FACTOR = 10000L;
        // Since System.currentTimeMillis() returns time epoc time
        // (from 1-Jan-1970), and UUIDs use time from the beginning of
        // Gregorian calendar (15-Oct-1582) we have a offset for correction
        final long GREGORIAN_CALENDAR_START_TO_UTC_START_OFFSET =
            122192928000000000L;

        // 21-Feb-2020, tatu: Not sure why this would be checked, as timestamps come from
        //     System.currenTimeMillis()...
        assertTrue(startTime <= endTime,
            "Start time: " + startTime +" was after the end time: " + endTime);

        // let's check that all uuids in the array have a timestamp which lands
        // between the start and end time
        for (int i = 0; i < uuidArray.length; i++){
            byte[] temp_uuid = UUIDUtil.asByteArray(uuidArray[i]);

            // first we'll collect the UUID time stamp which is
            // the number of 100-nanosecond intervals since
            // 00:00:00.00 15 October 1582
            long uuid_time = 0L;
            uuid_time |= ((temp_uuid[0] & 0xFFL) << 52);
            uuid_time |= ((temp_uuid[1] & 0xFFL) << 44);
            uuid_time |= ((temp_uuid[2] & 0xFFL) << 36);
            uuid_time |= ((temp_uuid[3] & 0xFFL) << 28);
            uuid_time |= ((temp_uuid[4] & 0xFFL) << 20);
            uuid_time |= ((temp_uuid[5] & 0xFFL) << 12);
            uuid_time |= ((temp_uuid[6] & 0x0FL) << 8);
            uuid_time |= ((temp_uuid[7] & 0xFFL));

            // first we'll remove the gregorian offset
            uuid_time -= GREGORIAN_CALENDAR_START_TO_UTC_START_OFFSET;

            // and convert to milliseconds as the system clock is in millis
            uuid_time /= MILLI_CONVERSION_FACTOR;

            // now check that the times are correct
            assertTrue(startTime  <= uuid_time,
                "Start time: " + startTime +
                    " was not before UUID timestamp: " + uuid_time);
            assertTrue(uuid_time <= endTime,
                "UUID timestamp: " + uuid_time +
                    " was not before the end time: " + endTime);
        }
    }

    // Modified version for Variant 7 (Unix Epoch monotonic timestamps)
    private void checkUUIDArrayForCorrectCreationTimeEpoch(UUID[] uuidArray,
            long startTime, long endTime)
    {
        assertTrue(startTime <= endTime,
            "Start time: " + startTime + " was after the end time: " + endTime);

        // let's check that all uuids in the array have a timestamp which lands
        // between the start and end time
        for (int i = 0; i < uuidArray.length; i++) {
            byte[] temp_uuid = UUIDUtil.asByteArray(uuidArray[i]);
            ByteBuffer buff = ByteBuffer.wrap(temp_uuid);
            final long uuid_time = buff.getLong() >>> 16;
            // now check that the times are correct
            assertTrue(startTime <= uuid_time,
                       "Start time: " + startTime + " was not before UUID timestamp: " + uuid_time);
            assertTrue(uuid_time <= endTime,
                       "UUID: " + i + " timestamp: " + uuid_time + " was not before the end time: " + endTime);
        }
    }

    private void checkUUIDArrayForCorrectEthernetAddress(UUID[] uuidArray,
        EthernetAddress ethernetAddress)
    {
        for (int i = 0; i < uuidArray.length; i++)
        {
            byte[] uuid_ethernet_address = new byte[6];
            System.arraycopy(UUIDUtil.asByteArray(uuidArray[i]), 10, uuid_ethernet_address, 0, 6);
            byte[] ethernet_address = ethernetAddress.asByteArray();

            assertTrue(Arrays.equals(ethernet_address, uuid_ethernet_address),
                "UUID ethernet address did not equal passed ethernetAddress");
        }
    }
    
    private void checkUUIDArrayForNonNullUUIDs(UUID[] uuidArray)
    {
        for (int i = 0; i < uuidArray.length; i++) {
        	if (UUIDUtil.typeOf(uuidArray[i]) == UUIDType.UNKNOWN) {
        		fail("Entry #"+i+" was UNKNOWN UUID, shouldn't be");
        	}
        }
    }
    /**************************************************************************
     * End Private Helper Methods for use in tests 
     *************************************************************************/
}
