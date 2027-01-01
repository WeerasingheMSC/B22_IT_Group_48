package com.itqa.group48.steps.m2_reg_catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.ApiClientHelper;
import com.itqa.group48.api.ApiClientHelper.ApiResult;
import com.itqa.group48.api.m2_reg_catalog.CatalogFixtureHelper;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 2 API scenarios (Registration, Category Lookup & Client Catalog).
 */
public class RegCatalogApiSteps {

    private static final AtomicInteger UNIQUE_SEQ = new AtomicInteger(100);

    private static final String ADMIN_TOKEN_KEY = "m2AdminToken";
    private static final String REG_USERNAME_KEY = "m2RegisteredUsername";
    private static final String REG_PASSWORD_KEY = "m2RegisteredPassword";
    private static final String MAIN_CAT_IDS_KEY = "m2AllMainCategoryIds";
    private static final String EXCLUDED_CAT_ID_KEY = "m2ExcludedCategoryId";
    private static final String SNAKE_PLANT_ID_KEY = "m2SnakePlantId";
    private static final String INDOOR_CAT_ID_KEY = "m2IndoorCategoryId";
    private static final String EXISTING_EMAIL_KEY = "m2ExistingEmail";

    private final ScenarioContext context;
    private final ApiClientHelper api;
    private final CatalogFixtureHelper fixture;

    public RegCatalogApiSteps(ScenarioContext context, ApiClientHelper api, CatalogFixtureHelper fixture) {
        this.context = context;
        this.api = api;
        this.fixture = fixture;
    }

    @Given("an Admin bearer token is obtained for the M2 catalog module")
    public void obtainAdminTokenForM2() {
        context.put(ADMIN_TOKEN_KEY, fixture.getAdminToken());
    }

    @Given("the M2 catalog module ensures main and sub-category hierarchy exists")
    public void ensureCategoryHierarchyForM2() {
        fixture.ensureCatalogCategoryTree();
        context.put(INDOOR_CAT_ID_KEY, fixture.ensureMainCategory("Indoor"));
    }

    @Given("the M2 catalog module ensures at least {int} plants exist across categories")
    public void ensureMinimumCatalogPlantsForM2(int minCount) {
        fixture.ensureMinimumCatalogPlants(minCount);
        context.put(INDOOR_CAT_ID_KEY, fixture.ensureMainCategory("Indoor"));
    }

    @Given("the M2 catalog module ensures plant {string} under {string} > {string} with price {double} and stock {int}")
    public void ensurePlantWithRestoreForM2(String name, String mainCat, String subCat, double price, int stock) {
        int id = fixture.ensurePlant(name, price, stock, mainCat, subCat);
        fixture.registerPlantRestore(name, price, stock, mainCat, subCat);
        if ("Snake Plant".equalsIgnoreCase(name)) {
            context.put(SNAKE_PLANT_ID_KEY, id);
        }
    }

    @Given("the M2 catalog module ensures an existing client account with email {string}")
    public void ensureExistingClientAccountForM2(String email) {
        String username = "m2_seed_usr";
        fixture.ensureRegisteredAccount(username, email, "Seed Client", "Secret@123");
        context.put(EXISTING_EMAIL_KEY, email);
    }

    @When("a guest sends a valid registration API request with unique credentials")
    public void guestRegistersUniqueClientViaApi() {
        String suffix = uniqueSuffix();
        String username = "nim_" + suffix;
        String email = "nimal." + suffix + "@example.com";
        String password = "Secret@123";

        context.put(REG_USERNAME_KEY, username);
        context.put(REG_PASSWORD_KEY, password);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "Nimal Silva");
        body.put("email", email);
        body.put("username", username);
        body.put("password", password);
        body.put("confirmPassword", password);

        api.sendJson("POST", "/api/client/public/auth/register", body, null);
    }

    @When("the newly registered client attempts to authenticate via the client login API")
    public void newlyRegisteredClientLogsInViaApi() {
        String username = context.get(REG_USERNAME_KEY);
        String password = context.get(REG_PASSWORD_KEY);
        api.sendJson("POST", "/api/client/public/auth/login",
                Map.of("username", username, "password", password), null);
    }

    @When("a guest sends a registration API request with unique credentials and extra role {string}")
    public void guestRegistersWithElevatedRoleViaApi(String role) {
        String suffix = uniqueSuffix();
        String username = "evl_" + suffix;
        String email = "evil." + suffix + "@example.com";
        context.put(REG_USERNAME_KEY, username);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "Evil User");
        body.put("email", email);
        body.put("username", username);
        body.put("password", "Secret@123");
        body.put("confirmPassword", "Secret@123");
        body.put("role", role);

        api.sendJson("POST", "/api/client/public/auth/register", body, null);
    }

    @When("a guest sends a registration API request with email {string} and username {string}")
    public void guestRegistersWithEmailAndUsernameViaApi(String email, String username) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "Kamal Perera");
        body.put("email", email);
        body.put("username", username);
        body.put("password", "Secret@123");
        body.put("confirmPassword", "Secret@123");

        api.sendJson("POST", "/api/client/public/auth/register", body, null);
    }

    @When("a guest sends a registration API request with duplicate username {string} and a unique email")
    public void guestRegistersWithDuplicateUsernameViaApi(String username) {
        String suffix = uniqueSuffix();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "Another User");
        body.put("email", "dupuser." + suffix + "@example.com");
        body.put("username", username);
        body.put("password", "Secret@123");
        body.put("confirmPassword", "Secret@123");

        api.sendJson("POST", "/api/client/public/auth/register", body, null);
    }

    @When("a guest sends a registration API request with a unique username and uppercase existing email")
    public void guestRegistersWithUppercaseExistingEmailViaApi() {
        String suffix = uniqueSuffix();
        String existingEmail = context.get(EXISTING_EMAIL_KEY);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "Nimal Two");
        body.put("email", existingEmail.toUpperCase());
        body.put("username", "n2_" + suffix);
        body.put("password", "Secret@123");
        body.put("confirmPassword", "Secret@123");

        api.sendJson("POST", "/api/client/public/auth/register", body, null);
    }

    @When("a guest sends a GET request to the public plant details API for {string}")
    public void guestGetsPublicPlantDetailsByName(String plantName) {
        int id = "Snake Plant".equalsIgnoreCase(plantName) && context.get(SNAKE_PLANT_ID_KEY) != null
                ? context.<Integer>get(SNAKE_PLANT_ID_KEY)
                : fixture.findPlantIdByName(plantName);
        api.sendJson("GET", "/api/client/public/plants/" + id, null, null);
    }

    @When("a guest sends a GET request to the public plant details API for ID {int}")
    public void guestGetsPublicPlantDetailsById(int plantId) {
        api.sendJson("GET", "/api/client/public/plants/" + plantId, null, null);
    }

    @When("the Admin queries main categories and then excludes {string} in the M2 catalog module")
    public void adminQueriesMainCategoriesAndExcludes(String excludeName) {
        String adminToken = context.get(ADMIN_TOKEN_KEY);
        ApiResult allRes = api.sendQuiet("GET", "/api/admin/categories/main", null, adminToken);
        assertEquals(200, allRes.status(), "Failed to fetch all main categories: " + allRes.text());
        assertTrue(allRes.json().path("success").asBoolean(false));

        List<Integer> allIds = new ArrayList<>();
        List<String> allNames = new ArrayList<>();
        Integer excludeId = null;
        for (JsonNode cat : allRes.json().path("data")) {
            assertTrue(cat.path("parentId").isNull(), "Main category lookup returned a sub-category: " + cat);
            int id = cat.path("id").asInt();
            String name = cat.path("name").asText("");
            allIds.add(id);
            allNames.add(name);
            if (excludeName.equalsIgnoreCase(name)) {
                excludeId = id;
            }
        }
        for (int i = 1; i < allNames.size(); i++) {
            assertTrue(allNames.get(i - 1).compareToIgnoreCase(allNames.get(i)) <= 0,
                    "Main categories not sorted ascending: " + allNames);
        }
        assertNotNull(excludeId, "Could not find main category to exclude: " + excludeName);

        context.put(MAIN_CAT_IDS_KEY, allIds);
        context.put(EXCLUDED_CAT_ID_KEY, excludeId);

        api.sendJson("GET", "/api/admin/categories/main?excludeId=" + excludeId, null, adminToken);
    }

    @When("the Admin sends a GET request to the Admin sub-category lookup API")
    public void adminGetsSubCategories() {
        String adminToken = context.get(ADMIN_TOKEN_KEY);
        api.sendJson("GET", "/api/admin/categories/sub", null, adminToken);
    }

    @When("an unauthenticated guest sends a GET request to the Admin sub-category lookup API")
    public void guestGetsAdminSubCategories() {
        api.sendJson("GET", "/api/admin/categories/sub", null, null);
    }

    @When("a guest sends a GET request to the public catalog categories API")
    public void guestGetsPublicCategories() {
        api.sendJson("GET", "/api/client/public/categories", null, null);
    }

    @When("a guest searches the public catalog API with search {string} and main category {string}")
    public void guestSearchesPublicPlantsWithMainCategory(String searchTerm, String mainCategoryName) {
        int catId = fixture.ensureMainCategory(mainCategoryName);
        String encoded = URLEncoder.encode(searchTerm, StandardCharsets.UTF_8);
        api.sendJson("GET", "/api/client/public/plants?search=" + encoded + "&categoryId=" + catId, null, null);
    }

    @When("a guest queries the public catalog API sorted by price descending with invalid token {string}")
    public void guestQueriesPublicCatalogWithInvalidToken(String invalidToken) {
        api.sendJson("GET", "/api/client/public/plants?sortBy=price&sortDir=desc", null, invalidToken);
    }

    @Then("the M2 API response status should be {int}")
    public void verifyM2ApiStatus(int expectedStatus) {
        assertNotNull(context.getLastResponse(), "Expected an API response");
        assertEquals(expectedStatus, context.getLastResponse().status(),
                "Unexpected HTTP status. Body: " + context.getLastResponseText());
    }

    @And("the M2 API JSON boolean field {string} should be true")
    public void verifyM2JsonBooleanTrue(String field) {
        assertTrue(resolvePath(context.getLastJson(), field).asBoolean(false),
                "Expected '" + field + "' to be true in: " + context.getLastResponseText());
    }

    @And("the M2 API JSON boolean field {string} should be false")
    public void verifyM2JsonBooleanFalse(String field) {
        JsonNode node = resolvePath(context.getLastJson(), field);
        assertFalse(node.isMissingNode(), "Missing JSON field '" + field + "' in: " + context.getLastResponseText());
        assertFalse(node.asBoolean(true),
                "Expected '" + field + "' to be false in: " + context.getLastResponseText());
    }

    @And("the M2 API JSON string field {string} should equal {string}")
    public void verifyM2JsonStringField(String dotPath, String expected) {
        assertEquals(expected, resolvePath(context.getLastJson(), dotPath).asText(""),
                "Mismatch for JSON field '" + dotPath + "' in: " + context.getLastResponseText());
    }

    @And("the registration API response should confirm active CLIENT user in UTC without token or password")
    public void verifyRegistrationPayload() {
        JsonNode data = context.getLastJson().path("data");
        String expectedUsername = context.get(REG_USERNAME_KEY);

        assertEquals("CLIENT", data.path("role").asText());
        assertEquals("ACTIVE", data.path("status").asText());
        assertEquals(expectedUsername, data.path("username").asText());

        String registeredAt = data.path("registeredAt").asText("");
        assertTrue(registeredAt.endsWith("Z"),
                "Expected registeredAt in UTC ISO 8601 ending with 'Z', got: " + registeredAt);
        Instant.parse(registeredAt);

        assertFalse(data.has("token"), "Registration response must not include token");
        assertFalse(data.has("password"), "Registration response must not include password");
        assertFalse(data.has("passwordHash"), "Registration response must not include passwordHash");
    }

    @And("the M2 login API response should include a non-blank bearer token")
    public void verifyM2LoginToken() {
        String token = context.getLastJson().path("data").path("token").asText("");
        assertFalse(token.isBlank(), "Expected non-blank login token in: " + context.getLastResponseText());
    }

    @And("the public plant details API payload should match {string} under {string}, price {double}, IN_STOCK, and hidden exact stock")
    public void verifyPublicPlantDetailsPayload(String expectedName, String expectedCategoryPrefix, double expectedPrice) {
        JsonNode data = context.getLastJson().path("data");
        assertEquals(expectedName, data.path("name").asText());
        assertTrue(data.path("categoryPath").asText("").startsWith(expectedCategoryPrefix),
                "Expected categoryPath starting with '" + expectedCategoryPrefix + "', got: "
                        + data.path("categoryPath").asText());
        assertEquals(expectedPrice, data.path("price").asDouble(), 0.001);
        assertEquals("IN_STOCK", data.path("stockStatus").asText());
        assertTrue(data.path("canBuy").asBoolean(false));
        assertTrue(!data.has("availableQuantity") || data.get("availableQuantity").isNull(),
                "Expected availableQuantity to be null or omitted for IN_STOCK plant, got: " + data);
    }

    @And("the excluded main category should be absent while remaining main categories stay sorted in the M2 catalog module")
    public void verifyExcludedMainCategories() {
        List<Integer> allIds = context.get(MAIN_CAT_IDS_KEY);
        int excludedId = context.get(EXCLUDED_CAT_ID_KEY);
        List<Integer> expectedIds = allIds.stream().filter(id -> id != excludedId).toList();

        List<Integer> actualIds = new ArrayList<>();
        List<String> actualNames = new ArrayList<>();
        for (JsonNode cat : context.getLastJson().path("data")) {
            assertTrue(cat.path("parentId").isNull(), "Unexpected sub-category in main category list: " + cat);
            actualIds.add(cat.path("id").asInt());
            actualNames.add(cat.path("name").asText());
        }
        assertFalse(actualIds.contains(excludedId), "Excluded category ID " + excludedId + " was still returned");
        assertEquals(expectedIds, actualIds, "Filtered main categories did not preserve expected order/items");
        for (int i = 1; i < actualNames.size(); i++) {
            assertTrue(actualNames.get(i - 1).compareToIgnoreCase(actualNames.get(i)) <= 0);
        }
    }

    @And("all M2 Admin sub-categories should have parent details and be sorted by parentName then name ascending")
    public void verifyAdminSubCategoriesSorted() {
        JsonNode data = context.getLastJson().path("data");
        assertTrue(data.isArray() && data.size() >= 2, "Expected at least 2 sub-categories");

        String prevParent = null;
        String prevName = null;
        for (JsonNode cat : data) {
            assertFalse(cat.path("parentId").isNull(), "Sub-category missing parentId: " + cat);
            String parentName = cat.path("parentName").asText("");
            String name = cat.path("name").asText("");
            assertFalse(parentName.isBlank(), "Sub-category missing parentName: " + cat);
            assertFalse(name.isBlank(), "Sub-category missing name: " + cat);

            if (prevParent != null) {
                int parentCmp = prevParent.compareToIgnoreCase(parentName);
                assertTrue(parentCmp <= 0, "Sub-categories not sorted by parentName: " + prevParent + " vs " + parentName);
                if (parentCmp == 0) {
                    assertTrue(prevName.compareToIgnoreCase(name) <= 0,
                            "Sub-categories under '" + parentName + "' not sorted by name: " + prevName + " vs " + name);
                }
            }
            prevParent = parentName;
            prevName = name;
        }
    }

    @And("the public catalog categories payload should have sorted main and nested sub-categories without admin-only fields")
    public void verifyPublicNestedCategories() {
        JsonNode data = context.getLastJson().path("data");
        assertTrue(data.isArray() && !data.isEmpty(), "Expected non-empty public categories list");

        String prevMain = null;
        for (JsonNode main : data) {
            assertTrue(main.hasNonNull("id") && main.hasNonNull("name"));
            assertFalse(main.has("parentId"), "Public main category must not expose parentId");
            assertFalse(main.has("parentName"), "Public main category must not expose parentName");

            String mainName = main.path("name").asText();
            if (prevMain != null) {
                assertTrue(prevMain.compareToIgnoreCase(mainName) <= 0,
                        "Public main categories not sorted: " + prevMain + " vs " + mainName);
            }
            prevMain = mainName;

            JsonNode subs = main.path("subCategories");
            assertTrue(subs.isArray(), "Expected subCategories array on " + mainName);
            String prevSub = null;
            for (JsonNode sub : subs) {
                assertTrue(sub.hasNonNull("id") && sub.hasNonNull("name"));
                assertFalse(sub.has("parentId"), "Public sub-category must not expose parentId");
                String subName = sub.path("name").asText();
                if (prevSub != null) {
                    assertTrue(prevSub.compareToIgnoreCase(subName) <= 0,
                            "Public sub-categories under '" + mainName + "' not sorted: " + prevSub + " vs " + subName);
                }
                prevSub = subName;
            }
        }
    }

    @And("every plant returned by the catalog module search should contain {string} and start with category path {string}")
    public void verifyFilteredCatalogPlants(String nameSubstring, String expectedCategoryPrefix) {
        JsonNode content = context.getLastJson().path("data").path("content");
        assertTrue(content.isArray() && !content.isEmpty(), "Expected non-empty search results");
        for (JsonNode plant : content) {
            String name = plant.path("name").asText("");
            String categoryPath = plant.path("categoryPath").asText("");
            assertTrue(name.toLowerCase().contains(nameSubstring.toLowerCase()),
                    "Plant name '" + name + "' did not contain '" + nameSubstring + "'");
            assertTrue(categoryPath.startsWith(expectedCategoryPrefix),
                    "Plant '" + name + "' has unexpected categoryPath: " + categoryPath);
        }
    }

    @Then("the public catalog API should report accurate stock visibility for {string} at 0, {string} at 3, and {string} at 5")
    public void verifyPublicStockVisibilityRules(String zeroPlant, String threePlant, String fivePlant) {
        JsonNode zeroItem = fetchSinglePublicPlantBySearch(zeroPlant);
        assertEquals("OUT_OF_STOCK", zeroItem.path("stockStatus").asText());
        assertFalse(zeroItem.path("canBuy").asBoolean(true));
        assertTrue(!zeroItem.has("availableQuantity") || zeroItem.get("availableQuantity").isNull(),
                "Expected availableQuantity null/omitted for OUT_OF_STOCK plant: " + zeroItem);

        JsonNode threeItem = fetchSinglePublicPlantBySearch(threePlant);
        assertEquals("LOW_STOCK", threeItem.path("stockStatus").asText());
        assertEquals("Only 3 left", threeItem.path("stockLabel").asText());
        assertEquals(3, threeItem.path("availableQuantity").asInt(-1));
        assertTrue(threeItem.path("canBuy").asBoolean(false));

        JsonNode fiveItem = fetchSinglePublicPlantBySearch(fivePlant);
        assertEquals("IN_STOCK", fiveItem.path("stockStatus").asText());
        assertTrue(fiveItem.path("canBuy").asBoolean(false));
        assertTrue(!fiveItem.has("availableQuantity") || fiveItem.get("availableQuantity").isNull(),
                "Expected availableQuantity null/omitted for IN_STOCK plant: " + fiveItem);
    }

    @And("the public catalog API page size should be {int} and plants should be ordered by price descending")
    public void verifyPublicCatalogPageSizeAndPriceDesc(int expectedSize) {
        JsonNode data = context.getLastJson().path("data");
        assertEquals(expectedSize, data.path("size").asInt());
        JsonNode content = data.path("content");
        assertEquals(expectedSize, content.size(), "Expected " + expectedSize + " items on page 1");

        double prevPrice = Double.MAX_VALUE;
        for (JsonNode plant : content) {
            double price = plant.path("price").asDouble();
            assertTrue(price <= prevPrice,
                    "Plants not sorted descending by price: " + prevPrice + " followed by " + price);
            prevPrice = price;
        }
    }

    private JsonNode fetchSinglePublicPlantBySearch(String plantName) {
        String encoded = URLEncoder.encode(plantName, StandardCharsets.UTF_8);
        ApiResult res = api.sendQuiet("GET", "/api/client/public/plants?search=" + encoded, null, null);
        assertEquals(200, res.status(), "Failed to query public plant '" + plantName + "': " + res.text());
        assertTrue(res.json().path("success").asBoolean(false));
        for (JsonNode item : res.json().path("data").path("content")) {
            if (plantName.equalsIgnoreCase(item.path("name").asText(""))) {
                return item;
            }
        }
        throw new AssertionError("Public plant '" + plantName + "' not found in search response: " + res.text());
    }

    private String uniqueSuffix() {
        long millisTail = System.currentTimeMillis() % 10000;
        int seq = UNIQUE_SEQ.incrementAndGet() % 10;
        return String.format("%04d%d", millisTail, seq);
    }

    private static JsonNode resolvePath(JsonNode root, String dotPath) {
        assertNotNull(root, "JSON response body is null");
        JsonNode current = root;
        for (String segment : dotPath.split("\\.")) {
            current = current.path(segment);
        }
        return current;
    }
}
