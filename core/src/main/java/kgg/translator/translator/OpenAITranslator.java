package kgg.translator.translator;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import kgg.translator.TranslatorConfig;
import kgg.translator.exception.TranslateException;
import kgg.translator.util.RequestUtil;
import org.apache.logging.log4j.util.Strings;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;


public class OpenAITranslator extends Translator {
    private static final Gson gson = new Gson();

    private String model = "";
    private String url = "";
    private String apiKey = "";
    private int qps = 4;
    private boolean enableThinking = false;


    @Override
    public boolean isConfigured() {
        return !Strings.isEmpty(apiKey) &&
               !Strings.isEmpty(model) &&
               !Strings.isEmpty(url);
    }

    @Override
    public String translate(String text, String from, String to, String source) throws IOException {
        // 使用 TranslatorConfig.prompt 作为模板，替换 {from} {to} {text} {source}
        String msg = TranslatorConfig.prompt
                .replace("{from}", from)
                .replace("{to}", to)
                .replace("{text}", text)
                .replace("{source}", source);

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
            .uri(URI.create(url + "/chat/completions"))
            .header("Content-Type", "application/json")
            .timeout(java.time.Duration.ofSeconds(30))
            .POST(HttpRequest.BodyPublishers.ofString(body));

        // 添加认证头
        if (!apiKey.isEmpty()) {
            requestBuilder.header("Authorization", "Bearer " + apiKey);
        }

        HttpRequest request = requestBuilder.build();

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
            throw new TranslateException("API请求失败: HTTP " + response.statusCode() + response.body());
        }


        String resp = response.body();
        String translatedText = parseResponse(resp);

        if (translatedText.isEmpty()) {
            throw new TranslateException("LLM返回空结果");
        }

        return translatedText;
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
        requestBody.addProperty("reasoning_effort", "low");
        requestBody.addProperty("enable_thinking", enableThinking);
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
        if (object.has("model")) model = object.get("model").getAsString();
        if (object.has("url")) url = object.get("url").getAsString();
        if (object.has("apiKey")) apiKey = object.get("apiKey").getAsString();
        if (object.has("qps")) qps = object.get("qps").getAsInt();
        if (object.has("enableThinking")) enableThinking = object.get("enableThinking").getAsBoolean();
    }

    @Override
    public void writeConfig(JsonObject object) {
        super.writeConfig(object);
        object.addProperty("model", model);
        object.addProperty("url", url);
        object.addProperty("apiKey", apiKey);
        object.addProperty("qps", qps);
        object.addProperty("enableThinking", enableThinking);
    }

    @Override
    public int getQPS() {
        return qps;
    }

    // ==================== getter / setter ====================

    public String getModel() { return model; }
    public String getUrl() { return url; }
    public String getApiKey() { return apiKey; }
    public void setModel(String model) { this.model = model; }
    public void setUrl(String url) {
        if (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        this.url = url;
    }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public void setQPS(int qps) { this.qps = qps; }
    public boolean isEnableThinking() { return enableThinking; }
    public void setEnableThinking(boolean enableThinking) { this.enableThinking = enableThinking; }
}