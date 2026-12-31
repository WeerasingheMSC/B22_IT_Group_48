package com.itqa.group48.context;

import com.fasterxml.jackson.databind.JsonNode;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * PicoContainer-managed per-scenario state shared across hooks, helpers, and step definitions.
 */
public class ScenarioContext {

    private Playwright playwright;
    private APIRequestContext apiRequest;
    private Browser browser;
    private BrowserContext browserContext;
    private Page page;

    private APIResponse lastResponse;
    private String lastResponseText;
    private JsonNode lastJson;

    private final Map<String, Object> stash = new HashMap<>();
    private final List<Runnable> cleanups = new ArrayList<>();

    public Playwright getPlaywright() {
        return playwright;
    }

    public void setPlaywright(Playwright playwright) {
        this.playwright = playwright;
    }

    public APIRequestContext getApiRequest() {
        return apiRequest;
    }

    public void setApiRequest(APIRequestContext apiRequest) {
        this.apiRequest = apiRequest;
    }

    public Browser getBrowser() {
        return browser;
    }

    public void setBrowser(Browser browser) {
        this.browser = browser;
    }

    public BrowserContext getBrowserContext() {
        return browserContext;
    }

    public void setBrowserContext(BrowserContext browserContext) {
        this.browserContext = browserContext;
    }

    public Page getPage() {
        return page;
    }

    public void setPage(Page page) {
        this.page = page;
    }

    public APIResponse getLastResponse() {
        return lastResponse;
    }

    public void setLastResponse(APIResponse lastResponse) {
        this.lastResponse = lastResponse;
    }

    public String getLastResponseText() {
        return lastResponseText;
    }

    public void setLastResponseText(String lastResponseText) {
        this.lastResponseText = lastResponseText;
    }

    public JsonNode getLastJson() {
        return lastJson;
    }

    public void setLastJson(JsonNode lastJson) {
        this.lastJson = lastJson;
    }

    public Map<String, Object> getStash() {
        return stash;
    }

    public void put(String key, Object value) {
        stash.put(key, value);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String key) {
        return (T) stash.get(key);
    }

    public void addCleanup(Runnable cleanup) {
        if (cleanup != null) {
            cleanups.add(cleanup);
        }
    }

    /**
     * Executes registered cleanup callbacks in reverse registration order, ignoring individual errors.
     */
    public void runCleanups() {
        for (int i = cleanups.size() - 1; i >= 0; i--) {
            try {
                cleanups.get(i).run();
            } catch (Exception ignored) {
                // Keep tearing down remaining cleanups and Playwright resources
            }
        }
        cleanups.clear();
    }
}
