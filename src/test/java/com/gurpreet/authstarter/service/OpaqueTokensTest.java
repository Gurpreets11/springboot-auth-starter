package com.gurpreet.authstarter.service;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class OpaqueTokensTest {
    @Test void generatesAndHashes() {
        String token = OpaqueTokens.generate();
        assertTrue(OpaqueTokens.valid(token));
        assertNotEquals(token, OpaqueTokens.generate());
        assertEquals(64, OpaqueTokens.hash(token).length());
        assertEquals(OpaqueTokens.hash(token), OpaqueTokens.hash(token));
        assertFalse(OpaqueTokens.valid(null));
        assertFalse(OpaqueTokens.valid("invalid"));
    }
}
