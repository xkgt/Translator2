package kgg.translator.translator;

import com.google.common.hash.Hashing;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import kgg.translator.exception.ErrorCodeException;
import kgg.translator.ocrtrans.ResRegion;
import kgg.translator.util.RequestUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 有道翻译器。
 * 使用有道翻译API，支持文本翻译和OCR图片翻译。
 */
public class YouDaoTranslator extends Translator {
    private static final String URL = "https://openapi.youdao.com/api";
    private static final String OCR_URL = "https://openapi.youdao.com/ocrtransapi";

    private String appId = "";
    private String appKey = "";
    private int qps = 10;

    @Override
    public String getName() {
        return "有道翻译";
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
        Map<String, Object> params = buildParams(text, from, to);
        params.put("strict", "true");

        String result = RequestUtil.get(URL, params);
        JsonObject object = (JsonObject) JsonParser.parseString(result);

        int errorCode = Integer.parseInt(object.get("errorCode").getAsString());
        if (errorCode != 0) {
            throw new ErrorCodeException("youdao", String.valueOf(errorCode));
        }

        return object.get("translation").getAsString();
    }

    @Override
    public ResRegion[] ocrtrans(byte[] img, String from, String to) throws IOException {
        String q = Base64.getEncoder().encodeToString(img);
        Map<String, Object> params = buildParams(q, from, to);
        params.put("type", "1");

        String result = RequestUtil.form(OCR_URL, params);
        JsonObject object = (JsonObject) JsonParser.parseString(result);

        int errorCode = Integer.parseInt(object.get("errorCode").getAsString());
        if (errorCode != 0) {
            throw new ErrorCodeException("youdao", String.valueOf(errorCode));
        }

        return object.getAsJsonArray("resRegions").asList().stream()
                .map(JsonElement::getAsJsonObject).map(e -> {
                    String rect = e.get("boundingBox").getAsString();
                    List<Integer> list = Arrays.stream(rect.split(",")).map(Integer::parseInt).toList();
                    return new ResRegion(list.get(0), list.get(1), list.get(2), list.get(3),
                            e.get("tranContent").getAsString(), e.get("context").getAsString());
                }).toArray(ResRegion[]::new);
    }

    /**
     * 构建有道API请求参数。
     * appId 对应有道API的 appKey 参数，
     * appKey 对应有道API的 appSecret（用于签名）。
     */
    private Map<String, Object> buildParams(String q, String from, String to) {
        String curTime = String.valueOf(System.currentTimeMillis() / 1000);
        String input = q.length() > 20 ? q.substring(0, 10) + q.length() + q.substring(q.length() - 10) : q;
        String sign = Hashing.sha256().hashString(appId + input + curTime + curTime + appKey, StandardCharsets.UTF_8).toString();

        Map<String, Object> params = new LinkedHashMap<>();
        params.put("q", q);
        params.put("from", from);
        params.put("to", to);
        params.put("appKey", appId);
        params.put("salt", curTime);
        params.put("sign", sign);
        params.put("signType", "v3");
        params.put("curtime", curTime);
        return params;
    }
}
