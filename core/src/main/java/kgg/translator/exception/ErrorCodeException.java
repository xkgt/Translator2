package kgg.translator.exception;

import java.util.function.Function;

public class ErrorCodeException extends TranslateException {
    public final String code;
    public final String id;

    private static Function<String, String> resolver;  // 版本层注入

    public static void setResolver(Function<String, String> r) { resolver = r; }


    public ErrorCodeException(String id, String code) {
        this.id = id;
        this.code = code;
    }

    @Override
    public String getMessage() {
        if (resolver == null) {
            return "translator.error.%s.%s".formatted(id, code);
        }
        return resolver.apply("translator.error.%s.%s".formatted(id, code));
//        return Text.translatable("translator.error.%s.%s".formatted(id, code)).getString();
    }
}
