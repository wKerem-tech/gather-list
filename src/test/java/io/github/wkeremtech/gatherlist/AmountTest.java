package io.github.wkeremtech.gatherlist;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AmountTest {
    private static void check(String query, int expected, String text) {
        Amount amount = Amount.parse(query);
        assertEquals(expected, amount.of(64), query);
        assertEquals(text, amount.text(), query);
    }

    @Test
    void readsAmounts() {
        check("64 oak planks", 64, "oak planks");
        check("oak planks 64", 64, "oak planks");
        check("3s stone", 192, "stone");
        check("2k glass", 2000, "glass");
        check("16x Torch", 16, "torch");
        check("stone", 1, "stone");
        check("", 1, "");
        check("1 music disc 13", 1, "music disc 13");
    }

    @Test
    void hugeNumbersStaySane() {
        check("9999999k stone", 999_999, "stone");
        check("999999s stone", 999_999, "stone");
        assertEquals(12, Amount.parse("12s pearl").of(1));
    }

    @Test
    void countsStacks() {
        assertEquals("3", Amount.stacks(192, 64));
        assertEquals("1.6", Amount.stacks(100, 64));
    }
}
