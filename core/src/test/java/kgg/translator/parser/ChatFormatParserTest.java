package kgg.translator.parser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ChatFormatParserTest {

    private static final String TEST_JSON = """
            {
              "none": ["(?!)"],
              "normal": ["<[^>]{1,14}>\\\\s*(.*)", "\\\\[[^\\\\]]{1,14}\\\\]\\\\s*(.*)"],
              "hypixel": ["[^:]*:\\\\s*(.*)"]
            }
            """;

    @BeforeEach
    void setUp() {
        ChatFormatParser.clear();
    }

    @Test
    void testClear() {
        ChatFormatParser.load(TEST_JSON);
        assertFalse(ChatFormatParser.formatMap.isEmpty());

        ChatFormatParser.clear();

        assertTrue(ChatFormatParser.formatMap.isEmpty());
    }

    @Test
    void testLoad() {
        ChatFormatParser.load(TEST_JSON);

        assertEquals(3, ChatFormatParser.formatMap.size());
        assertTrue(ChatFormatParser.formatMap.containsKey("none"));
        assertTrue(ChatFormatParser.formatMap.containsKey("normal"));
        assertTrue(ChatFormatParser.formatMap.containsKey("hypixel"));
    }

    @Test
    void testListFormats() {
        ChatFormatParser.load(TEST_JSON);

        Set<String> formats = ChatFormatParser.listFormats();
        assertEquals(3, formats.size());
        assertTrue(formats.contains("none"));
        assertTrue(formats.contains("normal"));
        assertTrue(formats.contains("hypixel"));
    }

    @Test
    void testMatchNormalFormat() {
        ChatFormatParser.load(TEST_JSON);

        String result = ChatFormatParser.matchOrDefault("normal", "<Steve> Hello World");
        assertEquals("Hello World", result);
    }

    @Test
    void testMatchNormalFormatNoMatch() {
        ChatFormatParser.load(TEST_JSON);

        // 没有匹配格式，返回原文
        String result = ChatFormatParser.matchOrDefault("normal", "no angle brackets here");
        assertEquals("no angle brackets here", result);
    }

    @Test
    void testMatchHypixelFormat() {
        ChatFormatParser.load(TEST_JSON);

        String result = ChatFormatParser.matchOrDefault("hypixel", "Player123: Hello everyone");
        assertEquals("Hello everyone", result);
    }

    @Test
    void testMatchNoneFormat() {
        ChatFormatParser.load(TEST_JSON);

        // "none" 格式使用 (?!) 正则，永远不匹配，返回原文
        String result = ChatFormatParser.matchOrDefault("none", "some text");
        assertEquals("some text", result);
    }

    @Test
    void testMatchUnknownFormat() {
        ChatFormatParser.load(TEST_JSON);

        // 未知格式返回原文
        String result = ChatFormatParser.matchOrDefault("unknown_format", "some text");
        assertEquals("some text", result);
    }

    @Test
    void testMatchNormalWithLongName() {
        ChatFormatParser.load(TEST_JSON);

        // 名字超过14字符，正则不匹配
        String result = ChatFormatParser.matchOrDefault("normal", "<VeryLongPlayerName123> Hello");
        assertEquals("<VeryLongPlayerName123> Hello", result);
    }

    @Test
    void testMatchNormalWithShortName() {
        ChatFormatParser.load(TEST_JSON);

        String result = ChatFormatParser.matchOrDefault("normal", "<A> Hi");
        assertEquals("Hi", result);
    }

    @Test
    void testMatchNormalWithSquareBrackets() {
        ChatFormatParser.load(TEST_JSON);

        // 方括号格式也应匹配
        String result = ChatFormatParser.matchOrDefault("normal", "[Steve] Hello World");
        assertEquals("Hello World", result);
    }

    @Test
    void testMatchNormalWithSquareBracketsShortName() {
        ChatFormatParser.load(TEST_JSON);

        String result = ChatFormatParser.matchOrDefault("normal", "[A] Hi");
        assertEquals("Hi", result);
    }

    @Test
    void testMatchNormalFallbackToSecondPattern() {
        ChatFormatParser.load(TEST_JSON);

        // 尖括号不匹配时，回退到方括号正则
        String result = ChatFormatParser.matchOrDefault("normal", "[Player123] message here");
        assertEquals("message here", result);
    }

    @Test
    void testMatchEmptyText() {
        ChatFormatParser.load(TEST_JSON);

        String result = ChatFormatParser.matchOrDefault("normal", "");
        assertEquals("", result);
    }
}
