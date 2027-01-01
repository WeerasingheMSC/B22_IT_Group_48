package com.itqa.group48.api.m1_categories;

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
 * Self-seeding and self-cleaning fixture helper for Module 1 Admin Category tests.
 * Uses quiet API calls so ScenarioContext's lastResponse/lastJson remain untouched for test assertions.
 */
public class CategoryFixtureHelper {

    private static final String ADMIN_TOKEN_KEY = "_m1FixtureAdminToken";
    private static final AtomicInteger COUNTER = new AtomicInteger(10);

    private final ScenarioContext context;
    private final ApiClientHelper api;

    public CategoryFixtureHelper(ScenarioContext context, ApiClientHelper api) {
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
     * Generates a unique category name strictly within 3 to 10 characters (SRS 6.3.2).
     */
    public String uniqueCategoryName(String prefix) {
        String safePrefix = prefix.length() > 3 ? prefix.substring(0, 3) : prefix;
        long suffix = (System.currentTimeMillis() % 10000L) * 100L + (COUNTER.incrementAndGet() % 100);
        String name = safePrefix + suffix;
        return name.length() > 10 ? name.substring(0, 10) : name;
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
     * Ensures a category exists (main category when parentId is null, sub-category otherwise) and returns its ID.
     */
    public int ensureCategory(String name, Integer parentId) {
        String token = getAdminToken();
        JsonNode found = findCategory(name, parentId, token);
        if (found != null) {
            return found.path("id").asInt();
        }
        return createCategory(name, parentId, false);
    }

    /**
     * Creates a category and optionally registers a cleanup callback to delete it after the scenario.
     */
    public int createCategory(String name, Integer parentId, boolean registerCleanup) {
        String token = getAdminToken();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);

        ApiResult res = api.sendQuiet("POST", "/api/admin/categories", body, token);
        if (res.status() != 201 || res.json() == null) {
            throw new IllegalStateException("Failed to create category '" + name + "': HTTP "
                    + res.status() + " " + res.text());
        }
        int id = res.json().path("data").path("id").asInt();
        if (registerCleanup) {
            registerCategoryDelete(id);
        }
        return id;
    }

    /**
     * Registers cleanup deletion for a category ID.
     */
    public void registerCategoryDelete(int categoryId) {
        context.addCleanup(() -> deleteCategoryQuietly(categoryId));
    }

    /**
     * Registers cleanup deletion by category name (and optional parentId) for UI-created categories.
     */
    public void registerCategoryDeleteByName(String name, Integer parentId) {
        context.addCleanup(() -> {
            JsonNode cat = findCategory(name, parentId, getAdminToken());
            if (cat != null) {
                deleteCategoryQuietly(cat.path("id").asInt());
            }
        });
    }

    /**
     * Ensures at least minCount categories exist, creating temporary cleanable main categories if needed.
     */
    public void ensureMinimumCategories(int minCount) {
        String token = getAdminToken();
        ApiResult res = api.sendQuiet("GET", "/api/admin/categories?size=100", null, token);
        if (res.status() != 200 || res.json() == null) {
            throw new IllegalStateException("Failed to list categories: " + res.text());
        }
        int total = res.json().path("data").path("totalElements").asInt(
                res.json().path("data").path("content").size()
        );
        for (int i = total; i < minCount; i++) {
            createCategory(uniqueCategoryName("M1"), null, true);
        }
    }

    /**
     * Ensures a main category exists and has at least minChildren sub-categories.
     */
    public int ensureMainWithMinChildren(String mainName, int minChildren) {
        int mainId = ensureCategory(mainName, null);
        String token = getAdminToken();
        ApiResult res = api.sendQuiet("GET", "/api/admin/categories?parentId=" + mainId + "&size=100", null, token);
        if (res.status() != 200 || res.json() == null) {
            throw new IllegalStateException("Failed to query children for " + mainName + ": " + res.text());
        }
        int existing = res.json().path("data").path("content").size();
        for (int i = existing; i < minChildren; i++) {
            createCategory(uniqueCategoryName("Sub"), mainId, true);
        }
        return mainId;
    }

    /**
     * Finds any existing sub-category or creates a temporary one under "Indoor".
     */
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
        int indoorId = ensureCategory("Indoor", null);
        return createCategory(uniqueCategoryName("Sub"), indoorId, true);
    }

    /**
     * Creates a dedicated temporary main category with exactly 2 temporary sub-categories.
     * Cleanup runs in reverse order: sub2, sub1, then main.
     */
    public TempParentGroup createTempMainWithExactTwoSubs() {
        String mainName = uniqueCategoryName("P");
        int mainId = createCategory(mainName, null, true);
        String sub1Name = uniqueCategoryName("S1");
        int sub1Id = createCategory(sub1Name, mainId, true);
        String sub2Name = uniqueCategoryName("S2");
        int sub2Id = createCategory(sub2Name, mainId, true);
        return new TempParentGroup(mainId, mainName, sub1Id, sub2Id);
    }

    /**
     * Creates a dedicated temporary sub-category under "Indoor" with exactly 1 temporary plant.
     * Registers sub-category deletion first and plant deletion second so reverse cleanup deletes plant before category.
     */
    public TempSubWithPlant createTempSubWithExactOnePlant() {
        int indoorId = ensureCategory("Indoor", null);
        String subName = uniqueCategoryName("C");
        int subId = createCategory(subName, indoorId, true);

        String plantName = uniquePlantName("CatPlt");
        Map<String, Object> plantBody = Map.of(
                "name", plantName,
                "categoryId", subId,
                "price", 10.00,
                "quantity", 2
        );
        ApiResult plantRes = api.sendQuiet("POST", "/api/admin/plants", plantBody, getAdminToken());
        if (plantRes.status() != 201 || plantRes.json() == null) {
            throw new IllegalStateException("Failed to create temp plant under sub-category: " + plantRes.text());
        }
        int plantId = plantRes.json().path("data").path("id").asInt();
        context.addCleanup(() -> deletePlantQuietly(plantId));

        return new TempSubWithPlant(subId, subName, indoorId, plantId, plantName);
    }

    public JsonNode getCategoryByIdQuiet(int id) {
        ApiResult res = api.sendQuiet("GET", "/api/admin/categories/" + id, null, getAdminToken());
        if (res.status() != 200 || res.json() == null) {
            return null;
        }
        return res.json().path("data");
    }

    public void deleteCategoryQuietly(int id) {
        api.sendQuiet("DELETE", "/api/admin/categories/" + id, null, getAdminToken());
    }

    public void deletePlantQuietly(int plantId) {
        api.sendQuiet("DELETE", "/api/admin/plants/" + plantId, null, getAdminToken());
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

    public record TempParentGroup(int mainId, String mainName, int sub1Id, int sub2Id) {
    }

    public record TempSubWithPlant(int subId, String subName, int parentId, int plantId, String plantName) {
    }
}
