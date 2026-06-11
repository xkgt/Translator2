package kgg.translator.exception;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class ExceptionTest {

    // ==================== TranslateException ====================

    @Test
    void testTranslateExceptionNoArg() {
        TranslateException ex = new TranslateException();
        assertNull(ex.getMessage());
    }

    @Test
    void testTranslateExceptionMessage() {
        TranslateException ex = new TranslateException("翻译失败");
        assertEquals("翻译失败", ex.getMessage());
    }

    @Test
    void testTranslateExceptionCause() {
        IOException cause = new IOException("network error");
        TranslateException ex = new TranslateException(cause);
        assertEquals(cause, ex.getCause());
    }

    @Test
    void testTranslateExceptionMessageAndCause() {
        IOException cause = new IOException("network error");
        TranslateException ex = new TranslateException("翻译请求失败", cause);
        assertEquals("翻译请求失败", ex.getMessage());
        assertEquals(cause, ex.getCause());
    }

    @Test
    void testTranslateExceptionIsIOException() {
        TranslateException ex = new TranslateException("test");
        assertInstanceOf(IOException.class, ex);
    }

    // ==================== NoTranslatorException ====================

    @Test
    void testNoTranslatorException() {
        NoTranslatorException ex = new NoTranslatorException();
        assertEquals("未选择翻译器", ex.getMessage());
    }

    @Test
    void testNoTranslatorExceptionIsTranslateException() {
        NoTranslatorException ex = new NoTranslatorException();
        assertInstanceOf(TranslateException.class, ex);
    }

    // ==================== ErrorCodeException ====================

    @Test
    void testErrorCodeExceptionWithoutResolver() {
        ErrorCodeException.setResolver(null);

        ErrorCodeException ex = new ErrorCodeException("baidu", "54000");
        assertEquals("54000", ex.code);
        assertEquals("baidu", ex.id);
        assertEquals("translator.error.baidu.54000", ex.getMessage());
    }

    @Test
    void testErrorCodeExceptionWithResolver() {
        ErrorCodeException.setResolver(key -> "百度翻译参数错误");

        ErrorCodeException ex = new ErrorCodeException("baidu", "54000");
        assertEquals("百度翻译参数错误", ex.getMessage());

        // 清理
        ErrorCodeException.setResolver(null);
    }

    @Test
    void testErrorCodeExceptionIsTranslateException() {
        ErrorCodeException ex = new ErrorCodeException("test", "001");
        assertInstanceOf(TranslateException.class, ex);
    }

    @Test
    void testErrorCodeExceptionFields() {
        ErrorCodeException ex = new ErrorCodeException("youdao", "108");
        assertEquals("youdao", ex.id);
        assertEquals("108", ex.code);
    }
}
