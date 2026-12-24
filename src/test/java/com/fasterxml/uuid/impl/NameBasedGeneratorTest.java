package com.fasterxml.uuid.impl;

import java.util.UUID;

import com.fasterxml.uuid.Generators;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class focusing on verifying functionality provided by
 * {@link NameBasedGenerator}.
 */
public class NameBasedGeneratorTest
{
    @Test
    public void testUnpairedSurrogateNames()
    {
        NameBasedGenerator gen = Generators.nameBasedGenerator(NameBasedGenerator.NAMESPACE_URL);

        for (final String name : new String[] {
                "\uD800", "\uDBFF", "\uDC00", "\uDFFF",
                "a\uD800b", "\uD83D", "\uDE00", "\uDE00\uD83D",
                // unpaired after valid pair, and after character above surrogate range
                "\uD83D\uDE00\uD800", "\uFF01\uD800"
        }) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> gen.generate(name));
            assertTrue(e.getMessage().startsWith("Name is not valid UTF-16"),
                    "Unexpected message: "+e.getMessage());
        }
    }

    @Test
    public void testSurrogatePairNames()
    {
        NameBasedGenerator gen = Generators.nameBasedGenerator(NameBasedGenerator.NAMESPACE_URL);

        // U+1F600 is a single code point, encoded as 4 UTF-8 bytes
        assertEquals(gen.generate(new byte[] { (byte) 0xF0, (byte) 0x9F, (byte) 0x98, (byte) 0x80 }),
                gen.generate("\uD83D\uDE00"));

        // U+FF01 is above surrogate range but not a surrogate
        assertEquals(gen.generate(new byte[] { (byte) 0xEF, (byte) 0xBC, (byte) 0x81 }),
                gen.generate("\uFF01"));

        UUID ascii = gen.generate("?");
        assertEquals(ascii, gen.generate(new byte[] { (byte) 0x3F }));
        assertNotEquals(ascii, gen.generate("\uD83D\uDE00"));
    }
}
