package com.itqa.group48.steps.m3_plants;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.ApiClientHelper;
import com.itqa.group48.api.ApiClientHelper.ApiResult;
import com.itqa.group48.api.m3_plants.PlantFixtureHelper;
import com.itqa.group48.api.m3_plants.PlantFixtureHelper.TempSoldPlant;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 3 Admin Plant Management API scenarios (TC-PLANT-API-01 to TC-PLANT-API-15 plus 01B).
 */
public class PlantApiSteps {

    private static final String ADMIN_TOKEN_KEY = "m3AdminToken";
    private static final String CLIENT_TOKEN_KEY = "m3ClientToken";
    private static final String SUB_CAT_ID_KEY = "m3SubCatId";
    private static final String MAIN_CAT_ID_KEY = "m3MainCatId";
    private static final String PLANT_ID_KEY = "m3PlantId";
    private static final String PLANT_NAME_KEY = "m3PlantName";
    private static final String SOLD_PLANT_KEY = "m3SoldPlant";
    private static final String PAGE_BOUNDARY_ALL_KEY = "m3BoundaryAllItem";
    private static final String PAGE_BOUNDARY_P2_KEY = "m3BoundaryPage2Item";

    private final ScenarioContext context;
    private final ApiClientHelper api;
    private final PlantFixtureHelper fixture;

    public PlantApiSteps(ScenarioContext context, ApiClientHelper api, PlantFixtureHelper fixture) {
        this.context = context;
        this.api = api;
        this.fixture = fixture;
    }

    @Given("an Admin bearer token is obtained for the plant admin module")
    public void obtainAdminToken() {
        context.put(ADMIN_TOKEN_KEY, api.loginAdmin());
    }

    @Given("a Client bearer token is obtained for the plant admin module")
    public void obtainClientToken() {
        context.put(CLIENT_TOKEN_KEY, api.loginClient(TestConfig.clientUser(), TestConfig.clientPass()));
    }

    @And("at least {int} plants exist in the plant admin module")
    public void ensureMinimumPlants(int minCount) {
        fixture.ensureMinimumPlants(minCount);
    }

    @And("at least {int} plants exist including stock levels {int}, {int}, and {int} in the plant admin module")
    public void ensureMinPlantsWithStockBoundaries(int minCount, int s0, int s4, int s5) {
        fixture.ensurePlantWithRestore("Zero Fern", "Leafy", "Indoor", 12.50, s0);
        fixture.ensurePlantWithRestore("Aloe Vera", "Cactus", "Indoor", 11.00, s4);
        fixture.ensurePlantWithRestore("Mint Herb", "Herbs", "Garden", 10.00, s5);
        fixture.ensureMinimumPlants(minCount);
    }

    @And("main category {string} has multiple sub-categories with plants and {string} also has plants in the plant admin module")
    public void ensureIndoorAndOutdoorPlants(String primaryMain, String secondaryMain) {
        fixture.ensureMainCategory(primaryMain);
        fixture.ensureMainCategory(secondaryMain);
        fixture.ensureIndoorAndOutdoorPlants();
    }

    @And("plant {string} is ensured with price {double} and quantity {int} in the plant admin module")
    public void ensurePlantWithRestore(String name, double price, int qty) {
        int id = fixture.ensurePlantWithRestore(name, "Cactus", "Indoor", price, qty);
        context.put(PLANT_ID_KEY, id);
        context.put(PLANT_NAME_KEY, name);
    }

    @And("a valid sub-category exists in the plant admin module")
    public void ensureValidSubCategory() {
        context.put(SUB_CAT_ID_KEY, fixture.ensureAnySubCategory());
    }

    @And("main category {string} exists in the plant admin module")
    public void ensureMainCategory(String mainName) {
        context.put(MAIN_CAT_ID_KEY, fixture.ensureMainCategory(mainName));
    }

    @And("a temporary plant exists with price {double} and quantity {int} in the plant admin module")
    public void createTemporaryPlant(double price, int qty) {
        int subCatId = fixture.ensureAnySubCategory();
        String name = fixture.uniquePlantName("TmpPlt");
        int plantId = fixture.createTempPlant(name, subCatId, price, qty, true);
        context.put(SUB_CAT_ID_KEY, subCatId);
        context.put(PLANT_ID_KEY, plantId);
        context.put(PLANT_NAME_KEY, name);
    }

    @And("a temporary plant with a temporary sales record exists in the plant admin module")
    public void createTempPlantWithSale() {
        TempSoldPlant sold = fixture.createTempSoldPlant();
        context.put(SOLD_PLANT_KEY, sold);
    }

    @When("the Admin sends a GET request to {string} on the plant admin API")
    public void adminSendsGet(String path) {
        api.sendJson("GET", path, null, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Client sends a GET request to {string} on the plant admin API")
    public void clientSendsGet(String path) {
        api.sendJson("GET", path, null, context.get(CLIENT_TOKEN_KEY));
    }

    @When("the Admin compares the 11th plant from size 100 against the 1st plant on page 2 of the plant admin API")
    public void comparePage2BoundaryOnPlantApi() {
        String token = context.get(ADMIN_TOKEN_KEY);
        ApiResult allRes = api.sendQuiet("GET", "/api/admin/plants?size=100", null, token);
        assertEquals(200, allRes.status(), "Failed to retrieve size=100 plant list");
        JsonNode allContent = allRes.json().path("data").path("content");
        assertTrue(allContent.size() >= 11, "Need at least 11 plants to check page 2 boundary");

        ApiResult page2Res = api.sendQuiet("GET", "/api/admin/plants?page=2&size=10", null, token);
        assertEquals(200, page2Res.status(), "Failed to retrieve page=2 plant list");
        JsonNode page2Content = page2Res.json().path("data").path("content");
        assertFalse(page2Content.isEmpty(), "Page 2 content is empty");

        context.put(PAGE_BOUNDARY_ALL_KEY, allContent.get(10));
        context.put(PAGE_BOUNDARY_P2_KEY, page2Content.get(0));
    }

    @When("the Admin filters plants by main category {string} on the plant admin API")
    public void filterPlantsByMainCategory(String mainName) {
        int mainId = fixture.ensureMainCategory(mainName);
        context.put(MAIN_CAT_ID_KEY, mainId);
        api.sendJson("GET", "/api/admin/plants?categoryId=" + mainId + "&size=100",
                null, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin requests plant {string} by ID on the plant admin API")
    public void requestPlantById(String name) {
        int id = context.get(PLANT_ID_KEY);
        api.sendJson("GET", "/api/admin/plants/" + id, null, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin creates a unique temporary plant with price {double} and quantity {int} on the plant admin API")
    @When("the Admin attempts to create a temporary plant with price {double} and quantity {int} on the plant admin API")
    public void adminCreatesTempPlant(double price, int qty) {
        int subCatId = context.get(SUB_CAT_ID_KEY);
        String name = fixture.uniquePlantName("Plt");
        context.put(PLANT_NAME_KEY, name);
        api.sendJson("POST", "/api/admin/plants",
                Map.of("name", name, "categoryId", subCatId, "price", price, "quantity", qty),
                context.get(ADMIN_TOKEN_KEY));
        if (context.getLastResponse().status() == 201 && context.getLastJson() != null) {
            int createdId = context.getLastJson().path("data").path("id").asInt(0);
            if (createdId > 0) {
                context.put(PLANT_ID_KEY, createdId);
                fixture.registerPlantDelete(createdId);
            }
        }
    }

    @When("the Admin sends raw plant JSON with price {int} and decimal quantity {double} on the plant admin API")
    public void adminSendsDecimalQuantity(int price, double qty) {
        int subCatId = context.get(SUB_CAT_ID_KEY);
        String rawJson = String.format("{\"name\": \"Half Fern\", \"categoryId\": %d, \"price\": %d, \"quantity\": %s}",
                subCatId, price, qty);
        api.sendJson("POST", "/api/admin/plants", rawJson, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin sends a POST request to the plant admin API with name {string}, price {double}, and quantity {int}")
    public void adminSendsPostWithName(String name, double price, int qty) {
        int subCatId = context.get(SUB_CAT_ID_KEY);
        api.sendJson("POST", "/api/admin/plants",
                Map.of("name", name, "categoryId", subCatId, "price", price, "quantity", qty),
                context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin attempts to create a plant assigned to main category {string} on the plant admin API")
    public void adminCreatesPlantWithMainCategory(String mainName) {
        int mainId = context.get(MAIN_CAT_ID_KEY);
        String name = fixture.uniquePlantName("WrongCat");
        api.sendJson("POST", "/api/admin/plants",
                Map.of("name", name, "categoryId", mainId, "price", 5, "quantity", 5),
                context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin attempts to create a duplicate plant using uppercase name on the plant admin API")
    public void adminCreatesDuplicateUppercasePlant() {
        String existingName = context.get(PLANT_NAME_KEY);
        int subCatId = context.get(SUB_CAT_ID_KEY);
        api.sendJson("POST", "/api/admin/plants",
                Map.of("name", existingName.toUpperCase(), "categoryId", subCatId, "price", 9, "quantity", 2),
                context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin updates the temporary plant to price {double} and quantity {int} on the plant admin API")
    public void adminUpdatesTempPlant(double price, int qty) {
        int plantId = context.get(PLANT_ID_KEY);
        String name = context.get(PLANT_NAME_KEY);
        int subCatId = context.get(SUB_CAT_ID_KEY);
        api.sendJson("PUT", "/api/admin/plants/" + plantId,
                Map.of("name", name, "categoryId", subCatId, "price", price, "quantity", qty),
                context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin sends a DELETE request for the sold temporary plant on the plant admin API")
    public void adminDeletesSoldTempPlant() {
        TempSoldPlant sold = context.get(SOLD_PLANT_KEY);
        api.sendJson("DELETE", "/api/admin/plants/" + sold.plantId(), null, context.get(ADMIN_TOKEN_KEY));
    }

    @Then("the plant admin API response status should be {int}")
    public void verifyStatus(int expectedStatus) {
        assertNotNull(context.getLastResponse(), "Expected an API response");
        assertEquals(expectedStatus, context.getLastResponse().status(),
                "Unexpected HTTP status. Body: " + context.getLastResponseText());
    }

    @And("the plant admin API JSON boolean {string} should be true")
    public void verifyJsonBooleanTrue(String path) {
        assertTrue(resolvePath(context.getLastJson(), path).asBoolean(false),
                "Expected '" + path + "' to be true in: " + context.getLastResponseText());
    }

    @And("the plant admin API JSON boolean {string} should be false")
    public void verifyJsonBooleanFalse(String path) {
        JsonNode node = resolvePath(context.getLastJson(), path);
        assertFalse(node.isMissingNode(), "Missing JSON field '" + path + "'");
        assertFalse(node.asBoolean(true),
                "Expected '" + path + "' to be false in: " + context.getLastResponseText());
    }

    @And("the plant admin API JSON string {string} should equal {string}")
    public void verifyJsonString(String path, String expected) {
        assertEquals(expected, resolvePath(context.getLastJson(), path).asText(""),
                "Mismatch for JSON field '" + path + "' in: " + context.getLastResponseText());
    }

    @And("the plant admin API default page should return at most {int} plants sorted by name ascending with lowStock accurate for quantities 0, 4, and 5")
    public void verifyDefaultPlantPageAndLowStock(int pageSize) {
        JsonNode data = context.getLastJson().path("data");
        assertEquals(1, data.path("page").asInt());
        assertEquals(pageSize, data.path("size").asInt());
        JsonNode content = data.path("content");
        assertTrue(content.size() > 0 && content.size() <= pageSize, "Unexpected page 1 size: " + content.size());

        String prevName = null;
        for (JsonNode item : content) {
            assertTrue(item.hasNonNull("id"));
            assertTrue(item.hasNonNull("name"));
            assertTrue(item.hasNonNull("categoryId"));
            assertTrue(item.hasNonNull("categoryName"));
            assertTrue(item.hasNonNull("parentCategoryId"));
            assertTrue(item.hasNonNull("parentCategoryName"));
            assertTrue(item.hasNonNull("price"));
            assertTrue(item.hasNonNull("quantity"));
            assertTrue(item.has("lowStock"));
            String name = item.path("name").asText();
            if (prevName != null) {
                assertTrue(prevName.compareToIgnoreCase(name) <= 0,
                        "Plants not sorted by name ascending: " + prevName + " then " + name);
            }
            prevName = name;
        }

        ApiResult allRes = api.sendQuiet("GET", "/api/admin/plants?size=100", null, context.get(ADMIN_TOKEN_KEY));
        assertEquals(200, allRes.status());
        boolean checked0 = false;
        boolean checked4 = false;
        boolean checked5 = false;
        for (JsonNode p : allRes.json().path("data").path("content")) {
            int qty = p.path("quantity").asInt(-1);
            boolean low = p.path("lowStock").asBoolean();
            if (qty == 0) {
                assertTrue(low, "lowStock should be true for quantity 0: " + p);
                checked0 = true;
            } else if (qty == 4) {
                assertTrue(low, "lowStock should be true for quantity 4: " + p);
                checked4 = true;
            } else if (qty == 5) {
                assertFalse(low, "lowStock should be false for quantity 5: " + p);
                checked5 = true;
            }
        }
        assertTrue(checked0 && checked4 && checked5,
                "Expected boundary plants with quantities 0, 4, and 5 to verify lowStock");
    }

    @Then("the 1st plant on page 2 should match the 11th plant from the full list on the plant admin API")
    public void verifyPage2BoundaryMatchesFullList() {
        JsonNode expected = context.get(PAGE_BOUNDARY_ALL_KEY);
        JsonNode actual = context.get(PAGE_BOUNDARY_P2_KEY);
        assertEquals(expected.path("id").asInt(), actual.path("id").asInt(),
                "Page 2 skipped boundary item! Expected " + expected.path("name").asText()
                        + " (id=" + expected.path("id").asInt() + ") but got "
                        + actual.path("name").asText() + " (id=" + actual.path("id").asInt() + ")");
        assertEquals(expected.path("name").asText(), actual.path("name").asText());
    }

    @And("every plant returned on the plant admin API should belong to parent category {string}")
    public void verifyParentCategoryFilter(String expectedParent) {
        int expectedParentId = context.get(MAIN_CAT_ID_KEY);
        JsonNode content = context.getLastJson().path("data").path("content");
        assertFalse(content.isEmpty(), "Expected plants under " + expectedParent);
        for (JsonNode item : content) {
            assertEquals(expectedParentId, item.path("parentCategoryId").asInt(), "Wrong parentCategoryId: " + item);
            assertEquals(expectedParent, item.path("parentCategoryName").asText(), "Wrong parentCategoryName: " + item);
        }
    }

    @And("the plant admin API single plant payload should match {string} with price {double}, quantity {int}, and lowStock true")
    public void verifySinglePlantDetails(String name, double price, int qty) {
        JsonNode data = context.getLastJson().path("data");
        assertEquals((int) context.get(PLANT_ID_KEY), data.path("id").asInt());
        assertEquals(name, data.path("name").asText());
        assertEquals(price, data.path("price").asDouble(), 0.001);
        assertEquals(qty, data.path("quantity").asInt());
        assertTrue(data.path("lowStock").asBoolean(false));
        assertTrue(data.path("categoryId").asInt(0) > 0);
        assertFalse(data.path("categoryName").asText("").isBlank());
        assertFalse(data.path("parentCategoryName").asText("").isBlank());
    }

    @And("the created plant on the plant admin API should persist on follow-up GET with price {double}, quantity {int}, and lowStock false")
    public void verifyCreatedPlantPersists(double expectedPrice, int expectedQty) {
        int id = context.get(PLANT_ID_KEY);
        String name = context.get(PLANT_NAME_KEY);
        int subCatId = context.get(SUB_CAT_ID_KEY);
        JsonNode data = context.getLastJson().path("data");
        assertEquals(id, data.path("id").asInt());
        assertEquals(name, data.path("name").asText());
        assertEquals(subCatId, data.path("categoryId").asInt());
        assertEquals(expectedPrice, data.path("price").asDouble(), 0.001);
        assertEquals(expectedQty, data.path("quantity").asInt());
        assertFalse(data.path("lowStock").asBoolean(true));

        JsonNode fetched = fixture.getPlantByIdQuiet(id);
        assertNotNull(fetched, "Follow-up GET failed");
        assertEquals(name, fetched.path("name").asText());
    }

    @And("the created boundary plant on the plant admin API should have price {double} and lowStock true")
    public void verifyCreatedBoundaryPlant(double expectedPrice) {
        JsonNode data = context.getLastJson().path("data");
        assertEquals(expectedPrice, data.path("price").asDouble(), 0.001);
        assertTrue(data.path("lowStock").asBoolean(false));
    }

    @And("the plant admin API errors object should contain only field {string}")
    public void verifySingleErrorField(String expectedField) {
        JsonNode errors = context.getLastJson().path("errors");
        assertTrue(errors.isObject(), "Expected errors object");
        assertEquals(1, errors.size(), "Expected only 1 error field, got: " + errors);
        assertTrue(errors.has(expectedField), "Expected field '" + expectedField + "' in: " + errors);
    }

    @And("the updated plant on the plant admin API should persist on follow-up GET with price {double}, quantity {int}, and lowStock true")
    public void verifyUpdatedPlantPersists(double expectedPrice, int expectedQty) {
        int id = context.get(PLANT_ID_KEY);
        JsonNode data = context.getLastJson().path("data");
        assertEquals(expectedPrice, data.path("price").asDouble(), 0.001);
        assertEquals(expectedQty, data.path("quantity").asInt());
        assertTrue(data.path("lowStock").asBoolean(false));

        JsonNode fetched = fixture.getPlantByIdQuiet(id);
        assertNotNull(fetched, "Follow-up GET failed");
        assertEquals(expectedPrice, fetched.path("price").asDouble(), 0.001);
        assertEquals(expectedQty, fetched.path("quantity").asInt());
        assertTrue(fetched.path("lowStock").asBoolean(false));
    }

    @And("the sold temporary plant should still exist on follow-up GET on the plant admin API")
    public void verifySoldPlantRetained() {
        TempSoldPlant sold = context.get(SOLD_PLANT_KEY);
        JsonNode fetched = fixture.getPlantByIdQuiet(sold.plantId());
        assertNotNull(fetched, "Sold plant should still exist");
        assertEquals(sold.plantName(), fetched.path("name").asText());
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
