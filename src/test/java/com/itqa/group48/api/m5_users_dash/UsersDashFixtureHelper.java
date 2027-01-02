package com.itqa.group48.api.m5_users_dash;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Self-seeding and self-cleaning fixture helper for Module 5 User Management, Dashboard, and Health tests.
 * Never deactivates the shared default "user" account; uses dedicated client "m5user_01" with cleanup restore.
 */
public class UsersDashFixtureHelper {

    public static final String M5_CLIENT_USER = "m5user_01";
    public static final String M5_CLIENT_EMAIL = "m5user_01@example.com";
    public static final String M5_CLIENT_PASS = "Secret@123";
    public static final String M5_ALT_USER = "m5userX01";
    public static final String M5_ALT_EMAIL = "m5userx01@example.com";

    private static final String ADMIN_TOKEN_KEY = "_m5FixtureAdminToken";
    private static final AtomicInteger COUNTER = new AtomicInteger(10);

    private final ScenarioContext context;
    private final ApiClientHelper api;

    public UsersDashFixtureHelper(ScenarioContext context, ApiClientHelper api) {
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
     * Generates a unique <= 14-char username for registration tests.
     */
    public String uniqueUsername(String prefix) {
        long suffix = (System.currentTimeMillis() % 10000L) * 100L + (COUNTER.incrementAndGet() % 100);
        String candidate = prefix + suffix;
        return candidate.length() > 14 ? candidate.substring(0, 14) : candidate;
    }

    public String uniquePlantName(String prefix) {
        long suffix = (System.currentTimeMillis() % 100000L) * 100L + (COUNTER.incrementAndGet() % 100);
        String name = prefix + " " + suffix;
        return name.length() > 25 ? name.substring(0, 25).trim() : name;
    }

    /**
     * Ensures a client user exists (registering via /client/register UI if absent) and returns its user record.
     */
    public JsonNode ensureClientExists(String username, String email, String password) {
        JsonNode found = findUserByUsername(username);
        if (found != null) {
            return found;
        }
        registerViaUi("M5 Tester", email, username, password);
        JsonNode created = findUserByUsername(username);
        if (created == null) {
            throw new IllegalStateException("Failed to register client user: " + username);
        }
        return created;
    }

    /**
     * Ensures the given client user is in the target status ("ACTIVE" or "INACTIVE")
     * and optionally registers a cleanup callback to restore the user to ACTIVE after the scenario.
     */
    public int ensureClientStatus(String username, String email, String password, String targetStatus, boolean restoreActiveOnCleanup) {
        JsonNode user = ensureClientExists(username, email, password);
        int userId = user.path("id").asInt();
        String currentStatus = user.path("status").asText("");

        if (restoreActiveOnCleanup) {
            context.addCleanup(() -> activateUserQuietly(userId));
        }

        if (!targetStatus.equalsIgnoreCase(currentStatus)) {
            if ("ACTIVE".equalsIgnoreCase(targetStatus)) {
                activateUserQuietly(userId);
            } else {
                deactivateUserQuietly(userId);
            }
        }
        return userId;
    }

    public void activateUserQuietly(int userId) {
        api.sendQuiet("PATCH", "/api/admin/users/" + userId + "/activate", null, getAdminToken());
    }

    public void deactivateUserQuietly(int userId) {
        api.sendQuiet("PATCH", "/api/admin/users/" + userId + "/deactivate", null, getAdminToken());
    }

    public void ensureMinimumClients(int minCount) {
        ApiResult res = api.sendQuiet("GET", "/api/admin/users?size=100", null, getAdminToken());
        if (res.status() != 200 || res.json() == null) {
            throw new IllegalStateException("Failed to list users: " + res.text());
        }
        int total = res.json().path("data").path("totalElements").asInt(
                res.json().path("data").path("content").size()
        );
        ensureClientExists(M5_CLIENT_USER, M5_CLIENT_EMAIL, M5_CLIENT_PASS);
        if (total < minCount) {
            ensureClientExists(M5_ALT_USER, M5_ALT_EMAIL, M5_CLIENT_PASS);
        }
        for (int i = total + 1; i < minCount; i++) {
            String uname = uniqueUsername("m5u_");
            ensureClientExists(uname, uname + "@example.com", M5_CLIENT_PASS);
        }
    }

    public int ensurePlantWithRestore(String plantName, double price, int minQuantity) {
        String token = getAdminToken();
        JsonNode found = findPlantByName(plantName, token);
        if (found != null) {
            int id = found.path("id").asInt();
            String prevName = found.path("name").asText(plantName);
            int catId = found.path("categoryId").asInt();
            double prevPrice = found.path("price").asDouble();
            int prevQty = found.path("quantity").asInt();

            if (Math.abs(prevPrice - price) > 0.001 || prevQty < minQuantity) {
                int newQty = Math.max(prevQty, minQuantity);
                context.addCleanup(() -> updatePlantQuietly(id, prevName, catId, prevPrice, prevQty));
                updatePlantQuietly(id, prevName, catId, price, newQty);
            } else {
                context.addCleanup(() -> updatePlantQuietly(id, prevName, catId, prevPrice, prevQty));
            }
            return id;
        }
        int subCatId = ensureAnySubCategory();
        ApiResult createRes = api.sendQuiet("POST", "/api/admin/plants",
                Map.of("name", plantName, "categoryId", subCatId, "price", price, "quantity", minQuantity),
                token);
        if (createRes.status() != 201 || createRes.json() == null) {
            throw new IllegalStateException("Failed to create plant '" + plantName + "': " + createRes.text());
        }
        return createRes.json().path("data").path("id").asInt();
    }

    public TempPlant createTempPlantWithCleanup(int quantity) {
        int subCatId = ensureAnySubCategory();
        String name = uniquePlantName("M5Low");
        ApiResult res = api.sendQuiet("POST", "/api/admin/plants",
                Map.of("name", name, "categoryId", subCatId, "price", 10.00, "quantity", quantity),
                getAdminToken());
        if (res.status() != 201 || res.json() == null) {
            throw new IllegalStateException("Failed to create temp plant: " + res.text());
        }
        int id = res.json().path("data").path("id").asInt();
        context.addCleanup(() -> api.sendQuiet("DELETE", "/api/admin/plants/" + id, null, getAdminToken()));
        return new TempPlant(id, name);
    }

    public int createClientPurchaseWithSaleCleanup(String clientUsername, String clientPassword, int plantId, int qty) {
        String clientToken = api.loginClient(clientUsername, clientPassword);
        ApiResult res = api.sendQuiet("POST", "/api/client/purchases",
                Map.of("plantId", plantId, "quantity", qty), clientToken);
        if (res.status() != 201 || res.json() == null) {
            throw new IllegalStateException("Failed to create purchase for " + clientUsername + ": " + res.text());
        }
        int purchaseId = res.json().path("data").path("id").asInt();
        context.addCleanup(() -> api.sendQuiet("DELETE", "/api/admin/sales/" + purchaseId, null, getAdminToken()));
        return purchaseId;
    }

    public List<JsonNode> fetchAllPages(String basePathWithSize100) {
        List<JsonNode> all = new ArrayList<>();
        String token = getAdminToken();
        int page = 1;
        while (true) {
            String sep = basePathWithSize100.contains("?") ? "&" : "?";
            ApiResult res = api.sendQuiet("GET", basePathWithSize100 + sep + "page=" + page + "&size=100", null, token);
            if (res.status() != 200 || res.json() == null) {
                throw new IllegalStateException("Failed to fetch " + basePathWithSize100 + ": " + res.text());
            }
            JsonNode data = res.json().path("data");
            JsonNode content = data.path("content");
            for (JsonNode item : content) {
                all.add(item);
            }
            int totalPages = data.path("totalPages").asInt(1);
            if (page >= totalPages || content.isEmpty()) {
                break;
            }
            page++;
        }
        return all;
    }

    public JsonNode findUserByUsername(String username) {
        String encoded = URLEncoder.encode(username, StandardCharsets.UTF_8);
        ApiResult res = api.sendQuiet("GET", "/api/admin/users?search=" + encoded + "&size=100", null, getAdminToken());
        if (res.status() == 200 && res.json() != null) {
            for (JsonNode user : res.json().path("data").path("content")) {
                if (username.equalsIgnoreCase(user.path("username").asText(""))) {
                    return user;
                }
            }
        }
        return null;
    }

    private void registerViaUi(String fullName, String email, String username, String password) {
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
            tempPage.locator("#fullName").fill(fullName);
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

    private int ensureAnySubCategory() {
        ApiResult res = api.sendQuiet("GET", "/api/admin/categories?size=100", null, getAdminToken());
        if (res.status() == 200 && res.json() != null) {
            for (JsonNode cat : res.json().path("data").path("content")) {
                if (!cat.path("parentId").isNull() && cat.path("parentId").asInt(0) > 0) {
                    return cat.path("id").asInt();
                }
            }
        }
        throw new IllegalStateException("No sub-category found in system");
    }

    private JsonNode findPlantByName(String name, String token) {
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);
        ApiResult res = api.sendQuiet("GET", "/api/admin/plants?search=" + encoded + "&size=100", null, token);
        if (res.status() == 200 && res.json() != null) {
            for (JsonNode plant : res.json().path("data").path("content")) {
                if (name.equalsIgnoreCase(plant.path("name").asText(""))) {
                    return plant;
                }
            }
        }
        return null;
    }

    private void updatePlantQuietly(int id, String name, int categoryId, double price, int quantity) {
        api.sendQuiet("PUT", "/api/admin/plants/" + id,
                Map.of("name", name, "categoryId", categoryId, "price", price, "quantity", quantity),
                getAdminToken());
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

    public record TempPlant(int id, String name) {
    }
}
