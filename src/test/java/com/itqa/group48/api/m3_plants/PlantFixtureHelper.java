package com.itqa.group48.api.m3_plants;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.ApiClientHelper;
import com.itqa.group48.api.ApiClientHelper.ApiResult;
import com.itqa.group48.context.ScenarioContext;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Self-seeding and self-cleaning fixture helper for Module 3 Admin Plant tests.
 * Uses quiet API calls so ScenarioContext's lastResponse/lastJson remain untouched for test assertions.
 */
public class PlantFixtureHelper {

    private static final String ADMIN_TOKEN_KEY = "_m3FixtureAdminToken";
    private static final AtomicInteger COUNTER = new AtomicInteger(10);

    private final ScenarioContext context;
    private final ApiClientHelper api;

    public PlantFixtureHelper(ScenarioContext context, ApiClientHelper api) {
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
     * Generates a unique plant name within 3 to 25 characters.
     */
    public String uniquePlantName(String prefix) {
        long suffix = (System.currentTimeMillis() % 100000L) * 100L + (COUNTER.incrementAndGet() % 100);
        String name = prefix + " " + suffix;
        return name.length() > 25 ? name.substring(0, 25).trim() : name;
    }

    /**
     * Generates a unique category name within 3 to 10 characters.
     */
    public String uniqueCategoryName(String prefix) {
        String safePrefix = prefix.length() > 3 ? prefix.substring(0, 3) : prefix;
        long suffix = (System.currentTimeMillis() % 10000L) * 100L + (COUNTER.incrementAndGet() % 100);
        String name = safePrefix + suffix;
        return name.length() > 10 ? name.substring(0, 10) : name;
    }

    public int ensureMainCategory(String name) {
        String token = getAdminToken();
        JsonNode found = findCategory(name, null, token);
        if (found != null) {
            return found.path("id").asInt();
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("parentId", null);
        ApiResult res = api.sendQuiet("POST", "/api/admin/categories", body, token);
        if (res.status() != 201 || res.json() == null) {
            throw new IllegalStateException("Failed to create main category '" + name + "': " + res.text());
        }
        return res.json().path("data").path("id").asInt();
    }

    public int ensureSubCategory(String subName, String mainName) {
        int mainId = ensureMainCategory(mainName);
        String token = getAdminToken();
        JsonNode found = findCategory(subName, mainId, token);
        if (found != null) {
            return found.path("id").asInt();
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", subName);
        body.put("parentId", mainId);
        ApiResult res = api.sendQuiet("POST", "/api/admin/categories", body, token);
        if (res.status() != 201 || res.json() == null) {
            throw new IllegalStateException("Failed to create sub-category '" + subName + "': " + res.text());
        }
        return res.json().path("data").path("id").asInt();
    }

    public int ensureAnySubCategory() {
        String token = getAdminToken();
        ApiResult res = api.sendQuiet("GET", "/api/admin/categories?size=100", null, token);
        if (res.status() == 200 && res.json() != null) {
            for (JsonNode cat : res.json().path("data").path("content")) {
                if (!cat.path("parentId").isNull() && cat.path("parentId").asInt(0) > 0) {
                    return cat.path("id").asInt();
                }
            }
        }
        return ensureSubCategory("Leafy", "Indoor");
    }

    /**
     * Ensures a plant exists under a given sub-category (or default Leafy) with specified price and quantity.
     * Registers a restore callback if an existing plant is updated, or delete callback if newly created and cleanable.
     */
    public int ensurePlantWithRestore(String name, String subCatName, String mainCatName, double price, int quantity) {
        String token = getAdminToken();
        JsonNode existing = findPlantByName(name, token);
        if (existing != null) {
            int id = existing.path("id").asInt();
            String prevName = existing.path("name").asText(name);
            int prevCatId = existing.path("categoryId").asInt();
            double prevPrice = existing.path("price").asDouble();
            int prevQty = existing.path("quantity").asInt();

            if (Math.abs(prevPrice - price) > 0.001 || prevQty != quantity) {
                context.addCleanup(() -> updatePlantQuietly(id, prevName, prevCatId, prevPrice, prevQty));
                updatePlantQuietly(id, prevName, prevCatId, price, quantity);
            }
            return id;
        }
        int catId = ensureSubCategory(subCatName, mainCatName);
        return createTempPlant(name, catId, price, quantity, false);
    }

    public int createTempPlant(String name, int categoryId, double price, int quantity, boolean registerCleanup) {
        String token = getAdminToken();
        Map<String, Object> body = Map.of(
                "name", name,
                "categoryId", categoryId,
                "price", price,
                "quantity", quantity
        );
        ApiResult res = api.sendQuiet("POST", "/api/admin/plants", body, token);
        if (res.status() != 201 || res.json() == null) {
            throw new IllegalStateException("Failed to create plant '" + name + "': HTTP "
                    + res.status() + " " + res.text());
        }
        int id = res.json().path("data").path("id").asInt();
        if (registerCleanup) {
            registerPlantDelete(id);
        }
        return id;
    }

    public void registerPlantDelete(int plantId) {
        context.addCleanup(() -> deletePlantQuietly(plantId));
    }

    public void registerPlantDeleteByName(String plantName) {
        context.addCleanup(() -> {
            JsonNode plant = findPlantByName(plantName, getAdminToken());
            if (plant != null) {
                deletePlantQuietly(plant.path("id").asInt());
            }
        });
    }

    /**
     * Creates a temporary plant and a temporary sale for it.
     * Registers plant deletion first and sale deletion second so reverse cleanup deletes the sale before the plant.
     */
    public TempSoldPlant createTempSoldPlant() {
        int subCatId = ensureAnySubCategory();
        String name = uniquePlantName("SoldPlt");
        int plantId = createTempPlant(name, subCatId, 15.00, 5, true);

        ApiResult saleRes = api.sendQuiet("POST", "/api/admin/sales",
                Map.of("plantId", plantId, "quantity", 1), getAdminToken());
        if (saleRes.status() != 201 || saleRes.json() == null) {
            throw new IllegalStateException("Failed to create temp sale: " + saleRes.text());
        }
        int saleId = saleRes.json().path("data").path("id").asInt();
        context.addCleanup(() -> deleteSaleQuietly(saleId));
        return new TempSoldPlant(plantId, name, saleId);
    }

    public void ensureMinimumPlants(int minCount) {
        String token = getAdminToken();
        ApiResult res = api.sendQuiet("GET", "/api/admin/plants?size=100", null, token);
        if (res.status() != 200 || res.json() == null) {
            throw new IllegalStateException("Failed to list plants: " + res.text());
        }
        int total = res.json().path("data").path("totalElements").asInt(
                res.json().path("data").path("content").size()
        );
        if (total >= minCount) {
            return;
        }
        int subCatId = ensureAnySubCategory();
        for (int i = total; i < minCount; i++) {
            createTempPlant(uniquePlantName("TmpPlt"), subCatId, 10.00 + i, i % 6, true);
        }
    }

    public void ensureIndoorAndOutdoorPlants() {
        int cactusId = ensureSubCategory("Cactus", "Indoor");
        int fernsId = ensureSubCategory("Ferns", "Indoor");
        int flowersId = ensureSubCategory("Flowers", "Outdoor");

        ensurePlantInCategoryIfEmpty(cactusId, "Aloe Vera", 11.00, 4);
        ensurePlantInCategoryIfEmpty(fernsId, uniquePlantName("InFern"), 14.00, 8);
        ensurePlantInCategoryIfEmpty(flowersId, "Rose Red", 1250.00, 3);
    }

    private void ensurePlantInCategoryIfEmpty(int categoryId, String fallbackName, double price, int qty) {
        ApiResult res = api.sendQuiet("GET", "/api/admin/plants?categoryId=" + categoryId + "&size=10",
                null, getAdminToken());
        if (res.status() == 200 && res.json() != null
                && !res.json().path("data").path("content").isEmpty()) {
            return;
        }
        JsonNode existing = findPlantByName(fallbackName, getAdminToken());
        if (existing == null) {
            boolean isStandard = "Aloe Vera".equals(fallbackName) || "Rose Red".equals(fallbackName);
            createTempPlant(fallbackName, categoryId, price, qty, !isStandard);
        }
    }

    public JsonNode getPlantByIdQuiet(int plantId) {
        ApiResult res = api.sendQuiet("GET", "/api/admin/plants/" + plantId, null, getAdminToken());
        if (res.status() != 200 || res.json() == null) {
            return null;
        }
        return res.json().path("data");
    }

    public JsonNode findPlantByNameQuiet(String name) {
        return findPlantByName(name, getAdminToken());
    }

    public void updatePlantQuietly(int id, String name, int categoryId, double price, int quantity) {
        api.sendQuiet("PUT", "/api/admin/plants/" + id,
                Map.of("name", name, "categoryId", categoryId, "price", price, "quantity", quantity),
                getAdminToken());
    }

    public void deletePlantQuietly(int plantId) {
        api.sendQuiet("DELETE", "/api/admin/plants/" + plantId, null, getAdminToken());
    }

    public void deleteSaleQuietly(int saleId) {
        api.sendQuiet("DELETE", "/api/admin/sales/" + saleId, null, getAdminToken());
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

    private JsonNode findCategory(String name, Integer parentId, String token) {
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);
        ApiResult res = api.sendQuiet("GET", "/api/admin/categories?search=" + encoded + "&size=100", null, token);
        if (res.status() == 200 && res.json() != null) {
            for (JsonNode cat : res.json().path("data").path("content")) {
                if (name.equalsIgnoreCase(cat.path("name").asText(""))) {
                    if (parentId == null) {
                        if (cat.path("parentId").isNull() || cat.path("parentId").asInt(0) == 0) {
                            return cat;
                        }
                    } else if (cat.path("parentId").asInt(0) == parentId) {
                        return cat;
                    }
                }
            }
        }
        return null;
    }

    public record TempSoldPlant(int plantId, String plantName, int saleId) {
    }
}
