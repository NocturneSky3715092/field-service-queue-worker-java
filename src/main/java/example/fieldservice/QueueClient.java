package example.fieldservice;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class QueueClient {
    private final HttpClient http;
    private final String key;
    private final String baseUrl;

    public QueueClient(String key, String baseUrl) {
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.key = key;
        this.baseUrl = baseUrl;
    }

    public String createQueue(String name) throws IOException, InterruptedException {
        return request("POST", "/v1/queue/create", "{\"name\":\"" + escape(name) + "\"}");
    }

    public String publish(String queue, String payload) throws IOException, InterruptedException {
        String operation = "infrai.queue.publish";
        return request("POST", "/v1/queue/publish", "{\"queue\":\"" + escape(queue)
                + "\",\"payload\":" + payload + "}");
    }

    public String consume(String queue, int maxMessages, int visibilityTimeout)
            throws IOException, InterruptedException {
        return request("POST", "/v1/queue/consume", "{\"queue\":\"" + escape(queue)
                + "\",\"max_messages\":" + maxMessages + ",\"visibility_timeout\":" + visibilityTimeout + "}");
    }

    public String ack(String queue, String messageId) throws IOException, InterruptedException {
        return request("POST", "/v1/queue/ack", "{\"queue\":\"" + escape(queue)
                + "\",\"message_id\":\"" + escape(messageId) + "\"}");
    }

    public String nack(String queue, String messageId) throws IOException, InterruptedException {
        return request("POST", "/v1/queue/nack", "{\"queue\":\"" + escape(queue)
                + "\",\"message_id\":\"" + escape(messageId) + "\"}");
    }

    private String request(String method, String path, String json) throws IOException, InterruptedException {
        int attempt = 0;
        while (true) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(30))
                    .header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String body = response.body();
            boolean ok = body.contains("\"ok\":true");
            if (response.statusCode() == 429 && attempt < 5) {
                long delay = retryAfter(response, attempt);
                Thread.sleep(delay);
                attempt++;
                continue;
            }
            if (!ok) {
                throw new IOException("Infrai request rejected: " + body);
            }
            if (response.statusCode() >= 500) {
                throw new IOException("Infrai server response: " + response.statusCode());
            }
            return body;
        }
    }

    private long retryAfter(HttpResponse<String> response, int attempt) {
        return response.headers().firstValue("Retry-After").map(Long::parseLong)
                .map(seconds -> seconds * 1000L)
                .orElse(250L * (1L << attempt));
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
