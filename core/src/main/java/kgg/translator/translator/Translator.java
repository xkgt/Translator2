package kgg.translator.translator;

import com.google.gson.JsonObject;
import kgg.translator.exception.TranslateException;
import kgg.translator.ocrtrans.ResRegion;

import java.io.IOException;

/**
 * 翻译器抽象基类。
 * 只定义行为契约，具体配置字段（appId、appKey、qps 等）由实现类自行管理。
 */
public abstract class Translator {

    /**
     * 执行翻译。
     */
    public abstract String translate(String text, String from, String to, String source) throws IOException;

    /**
     * OCR图片翻译。默认不支持，子类可选覆写。
     */
    public ResRegion[] ocrtrans(byte[] img, String from, String to) throws IOException {
        throw new TranslateException(getName() + "不支持图片翻译");
    }

    /**
     * 是否支持OCR图片翻译。默认false，支持OCR的子类覆写返回true。
     */
    public boolean supportsOcr() {
        return false;
    }

    // ==================== 标识方法 ====================

    /**
     * 翻译器显示名称。
     */
    public abstract String getName();

    /**
     * 语言类型标识，用于匹配 language.json 中的翻译器语言映射。
     */
    public String getLanguageType() {
        return getName();
    }

    // ==================== 配置方法 ====================

    /**
     * 是否已完成配置（即可以正常使用）。
     */
    public abstract boolean isConfigured();

    /**
     * 从JSON读取配置。
     */
    public void readConfig(JsonObject object) {
        if (object.has("enabled")) {
            setEnabled(object.get("enabled").getAsBoolean());
        }
    }

    /**
     * 将配置写入JSON。
     */
    public void writeConfig(JsonObject object) {
        object.addProperty("enabled", enabled);
    }

    // ==================== 通用属性 ====================

    /**
     * 每秒请求数限制，默认1。
     */
    public int getQPS() {
        return 1;
    }

    private boolean enabled = true;

    // ==================== type 标识 ====================

    private String type;

    /** 翻译器类型标识，对应配置中的type字段。由TranslatorManager在buildTranslator时设置。 */
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    // ==================== 通用属性 ====================

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public String toString() {
        return getName();
    }
}
