package com.itqa.group48.api.m6_purchasing;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.ApiClientHelper;
import com.itqa.group48.api.ApiClientHelper.ApiResult;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.PlaywrightException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Self-seeding and self-cleaning fixture helper for Module 6 purchasing API and UI tests.
 * Uses quiet API calls so ScenarioContext's lastResponse/lastJson remain untouched for test assertions.
 */
public class PurchasingFixtureHelper {

    private static final String ADMIN_TOKEN_KEY = "_m6FixtureAdminToken";
    private static final String SUB_CATEGORY_ID_KEY = "_m6FixtureSubCategoryId";

    private final ScenarioContext context;
    private final ApiClientHelper api;

    public PurchasingFixtureHelper(ScenarioContext context, ApiClientHelper api) {
        this.context = context;
        this.api = api;
    }

    public String getAdminToken() {
        String cached = context.get(ADMIN_TOKEN_KEY);
        if (cached != null && !cached.isBlank()) {
            return cached;
        }
        String token = api.loginAdmin();
        context.put(ADMIN_TOKEN_KEY, token);
        return token;
    }

    /**
     * Ensures the "Indoor" -> "Leafy" sub-category exists and returns its ID.
     */
    public int ensureSubCategoryId() {
        Integer cached = context.get(SUB_CATEGORY_ID_KEY);
        if (cached != null && cached > 0) {
            return cached;
        }

        String adminToken = getAdminToken();
        ApiResult listRes = api.sendQuiet("GET", "/api/admin/categories?size=100", null, adminToken);
        if (listRes.status() != 200 || listRes.json() == null) {
            throw new IllegalStateException("Failed to list categories: HTTP " + listRes.status() + " " + listRes.text());
        }

        JsonNode categories = extractContentArray(listRes.json().path("data"));
        Integer indoorId = null;
        Integer anySubId = null;

        for (JsonNode cat : categories) {
            String catName = cat.path("name").asText("");
            boolean hasParent = !cat.path("parentId").isNull() && cat.path("parentId").asInt(0) > 0;
            if (hasParent) {
                if (anySubId == null) {
                    anySubId = cat.path("id").asInt();
                }
                if ("Leafy".equalsIgnoreCase(catName)) {
                    int id = cat.path("id").asInt();
                    context.put(SUB_CATEGORY_ID_KEY, id);
                    return id;
                }
            } else if ("Indoor".equalsIgnoreCase(catName)) {
                indoorId = cat.path("id").asInt();
            }
        }

        if (indoorId == null) {
            Map<String, Object> mainBody = new LinkedHashMap<>();
            mainBody.put("name", "Indoor");
            mainBody.put("parentId", null);
            ApiResult createMain = api.sendQuiet("POST", "/api/admin/categories", mainBody, adminToken);
            if (createMain.status() == 201 && createMain.json() != null) {
                indoorId = createMain.json().path("data").path("id").asInt();
            } else if (anySubId != null) {
                context.put(SUB_CATEGORY_ID_KEY, anySubId);
                return anySubId;
            } else {
                throw new IllegalStateException("Failed to create Indoor main category: " + createMain.text());
            }
        }

        Map<String, Object> subBody = new LinkedHashMap<>();
        subBody.put("name", "Leafy");
        subBody.put("parentId", indoorId);
        ApiResult createSub = api.sendQuiet("POST", "/api/admin/categories", subBody, adminToken);
        if (createSub.status() == 201 && createSub.json() != null) {
            int subId = createSub.json().path("data").path("id").asInt();
            context.put(SUB_CATEGORY_ID_KEY, subId);
            return subId;
        }
        if (anySubId != null) {
            context.put(SUB_CATEGORY_ID_KEY, anySubId);
            return anySubId;
        }
        throw new IllegalStateException("Failed to create Leafy sub-category: " + createSub.text());
    }

    /**
     * Ensures a plant with the given name exists with exact price and quantity, returning its ID.
     */
    public int ensurePlant(String name, double price, int quantity) {
        String adminToken = getAdminToken();
        JsonNode found = findPlantByName(name, adminToken);

        if (found != null) {
            int id = found.path("id").asInt();
            String existingName = found.path("name").asText(name);
            int categoryId = found.path("categoryId").asInt(0);
            if (categoryId <= 0) {
                categoryId = ensureSubCategoryId();
            }
            Map<String, Object> updateBody = Map.of(
                    "name", existingName,
                    "categoryId", categoryId,
                    "price", price,
                    "quantity", quantity
            );
            ApiResult updateRes = api.sendQuiet("PUT", "/api/admin/plants/" + id, updateBody, adminToken);
            if (updateRes.status() != 200) {
                throw new IllegalStateException("Failed to update plant '" + existingName + "': HTTP "
                        + updateRes.status() + " " + updateRes.text());
            }
            return id;
        }

        int subCatId = ensureSubCategoryId();
        Map<String, Object> createBody = Map.of(
                "name", name,
                "categoryId", subCatId,
                "price", price,
                "quantity", quantity
        );
        ApiResult createRes = api.sendQuiet("POST", "/api/admin/plants", createBody, adminToken);
        if (createRes.status() != 201 || createRes.json() == null) {
            throw new IllegalStateException("Failed to create plant '" + name + "': HTTP "
                    + createRes.status() + " " + createRes.text());
        }
        return createRes.json().path("data").path("id").asInt();
    }

    /**
     * Registers a cleanup callback on ScenarioContext to restore a plant's price and stock after the scenario.
     */
    public void registerPlantRestore(String plantName, double defaultPrice, int defaultQuantity) {
        context.addCleanup(() -> ensurePlant(plantName, defaultPrice, defaultQuantity));
    }

    /**
     * Ensures a client account exists and can log in via API and UI.
     * Registers via the /client/register UI form when login fails (workaround for BUG-003 API registration issue).
     */
    public void ensureUiRegisteredClient(String username, String email, String password) {
        ApiResult loginAttempt = api.sendQuiet("POST", "/api/client/public/auth/login",
                Map.of("username", username, "password", password), null);
        if (loginAttempt.status() == 200) {
            return;
        }

        Browser tempBrowser = null;
        BrowserContext tempContext = null;
        Page tempPage = null;
        try {
            Browser browserToUse = context.getBrowser();
            if (browserToUse == null) {
                tempBrowser = launchHeadlessBrowser();
                browserToUse = tempBrowser;
            }
            tempContext = browserToUse.newContext(
                    new Browser.NewContextOptions().setTimezoneId(TestConfig.timezoneId())
            );
            tempPage = tempContext.newPage();
            tempPage.setDefaultTimeout(10000);

            tempPage.navigate(TestConfig.baseUrl() + "/client/register");
            tempPage.locator("#fullName").fill("Peer Tester");
            tempPage.locator("#email").fill(email);
            tempPage.locator("#username").fill(username);
            tempPage.locator("#password").fill(password);
            tempPage.locator("#confirmPassword").fill(password);
            tempPage.locator("#register-submit").click();
            tempPage.waitForURL(url -> url.contains("/client/login"));
        } finally {
            closeQuietly(tempPage);
            closeQuietly(tempContext);
            closeQuietly(tempBrowser);
        }
    }

    /**
     * Ensures the default client user has at least minCount purchases, creating purchases as needed
     * and restoring the target plant's stock afterwards.
     */
    public void ensureMinimumPurchasesForUser(int minCount, int plantId) {
        String clientToken = api.loginClient(TestConfig.clientUser(), TestConfig.clientPass());
        ApiResult listRes = api.sendQuiet("GET", "/api/client/purchases?size=100", null, clientToken);
        if (listRes.status() != 200 || listRes.json() == null) {
            throw new IllegalStateException("Failed to fetch user purchases: " + listRes.text());
        }

        JsonNode data = listRes.json().path("data");
        int total = data.has("totalElements")
                ? data.path("totalElements").asInt(0)
                : extractContentArray(data).size();

        if (total >= minCount) {
            return;
        }

        ensurePlant("Snake Plant", 12.50, 10);
        int needed = minCount - total;
        for (int i = 0; i < needed; i++) {
            if (i % 5 == 0) {
                ensurePlant("Snake Plant", 12.50, 10);
            }
            ApiResult purchaseRes = api.sendQuiet("POST", "/api/client/purchases",
                    Map.of("plantId", plantId, "quantity", 1), clientToken);
            if (purchaseRes.status() != 201) {
                throw new IllegalStateException("Failed to seed purchase #" + (i + 1) + ": " + purchaseRes.text());
            }
        }
        ensurePlant("Snake Plant", 12.50, 10);
    }

    /**
     * Seeds 3 recent purchases with distinct plant names, quantities, and totals for sorting checks.
     */
    public void ensureVariedPurchasesForUser() {
        String clientToken = api.loginClient(TestConfig.clientUser(), TestConfig.clientPass());
        int snakeId = ensurePlant("Snake Plant", 12.50, 10);
        int mintId = ensurePlant("Mint Herb", 10.00, 10);
        int roseId = ensurePlant("Rose Red", 1250.00, 10);

        registerPlantRestore("Snake Plant", 12.50, 10);
        registerPlantRestore("Mint Herb", 10.00, 5);
        registerPlantRestore("Rose Red", 1250.00, 3);

        api.sendQuiet("POST", "/api/client/purchases", Map.of("plantId", mintId, "quantity", 1), clientToken);
        api.sendQuiet("POST", "/api/client/purchases", Map.of("plantId", snakeId, "quantity", 3), clientToken);
        api.sendQuiet("POST", "/api/client/purchases", Map.of("plantId", roseId, "quantity", 2), clientToken);
    }

    /**
     * Creates a purchase on behalf of a specific client and returns the created purchase ID.
     */
    public int createClientPurchase(String clientToken, int plantId, int quantity) {
        ApiResult res = api.sendQuiet("POST", "/api/client/purchases",
                Map.of("plantId", plantId, "quantity", quantity), clientToken);
        if (res.status() != 201 || res.json() == null) {
            throw new IllegalStateException("Failed to create client purchase: HTTP " + res.status() + " " + res.text());
        }
        return res.json().path("data").path("id").asInt();
    }

    /**
     * Executes an Admin sale via API to simulate concurrent stock deduction.
     */
    public void createAdminSale(int plantId, int quantity) {
        ApiResult res = api.sendQuiet("POST", "/api/admin/sales",
                Map.of("plantId", plantId, "quantity", quantity), getAdminToken());
        if (res.status() != 201) {
            throw new IllegalStateException("Failed to create admin sale: HTTP " + res.status() + " " + res.text());
        }
    }

    /**
     * Retrieves current available stock for a plant via the Admin plants API.
     */
    public int getAdminPlantStock(int plantId) {
        ApiResult res = api.sendQuiet("GET", "/api/admin/plants/" + plantId, null, getAdminToken());
        if (res.status() != 200 || res.json() == null) {
            throw new IllegalStateException("Failed to fetch plant " + plantId + ": " + res.text());
        }
        return res.json().path("data").path("quantity").asInt();
    }

    private JsonNode findPlantByName(String name, String adminToken) {
        ApiResult listRes = api.sendQuiet("GET", "/api/admin/plants?size=100", null, adminToken);
        if (listRes.status() == 200 && listRes.json() != null) {
            JsonNode match = findMatchingPlant(extractContentArray(listRes.json().path("data")), name);
            if (match != null) {
                return match;
            }
        }
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);
        ApiResult searchRes = api.sendQuiet("GET", "/api/admin/plants?search=" + encoded + "&size=100", null, adminToken);
        if (searchRes.status() == 200 && searchRes.json() != null) {
            return findMatchingPlant(extractContentArray(searchRes.json().path("data")), name);
        }
        return null;
    }

    private JsonNode findMatchingPlant(JsonNode items, String name) {
        for (JsonNode item : items) {
            if (name.equalsIgnoreCase(item.path("name").asText(""))) {
                return item;
            }
        }
        return null;
    }

    private JsonNode extractContentArray(JsonNode dataNode) {
        if (dataNode.has("content") && dataNode.get("content").isArray()) {
            return dataNode.get("content");
        }
        return dataNode;
    }

    private Browser launchHeadlessBrowser() {
        String channel = TestConfig.browserChannel();
        try {
            BrowserType.LaunchOptions options = new BrowserType.LaunchOptions().setHeadless(true);
            if (channel != null && !channel.isBlank()) {
                options.setChannel(channel);
            }
            return context.getPlaywright().chromium().launch(options);
        } catch (PlaywrightException ex) {
            return context.getPlaywright().chromium().launch(new BrowserType.LaunchOptions().setHeadless(true));
        }
    }

    private static void closeQuietly(AutoCloseable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (Exception ignored) {
                // Ignore resource cleanup failures
            }
        }
    }
}
