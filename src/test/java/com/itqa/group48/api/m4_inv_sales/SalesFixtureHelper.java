package com.itqa.group48.api.m4_inv_sales;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.ApiClientHelper;
import com.itqa.group48.api.ApiClientHelper.ApiResult;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Self-seeding and self-cleaning fixture helper for Module 4 Inventory and Sales tests.
 * Uses quiet API calls so ScenarioContext's lastResponse/lastJson remain untouched for test assertions.
 */
public class SalesFixtureHelper {

    public static final ZoneId COLOMBO_ZONE = ZoneId.of("Asia/Colombo");
    private static final String ADMIN_TOKEN_KEY = "_m4FixtureAdminToken";
    private static final String CLIENT_TOKEN_KEY = "_m4FixtureClientToken";
    private static final String SUB_CATEGORY_ID_KEY = "_m4FixtureSubCategoryId";

    private final ScenarioContext context;
    private final ApiClientHelper api;

    public SalesFixtureHelper(ScenarioContext context, ApiClientHelper api) {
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

    public String getClientToken() {
        String cached = context.get(CLIENT_TOKEN_KEY);
        if (cached != null && !cached.isBlank()) {
            return cached;
        }
        String token = api.loginClient(TestConfig.clientUser(), TestConfig.clientPass());
        context.put(CLIENT_TOKEN_KEY, token);
        return token;
    }

    public LocalDate todayColombo() {
        return LocalDate.now(COLOMBO_ZONE);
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
     * Registers a cleanup callback on ScenarioContext to delete a test sale after the scenario.
     */
    public void registerSaleCleanup(int saleId) {
        if (saleId > 0) {
            context.addCleanup(() -> deleteSaleQuietly(saleId));
        }
    }

    /**
     * Deletes a sale quietly without failing if it was already deleted during the scenario.
     */
    public void deleteSaleQuietly(int saleId) {
        api.sendQuiet("DELETE", "/api/admin/sales/" + saleId, null, getAdminToken());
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

    /**
     * Creates an Admin sale via API and returns the created sale data JSON node.
     */
    public JsonNode createAdminSale(int plantId, int quantity) {
        ApiResult res = api.sendQuiet("POST", "/api/admin/sales",
                Map.of("plantId", plantId, "quantity", quantity), getAdminToken());
        if (res.status() != 201 || res.json() == null) {
            throw new IllegalStateException("Failed to create admin sale: HTTP " + res.status() + " " + res.text());
        }
        return res.json().path("data");
    }

    /**
     * Creates a Client purchase as the default client ("user") via API and returns the created purchase data JSON node.
     */
    public JsonNode createClientPurchase(int plantId, int quantity) {
        ApiResult res = api.sendQuiet("POST", "/api/client/purchases",
                Map.of("plantId", plantId, "quantity", quantity), getClientToken());
        if (res.status() != 201 || res.json() == null) {
            throw new IllegalStateException("Failed to create client purchase: HTTP " + res.status() + " " + res.text());
        }
        return res.json().path("data");
    }

    /**
     * Ensures at least one Admin sale and one Client purchase by default client ("user") exist,
     * restoring Snake Plant stock immediately after seeding.
     */
    public void ensureAdminAndClientSalesExist() {
        String adminToken = getAdminToken();
        ApiResult salesRes = api.sendQuiet("GET", "/api/admin/sales?size=20", null, adminToken);
        if (salesRes.status() != 200 || salesRes.json() == null) {
            throw new IllegalStateException("Failed to query sales: HTTP " + salesRes.status() + " " + salesRes.text());
        }

        boolean hasAdmin = false;
        boolean hasClientUser = false;
        for (JsonNode sale : extractContentArray(salesRes.json().path("data"))) {
            String type = sale.path("customerType").asText("");
            String customer = sale.path("customer").asText("");
            if ("ADMIN".equalsIgnoreCase(type) || "Admin".equals(customer)) {
                hasAdmin = true;
            }
            if ("CLIENT".equalsIgnoreCase(type) && TestConfig.clientUser().equals(customer)) {
                hasClientUser = true;
            }
        }

        if (!hasAdmin || !hasClientUser) {
            int snakeId = ensurePlant("Snake Plant", 12.50, 10);
            if (!hasAdmin) {
                createAdminSale(snakeId, 1);
            }
            if (!hasClientUser) {
                createClientPurchase(snakeId, 1);
            }
            ensurePlant("Snake Plant", 12.50, 10);
        }
    }

    /**
     * Checks whether a given sale ID still exists in the Admin sales API.
     */
    public boolean saleExists(int saleId) {
        ApiResult res = api.sendQuiet("GET", "/api/admin/sales?size=100", null, getAdminToken());
        if (res.status() != 200 || res.json() == null) {
            throw new IllegalStateException("Failed to query sales: " + res.text());
        }
        for (JsonNode sale : extractContentArray(res.json().path("data"))) {
            if (sale.path("id").asInt() == saleId) {
                return true;
            }
        }
        return false;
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
}
