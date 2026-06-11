package kgg.translator.translator;

import com.google.common.hash.Hashing;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import kgg.translator.exception.TranslateException;
import kgg.translator.ocrtrans.ResRegion;
import kgg.translator.util.RequestUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 百度翻译器。
 * 使用百度翻译API，支持文本翻译和OCR图片翻译。
 */
public class BaiduTranslator extends Translator {
    private static final String URL = "https://fanyi-api.baidu.com/api/trans/vip/translate";
    private static final String OCR_URL = "https://fanyi-api.baidu.com/api/trans/sdk/picture";

    private String appId = "";
    private String appKey = "";
    private int qps = 1;

    @Override
    public String getName() {
        return "百度翻译";
    }

    @Override
    public boolean supportsOcr() { return true; }

    @Override
    public boolean isConfigured() {
        return !appId.isEmpty() && !appKey.isEmpty();
    }

    @Override
    public int getQPS() {
        return qps;
    }

    public void setAppId(String appId) { this.appId = appId; }
    public void setAppKey(String appKey) { this.appKey = appKey; }
    public void setQPS(int qps) { this.qps = qps; }
    public String getAppId() { return appId; }
    public String getAppKey() { return appKey; }

    @Override
    public void readConfig(JsonObject object) {
        super.readConfig(object);
        if (object.has("appId")) this.appId = object.get("appId").getAsString();
        if (object.has("appKey")) this.appKey = object.get("appKey").getAsString();
        if (object.has("qps")) this.qps = object.get("qps").getAsInt();
    }

    @Override
    public void writeConfig(JsonObject object) {
        super.writeConfig(object);
        object.addProperty("appId", appId);
        object.addProperty("appKey", appKey);
        object.addProperty("qps", qps);
    }

    @Override
    public String translate(String text, String from, String to, String source) throws IOException {
        String salt = String.valueOf(System.currentTimeMillis());
        String sign = Hashing.md5().hashString(appId + text + salt + appKey, StandardCharsets.UTF_8).toString();

        Map<String, Object> params = new LinkedHashMap<>();
        params.put("q", text);
        params.put("from", from);
        params.put("to", to);
        params.put("appid", appId);
        params.put("salt", salt);
        params.put("sign", sign);

        String result = RequestUtil.get(URL, params);
        JsonObject object = (JsonObject) JsonParser.parseString(result);

        JsonElement errorCode = object.get("error_code");
        if (errorCode != null && errorCode.getAsInt() != 0) {
            throw new TranslateException("百度翻译错误(" + errorCode.getAsString() + ")");
        }

        StringJoiner joiner = new StringJoiner("\n");
        for (JsonElement element : object.getAsJsonArray("trans_result")) {
            joiner.add(element.getAsJsonObject().get("dst").getAsString());
        }
        return joiner.toString();
    }

    @Override
    public ResRegion[] ocrtrans(byte[] img, String from, String to) throws IOException {
        String salt = "123";
        String imgMd5 = Hashing.md5().hashBytes(img).toString();
        String sign = Hashing.md5().hashString(appId + imgMd5 + salt + "APICUID" + "mac" + appKey, StandardCharsets.UTF_8).toString();

        Map<String, Object> params = Map.of(
                "from", from,
                "to", to,
                "appid", appId,
                "salt", salt,
                "cuid", "APICUID",
                "mac", "mac",
                "version", 3,
                "sign", sign
        );

        String result = RequestUtil.fromData(OCR_URL, params, img, "image");
        JsonObject object = (JsonObject) JsonParser.parseString(result);

        JsonElement errorCode = object.get("error_code");
        if (errorCode != null && errorCode.getAsInt() != 0) {
            throw new TranslateException("百度OCR错误(" + errorCode.getAsString() + ")");
        }

        return object.getAsJsonObject("data").getAsJsonArray("content").asList().stream()
                .map(JsonElement::getAsJsonObject).map(c -> {
                    String rect = c.get("rect").getAsString();
                    List<Integer> list = Arrays.stream(rect.split(" ")).map(Integer::parseInt).toList();
                    return new ResRegion(list.get(0), list.get(1), list.get(2), list.get(3),
                            c.get("dst").getAsString(), c.get("src").getAsString());
                }).toArray(ResRegion[]::new);
    }
}
