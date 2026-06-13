package kgg.translator.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.StringJoiner;
import java.util.UUID;

public class RequestUtil {
    private static final HttpClient CLIENT = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    /**
     * 将参数 Map 编码为 URL query 字符串。
     */
    private static String buildQuery(Map<String, Object> params) {
        StringJoiner joiner = new StringJoiner("&");
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            joiner.add(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8)
                    + "=" + URLEncoder.encode(String.valueOf(entry.getValue()), StandardCharsets.UTF_8));
        }
        return joiner.toString();
    }

    /**
     * 拼接 URL 和 query 字符串。
     */
    private static String concatenateURL(String url, String query) {
        return url.contains("?") ? url + "&" + query : url + "?" + query;
    }

    /**
     * 用get方法请求
     */
    public static String get(String url, Map<String, Object> params) throws IOException {
        String query = buildQuery(params);
        URI uri = URI.create(concatenateURL(url, query));
        HttpRequest request = HttpRequest.newBuilder(uri).GET().build();
        return send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    public static String form(String url, Map<String, Object> params) throws IOException {
        String requestBody = buildQuery(params);
        URI uri = URI.create(url);
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(uri)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody));
        HttpRequest request = requestBuilder.build();
        return send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    /**
     * 附带文件
     */
    public static String fromData(String url, Map<String, Object> params, byte[] fileData, String name) throws IOException {
        String query = buildQuery(params);
        URI uri = URI.create(concatenateURL(url, query));
        // 构建请求体
        String boundary = UUID.randomUUID().toString();
        ByteArrayOutputStream bodyOutputStream = new ByteArrayOutputStream();
        bodyOutputStream.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        bodyOutputStream.write(("Content-Disposition: form-data; name=\"" + name + "\"; filename=\"file\"\r\n").getBytes(StandardCharsets.UTF_8));
        bodyOutputStream.write("Content-Type: application/octet-stream\r\n\r\n".getBytes(StandardCharsets.UTF_8));
        bodyOutputStream.write(fileData);
        bodyOutputStream.write("\r\n".getBytes(StandardCharsets.UTF_8));
        bodyOutputStream.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        // 请求
        HttpRequest request = HttpRequest.newBuilder(uri)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(bodyOutputStream.toByteArray()))
                .build();
        return send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    public static <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler) throws IOException {
        try {
            return CLIENT.send(request, handler);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    public static HttpClient getClient() {
        return CLIENT;
    }
}