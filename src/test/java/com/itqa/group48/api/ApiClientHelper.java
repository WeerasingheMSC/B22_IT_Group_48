package com.itqa.group48.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;

import java.util.Locale;
import java.util.Map;

/**
 * Shared Playwright API request wrapper for authentication and JSON requests.
 */
public class ApiClientHelper {

    private final ScenarioContext context;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ApiClientHelper(ScenarioContext context) {
        this.context = context;
    }

    public record ApiResult(int status, String text, JsonNode json) {
    }

    public String loginAdmin() {
        ApiResult result = sendQuiet("POST", "/api/admin/auth/login",
                Map.of("username", TestConfig.adminUser(), "password", TestConfig.adminPass()),
                null);
        if (result.status() != 200 || result.json() == null) {
            throw new IllegalStateException("Admin login failed with HTTP " + result.status() + ": " + result.text());
        }
        String token = result.json().path("data").path("token").asText("");
        if (token.isBlank()) {
            throw new IllegalStateException("Admin login response missing data.token: " + result.text());
        }
        return token;
    }

    public String loginClient(String username, String password) {
        ApiResult result = sendQuiet("POST", "/api/client/public/auth/login",
                Map.of("username", username, "password", password),
                null);
        if (result.status() != 200 || result.json() == null) {
            throw new IllegalStateException("Client login failed for " + username + " with HTTP "
                    + result.status() + ": " + result.text());
        }
        String token = result.json().path("data").path("token").asText("");
        if (token.isBlank()) {
            throw new IllegalStateException("Client login response missing data.token: " + result.text());
        }
        return token;
    }

    /**
     * Sends an HTTP request and records the response in ScenarioContext.
     */
    public APIResponse sendJson(String method, String path, Object bodyOrRawJsonString, String bearerToken) {
        APIResponse response = executeRequest(method, path, bodyOrRawJsonString, bearerToken);
        String text = response.text();
        JsonNode json = parseJsonQuietly(text);

        context.setLastResponse(response);
        context.setLastResponseText(text);
        context.setLastJson(json);
        return response;
    }

    /**
     * Sends an HTTP request without overwriting ScenarioContext's lastResponse or lastJson.
     */
    public ApiResult sendQuiet(String method, String path, Object bodyOrRawJsonString, String bearerToken) {
        APIResponse response = executeRequest(method, path, bodyOrRawJsonString, bearerToken);
        String text = response.text();
        JsonNode json = parseJsonQuietly(text);
        return new ApiResult(response.status(), text, json);
    }

    private APIResponse executeRequest(String method, String path, Object bodyOrRawJsonString, String bearerToken) {
        APIRequestContext api = context.getApiRequest();
        if (api == null) {
            throw new IllegalStateException("APIRequestContext is not initialized in ScenarioContext");
        }

        RequestOptions options = RequestOptions.create();
        if (bearerToken != null && !bearerToken.isEmpty()) {
            options.setHeader("Authorization", "Bearer " + bearerToken);
        }
        if (bodyOrRawJsonString != null) {
            options.setHeader("Content-Type", "application/json");
            if (bodyOrRawJsonString instanceof String rawJson) {
                options.setData(rawJson);
            } else {
                try {
                    options.setData(objectMapper.writeValueAsString(bodyOrRawJsonString));
                } catch (JsonProcessingException e) {
                    throw new IllegalArgumentException("Failed to serialize request body", e);
                }
            }
        }

        return switch (method.toUpperCase(Locale.ROOT)) {
            case "GET" -> api.get(path, options);
            case "POST" -> api.post(path, options);
            case "PUT" -> api.put(path, options);
            case "PATCH" -> api.patch(path, options);
            case "DELETE" -> api.delete(path, options);
            default -> throw new IllegalArgumentException("Unsupported HTTP method: " + method);
        };
    }

    private JsonNode parseJsonQuietly(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(text);
        } catch (Exception ignored) {
            return null;
        }
    }
}
