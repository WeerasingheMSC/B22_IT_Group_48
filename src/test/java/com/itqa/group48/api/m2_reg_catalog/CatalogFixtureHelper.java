package com.itqa.group48.api.m2_reg_catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.ApiClientHelper;
import com.itqa.group48.api.ApiClientHelper.ApiResult;
import com.itqa.group48.context.ScenarioContext;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Self-seeding and self-cleaning fixture helper for Module 2 (Registration, Category Lookup & Client Catalog).
 * Uses quiet API calls so ScenarioContext's lastResponse/lastJson remain untouched for test assertions.
 */
public class CatalogFixtureHelper {

    private static final String ADMIN_TOKEN_KEY = "_m2FixtureAdminToken";

    private final ScenarioContext context;
    private final ApiClientHelper api;

    public CatalogFixtureHelper(ScenarioContext context, ApiClientHelper api) {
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
     * Ensures a main category exists and returns its ID.
     */
    public int ensureMainCategory(String name) {
        String adminToken = getAdminToken();
        ApiResult res = api.sendQuiet("GET", "/api/admin/categories/main", null, adminToken);
        if (res.status() == 200 && res.json() != null) {
            for (JsonNode cat : res.json().path("data")) {
                if (name.equalsIgnoreCase(cat.path("name").asText(""))) {
                    return cat.path("id").asInt();
                }
            }
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("parentId", null);
        ApiResult createRes = api.sendQuiet("POST", "/api/admin/categories", body, adminToken);
        if (createRes.status() == 201 && createRes.json() != null) {
            return createRes.json().path("data").path("id").asInt();
        }
        throw new IllegalStateException("Failed to ensure main category '" + name + "': " + createRes.text());
    }

    /**
     * Ensures a sub-category under the given main category exists and returns its ID.
     */
    public int ensureSubCategory(String mainName, String subName) {
        int mainId = ensureMainCategory(mainName);
        String adminToken = getAdminToken();
        ApiResult res = api.sendQuiet("GET", "/api/admin/categories/sub", null, adminToken);
        if (res.status() == 200 && res.json() != null) {
            for (JsonNode cat : res.json().path("data")) {
                if (cat.path("parentId").asInt(-1) == mainId
                        && subName.equalsIgnoreCase(cat.path("name").asText(""))) {
                    return cat.path("id").asInt();
                }
            }
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", subName);
        body.put("parentId", mainId);
        ApiResult createRes = api.sendQuiet("POST", "/api/admin/categories", body, adminToken);
        if (createRes.status() == 201 && createRes.json() != null) {
            return createRes.json().path("data").path("id").asInt();
        }
        throw new IllegalStateException("Failed to ensure sub-category '" + mainName + " > " + subName + "': "
                + createRes.text());
    }

    /**
     * Ensures standard Indoor, Outdoor, and Garden category hierarchies exist.
     */
    public void ensureCatalogCategoryTree() {
        ensureSubCategory("Indoor", "Leafy");
        ensureSubCategory("Indoor", "Cactus");
        ensureSubCategory("Outdoor", "Flowers");
        ensureSubCategory("Garden", "Herbs");
    }

    /**
     * Ensures a plant exists under the specified main/sub-category with exact price and quantity, returning its ID.
     */
    public int ensurePlant(String name, double price, int quantity, String mainCategory, String subCategory) {
        String adminToken = getAdminToken();
        int targetSubCatId = ensureSubCategory(mainCategory, subCategory);
        JsonNode found = findPlantByName(name, adminToken);

        if (found != null) {
            int id = found.path("id").asInt();
            String existingName = found.path("name").asText(name);
            int categoryId = found.path("categoryId").asInt(0);
            String existingParent = found.path("parentCategoryName").asText("");
            if (categoryId <= 0 || (!mainCategory.isBlank() && !mainCategory.equalsIgnoreCase(existingParent))) {
                categoryId = targetSubCatId;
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

        Map<String, Object> createBody = Map.of(
                "name", name,
                "categoryId", targetSubCatId,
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
    public void registerPlantRestore(String name, double defaultPrice, int defaultQuantity,
                                     String mainCategory, String subCategory) {
        context.addCleanup(() -> ensurePlant(name, defaultPrice, defaultQuantity, mainCategory, subCategory));
    }

    /**
     * Ensures standard catalog fixtures and at least minCount total plants across Indoor and Outdoor categories.
     */
    public void ensureMinimumCatalogPlants(int minCount) {
        ensureCatalogCategoryTree();
        ensurePlant("Snake Plant", 12.50, 10, "Indoor", "Leafy");
        registerPlantRestore("Snake Plant", 12.50, 10, "Indoor", "Leafy");
        ensurePlant("Zero Fern", 12.50, 0, "Indoor", "Leafy");
        registerPlantRestore("Zero Fern", 12.50, 0, "Indoor", "Leafy");
        ensurePlant("Badge One", 15.00, 1, "Indoor", "Leafy");
        registerPlantRestore("Badge One", 15.00, 1, "Indoor", "Leafy");
        ensurePlant("Aloe Vera", 11.00, 4, "Indoor", "Cactus");
        registerPlantRestore("Aloe Vera", 11.00, 4, "Indoor", "Cactus");
        ensurePlant("Mint Herb", 10.00, 5, "Garden", "Herbs");
        registerPlantRestore("Mint Herb", 10.00, 5, "Garden", "Herbs");
        ensurePlant("Rose Red", 1250.00, 3, "Outdoor", "Flowers");
        registerPlantRestore("Rose Red", 1250.00, 3, "Outdoor", "Flowers");

        ApiResult publicRes = api.sendQuiet("GET", "/api/client/public/plants?size=1", null, null);
        if (publicRes.status() != 200 || publicRes.json() == null) {
            throw new IllegalStateException("Failed to count public catalog plants: " + publicRes.text());
        }
        int total = publicRes.json().path("data").path("totalElements").asInt(0);
        int seedIdx = 1;
        while (total < minCount && seedIdx <= 30) {
            String seedName = "Catalog Seed " + seedIdx;
            String main = (seedIdx % 2 == 0) ? "Outdoor" : "Indoor";
            String sub = (seedIdx % 2 == 0) ? "Flowers" : "Leafy";
            if (findPlantByName(seedName, getAdminToken()) == null) {
                ensurePlant(seedName, 10.00 + seedIdx, 8, main, sub);
                total++;
            }
            seedIdx++;
        }
    }

    /**
     * Ensures a client account with the given username and email exists in the system (accepts 201 or 409).
     */
    public void ensureRegisteredAccount(String username, String email, String fullName, String password) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", fullName);
        body.put("email", email);
        body.put("username", username);
        body.put("password", password);
        body.put("confirmPassword", password);
        ApiResult res = api.sendQuiet("POST", "/api/client/public/auth/register", body, null);
        if (res.status() != 201 && res.status() != 409) {
            throw new IllegalStateException("Failed to ensure account '" + username + "': HTTP "
                    + res.status() + " " + res.text());
        }
    }

    /**
     * Finds a plant ID by name using the Admin plants API.
     */
    public int findPlantIdByName(String name) {
        JsonNode found = findPlantByName(name, getAdminToken());
        if (found == null) {
            throw new IllegalStateException("Plant not found: " + name);
        }
        return found.path("id").asInt();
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
