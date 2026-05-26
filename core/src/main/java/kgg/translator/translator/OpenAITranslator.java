package kgg.translator.translator;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import kgg.translator.TranslatorConfig;
import kgg.translator.exception.TranslateException;
import kgg.translator.util.RequestUtil;
import org.apache.commons.lang3.text.StrSubstitutor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.util.Strings;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;


public class OpenAITranslator extends Translator {
    private static final Logger LOGGER = LogManager.getLogger(OpenAITranslator.class);
    private static final Gson gson = new Gson();

    private String model = "";
    private String url = "";
    private String apiKey = "";
    private long lastRequestTime = 0;


    @Override
    public boolean isConfigured() {
        return !Strings.isEmpty(apiKey) &&
               !Strings.isEmpty(model) &&
               !Strings.isEmpty(url);
    }

    @Override
    public String translate(String text, String from, String to, String source) throws IOException {
        try {
            // 使用 TranslatorConfig.prompt 作为模板，替换 {from} {to} {text} {source}
            Map<String, String> map = new HashMap<>();
            map.put("source", source);
            map.put("to", to);
            map.put("from", from);
            map.put("text", text);

            StrSubstitutor strSubstitutor = new StrSubstitutor(map);
            strSubstitutor.setVariablePrefix("{");
            strSubstitutor.setVariableSuffix("}");
            String msg = strSubstitutor.replace(TranslatorConfig.prompt);

            // 构建消息
            JsonArray messages = new JsonArray();
            JsonObject userMessage = new JsonObject();
            userMessage.addProperty("role", "user");
            userMessage.addProperty("content", msg);
            messages.add(userMessage);

            // 发送请求
            HttpClient client = RequestUtil.getClient();
            String body = buildBody(messages);

            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(java.time.Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(body));

            // 添加认证头
            if (!apiKey.isEmpty()) {
                requestBuilder.header("Authorization", "Bearer " + apiKey);
            }

            HttpRequest request = requestBuilder.build();

            LOGGER.debug("发送LLM翻译请求: {} -> {}", from, to);

            HttpResponse<String> response;
            try {
                response = client.send(request, HttpResponse.BodyHandlers.ofString());
            } catch (InterruptedException e) {
                throw new IOException("请求被中断", e);
            }

            // 检查响应状态
            if (response.statusCode() != 200) {
                StringBuilder sb = new StringBuilder();
                sb.append("LLM API请求失败！\n");
                sb.append("状态码: ").append(response.statusCode()).append("\n");
                sb.append("响应头:\n");
                response.headers().map().forEach((k, v) -> sb.append("  ").append(k).append(": ").append(v).append("\n"));
                sb.append("响应体:\n").append(response.body());

                LOGGER.error(sb.toString());
                throw new TranslateException("API请求失败: HTTP " + response.statusCode() + response.body());
            }


            String resp = response.body();
            String translatedText = parseResponse(resp);

            if (translatedText.isEmpty()) {
                LOGGER.warn("LLM返回空翻译结果，返回原文");
                return text;
            }

            LOGGER.debug("LLM翻译成功: {} -> {}", text, translatedText);
            return translatedText;

        } finally {
            lastRequestTime = System.currentTimeMillis();
        }
    }

    /**
     * 解析API响应
     */
    private String parseResponse(String body) throws TranslateException {
        try {
            JsonObject object = JsonParser.parseString(body).getAsJsonObject();

            // 检查是否有API错误
            if (object.has("error")) {
                JsonObject error = object.getAsJsonObject("error");
                String errorMessage = error.has("message") ?
                    error.get("message").getAsString() :
                    "未知错误";
                throw new TranslateException("API错误: " + errorMessage);
            }

            JsonObject message = object.getAsJsonArray("choices")
                .get(0).getAsJsonObject()
                .getAsJsonObject("message");

            return message.get("content").getAsString().trim();

        } catch (Exception e) {
            if (e instanceof TranslateException) {
                throw (TranslateException) e;
            }
            LOGGER.error("解析LLM响应失败: {}", body, e);
            throw new TranslateException("解析响应失败: " + e.getMessage());
        }
    }

    /**
     * 构建请求体。参数：model, messages, stream=false, temperature=0（最小随机性）
     */
    private String buildBody(JsonArray messages) {
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("model", model);
        requestBody.add("messages", messages);
        requestBody.addProperty("stream", false);
        requestBody.addProperty("temperature", 0);
        return gson.toJson(requestBody);
    }

    @Override
    public String getName() {
        return "OpenAI";
    }

    @Override
    public String getLanguageType() {
        return "OpenAI";
    }

    @Override
    public void readConfig(JsonObject object) {
        super.readConfig(object);
        model = object.get("model").getAsString();
        url = object.get("url").getAsString();
        apiKey = object.get("apiKey").getAsString();
    }

    @Override
    public void writeConfig(JsonObject object) {
        super.writeConfig(object);
        object.addProperty("model", model);
        object.addProperty("url", url);
        object.addProperty("apiKey", apiKey);
    }

    // ==================== getter / setter ====================

    public String getModel() { return model; }
    public String getUrl() { return url; }
    public String getApiKey() { return apiKey; }
    public void setModel(String model) { this.model = model; }
    public void setUrl(String url) { this.url = url; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
}