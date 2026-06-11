package kgg.translator.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MinecraftStringUtilTest {

    @Test
    void testIsBlankNull() {
        assertTrue(MinecraftStringUtil.isBlank(null));
    }

    @Test
    void testIsBlankEmpty() {
        assertTrue(MinecraftStringUtil.isBlank(""));
    }

    @Test
    void testIsBlankWhitespace() {
        assertTrue(MinecraftStringUtil.isBlank("   "));
    }

    @Test
    void testIsBlankWithFormattingCodes() {
        // §a 等格式代码会被去除
        assertTrue(MinecraftStringUtil.isBlank("§a§b§c"));
    }

    @Test
    void testIsBlankWithText() {
        assertFalse(MinecraftStringUtil.isBlank("hello"));
    }

    @Test
    void testIsBlankWithFormattingAndText() {
        assertFalse(MinecraftStringUtil.isBlank("§aHello"));
    }

    @Test
    void testStripPlain() {
        assertEquals("hello world", MinecraftStringUtil.strip("hello world"));
    }

    @Test
    void testStripWithFormattingCodes() {
        assertEquals("Hello", MinecraftStringUtil.strip("§aHello"));
    }

    @Test
    void testStripMultipleFormattingCodes() {
        assertEquals("Hello World", MinecraftStringUtil.strip("§a§lHello §bWorld"));
    }

    @Test
    void testStripEmpty() {
        assertEquals("", MinecraftStringUtil.strip(""));
    }

    @Test
    void testStripOnlyFormatting() {
        assertEquals("", MinecraftStringUtil.strip("§a§b§c"));
    }

    @Test
    void testEqualsSame() {
        assertTrue(MinecraftStringUtil.equals("hello", "hello"));
    }

    @Test
    void testEqualsWithFormatting() {
        assertTrue(MinecraftStringUtil.equals("§aHello", "Hello"));
    }

    @Test
    void testEqualsIgnoringSpacesAndNewlines() {
        assertTrue(MinecraftStringUtil.equals("hello world", "helloworld"));
        assertTrue(MinecraftStringUtil.equals("hello\nworld", "helloworld"));
    }

    @Test
    void testEqualsNotEqual() {
        assertFalse(MinecraftStringUtil.equals("hello", "world"));
    }

    @Test
    void testGetOutStringShort() {
        assertEquals("hello", MinecraftStringUtil.getOutString("hello"));
    }

    @Test
    void testGetOutStringExactlyTwenty() {
        String text = "12345678901234567890"; // exactly 20 chars
        assertEquals(text, MinecraftStringUtil.getOutString(text));
    }

    @Test
    void testGetOutStringLong() {
        String text = "123456789012345678901"; // 21 chars
        assertEquals("12345678901234567890...", MinecraftStringUtil.getOutString(text));
    }

    @Test
    void testGetOutStringVeryLong() {
        String text = "This is a very long string that should be truncated";
        String result = MinecraftStringUtil.getOutString(text);
        assertTrue(result.endsWith("..."));
        assertEquals(23, result.length()); // 20 + "..."
    }
}
