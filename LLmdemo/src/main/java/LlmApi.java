import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 通过 OpenAI Responses API 调用模型。
 * API Key 和服务地址分别通过 OPENAI_API_KEY、OPENAI_BASE_URL 配置；
 * 模型可在构造时指定，未指定时读取 OPENAI_MODEL。
 */
public class LlmApi extends LlmChat {
    private static final Duration REQUEST_TIMEOUT = Duration.ofMinutes(2);
    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private final HttpClient httpClient;
    private final URI responsesUri;
    private final String apiKey;

    public LlmApi(String model, String systemPrompt) {
        super(resolveModel(model), systemPrompt);
        String baseUrl = System.getenv().getOrDefault(
                "OPENAI_BASE_URL", "https://api.openai.com/v1").strip();
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        this.responsesUri = URI.create(baseUrl + "/responses");
        this.apiKey = System.getenv("OPENAI_API_KEY");
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .build();
    }

    private static String resolveModel(String model) {
        if (model != null && !model.isBlank()) {
            return model;
        }
        return System.getenv().getOrDefault("OPENAI_MODEL", "gpt-4.1-mini");
    }

    @Override
    protected String complete(String prompt) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("请设置 OPENAI_API_KEY 环境变量");
        }

        try {
            String requestBody = JSON_MAPPER.createObjectNode()
                    .put("model", model)
                    .put("input", prompt)
                    .toString();
            HttpRequest request = HttpRequest.newBuilder(responsesUri)
                    .timeout(REQUEST_TIMEOUT)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("OpenAI Responses API 请求失败（HTTP "
                        + response.statusCode() + "）：" + response.body());
            }

            String output = extractText(JSON_MAPPER.readTree(response.body()));
            if (output.isBlank()) {
                throw new IllegalStateException("OpenAI Responses API 返回了空响应");
            }
            return output.strip();
        } catch (IOException exception) {
            throw new IllegalStateException("无法发送或解析 OpenAI Responses API 响应", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("等待 OpenAI Responses API 时被中断", exception);
        }
    }

    private String extractText(JsonNode response) {
        JsonNode outputText = response.path("output_text");
        if (outputText.isString() && !outputText.stringValue().isBlank()) {
            return outputText.stringValue();
        }

        StringBuilder text = new StringBuilder();
        JsonNode outputItems = response.path("output");
        if (outputItems.isArray()) {
            for (JsonNode outputItem : outputItems) {
                JsonNode contentItems = outputItem.path("content");
                if (!contentItems.isArray()) {
                    continue;
                }
                for (JsonNode contentItem : contentItems) {
                    JsonNode contentType = contentItem.path("type");
                    JsonNode contentText = contentItem.path("text");
                    if ("output_text".equals(contentType.stringValue(""))
                            && contentText.isString()) {
                        text.append(contentText.stringValue());
                    }
                }
            }
        }
        return text.toString();
    }
}
