package com.shortlink.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Base62Test {
    @Test
    void encodeZero() { assertEquals("0", Base62.encode(0)); }
    @Test
    void encodeDecodeRoundTrip() {
        long[] testCases = {1, 62, 3844, 9999999, 123456789L, Long.MAX_VALUE};
        for (long num : testCases) {
            String encoded = Base62.encode(num);
            long decoded = Base62.decode(encoded);
            assertEquals(num, decoded, "roundtrip failed: " + num + " -> " + encoded + " -> " + decoded);
        }
    }
    @Test
    void decodeInvalidChar_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> Base62.decode("hello!"));
        assertThrows(IllegalArgumentException.class, () -> Base62.decode("hello world"));
    }
}
