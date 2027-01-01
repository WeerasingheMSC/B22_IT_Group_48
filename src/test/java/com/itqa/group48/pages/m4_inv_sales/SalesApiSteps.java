package com.itqa.group48.pages.m4_inv_sales;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.ApiClientHelper;
import com.itqa.group48.api.ApiClientHelper.ApiResult;
import com.itqa.group48.api.m4_inv_sales.SalesFixtureHelper;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 4 Inventory and Sales API scenarios (TC-SALES-API-01 to TC-SALES-API-15 + TC-SALES-API-06B).
 */
public class SalesApiSteps {

    private static final String ADMIN_TOKEN_KEY = "m4AdminToken";
    private static final String CLIENT_TOKEN_KEY = "m4ClientToken";
    private static final String PLANT_IDS_KEY = "m4PlantIds";
    private static final String CREATED_SALE_ID_KEY = "m4CreatedSaleId";
    private static final String TODAY_COLOMBO_KEY = "m4TodayColombo";

    private final ScenarioContext context;
    private final ApiClientHelper api;
    private final SalesFixtureHelper fixture;

    public SalesApiSteps(ScenarioContext context, ApiClientHelper api, SalesFixtureHelper fixture) {
        this.context = context;
        this.api = api;
        this.fixture = fixture;
    }

    @Given("an Admin bearer token is obtained for the sales module")
    public void obtainAdminTokenForSalesModule() {
        String token = api.loginAdmin();
        context.put(ADMIN_TOKEN_KEY, token);
    }

    @Given("a Client bearer token is obtained for the sales module")
    public void obtainClientTokenForSalesModule() {
        String token = api.loginClient(TestConfig.clientUser(), TestConfig.clientPass());
        context.put(CLIENT_TOKEN_KEY, token);
    }

    @And("plant {string} is ensured in the sales module with price {double} and stock {int}")
    public void ensurePlantInSalesModule(String name, double price, int stock) {
        int id = fixture.ensurePlant(name, price, stock);
        storePlantId(name, id);
    }

    @And("plant {string} is ensured in the sales module with price {double} and stock {int} and registered for restore")
    public void ensurePlantInSalesModuleWithRestore(String name, double price, int stock) {
        int id = fixture.ensurePlant(name, price, stock);
        storePlantId(name, id);
        fixture.registerPlantRestore(name, 12.50, 10);
    }

    @And("at least one Admin sale and one Client purchase exist in the sales module")
    public void ensureAdminAndClientSalesExistInSalesModule() {
        fixture.ensureAdminAndClientSalesExist();
    }

    @And("a fresh Admin sale of {string} is seeded today in Sri Lanka time via the sales API")
    public void seedFreshAdminSaleTodayInColombo(String plantName) {
        int plantId = getOrEnsurePlantId(plantName, 12.50, 10);
        fixture.registerPlantRestore(plantName, 12.50, 10);
        JsonNode sale = fixture.createAdminSale(plantId, 1);
        int saleId = sale.path("id").asInt();
        fixture.registerSaleCleanup(saleId);
        context.put(CREATED_SALE_ID_KEY, saleId);
        context.put(TODAY_COLOMBO_KEY, fixture.todayColombo());
    }

    @And("a historical Admin sale of {int} units of {string} is created at price {double} and the plant price is updated to {double} in the sales module")
    public void createHistoricalSaleAndUpdatePrice(int qty, String plantName, double initialPrice, double updatedPrice) {
        int plantId = fixture.ensurePlant(plantName, initialPrice, 10);
        storePlantId(plantName, plantId);
        fixture.registerPlantRestore(plantName, 12.50, 10);

        JsonNode sale = fixture.createAdminSale(plantId, qty);
        int saleId = sale.path("id").asInt();
        fixture.registerSaleCleanup(saleId);
        context.put(CREATED_SALE_ID_KEY, saleId);

        fixture.ensurePlant(plantName, updatedPrice, 10);
    }

    @And("an Admin sale of {int} units of {string} is created via the sales API")
    public void createAdminSaleViaSalesApi(int qty, String plantName) {
        int plantId = getOrEnsurePlantId(plantName, 12.50, 10);
        JsonNode sale = fixture.createAdminSale(plantId, qty);
        int saleId = sale.path("id").asInt();
        fixture.registerSaleCleanup(saleId);
        context.put(CREATED_SALE_ID_KEY, saleId);
    }

    @When("the Admin sends a GET request to the sales API endpoint {string}")
    public void adminSendsGetToSalesApi(String path) {
        String adminToken = context.get(ADMIN_TOKEN_KEY);
        api.sendJson("GET", path, null, adminToken);
    }

    @When("the Client sends a GET request to the sales API endpoint {string}")
    public void clientSendsGetToSalesApi(String path) {
        String clientToken = context.get(CLIENT_TOKEN_KEY);
        api.sendJson("GET", path, null, clientToken);
    }

    @When("the Admin sends a GET request to the sales API filtered for today's Sri Lanka date")
    public void adminFiltersSalesApiByTodayColombo() {
        String adminToken = context.get(ADMIN_TOKEN_KEY);
        LocalDate today = context.get(TODAY_COLOMBO_KEY);
        if (today == null) {
            today = fixture.todayColombo();
            context.put(TODAY_COLOMBO_KEY, today);
        }
        String path = "/api/admin/sales?soldFrom=" + today + "&soldTo=" + today + "&size=100";
        api.sendJson("GET", path, null, adminToken);
    }

    @When("the Admin records a sale of quantity {int} for {string} via the sales API")
    @When("the Admin attempts to record a sale of quantity {int} for {string} via the sales API")
    public void adminRecordsSaleViaSalesApi(int quantity, String plantName) {
        String adminToken = context.get(ADMIN_TOKEN_KEY);
        int plantId = getOrEnsurePlantId(plantName, 12.50, 10);
        api.sendJson("POST", "/api/admin/sales", Map.of("plantId", plantId, "quantity", quantity), adminToken);
        if (context.getLastResponse() != null && context.getLastResponse().status() == 201 && context.getLastJson() != null) {
            int saleId = context.getLastJson().path("data").path("id").asInt(0);
            fixture.registerSaleCleanup(saleId);
            context.put(CREATED_SALE_ID_KEY, saleId);
        }
    }

    @When("the Admin attempts to record a sale for nonexistent plantId {int} and quantity {int} via the sales API")
    public void adminRecordsSaleForNonexistentPlant(int plantId, int quantity) {
        String adminToken = context.get(ADMIN_TOKEN_KEY);
        api.sendJson("POST", "/api/admin/sales", Map.of("plantId", plantId, "quantity", quantity), adminToken);
    }

    @When("the Admin deletes the created sale via the sales API")
    public void adminDeletesCreatedSaleViaSalesApi() {
        String adminToken = context.get(ADMIN_TOKEN_KEY);
        int saleId = context.get(CREATED_SALE_ID_KEY);
        api.sendJson("DELETE", "/api/admin/sales/" + saleId, null, adminToken);
    }

    @When("the Admin sends a DELETE request to the sales API endpoint {string}")
    public void adminSendsDeleteToSalesApi(String path) {
        String adminToken = context.get(ADMIN_TOKEN_KEY);
        api.sendJson("DELETE", path, null, adminToken);
    }

    @Then("the sales API response status should be {int}")
    public void verifySalesApiStatus(int expectedStatus) {
        assertNotNull(context.getLastResponse(), "Expected a sales API response");
        assertEquals(expectedStatus, context.getLastResponse().status(),
                "Unexpected HTTP status. Body: " + context.getLastResponseText());
    }

    @And("the sales API JSON boolean {string} should be true")
    public void verifySalesApiBooleanTrue(String path) {
        assertTrue(resolvePath(context.getLastJson(), path).asBoolean(false),
                "Expected '" + path + "' to be true in: " + context.getLastResponseText());
    }

    @And("the sales API JSON boolean {string} should be false")
    public void verifySalesApiBooleanFalse(String path) {
        JsonNode node = resolvePath(context.getLastJson(), path);
        assertFalse(node.isMissingNode(), "Missing JSON field '" + path + "' in: " + context.getLastResponseText());
        assertFalse(node.asBoolean(true),
                "Expected '" + path + "' to be false in: " + context.getLastResponseText());
    }

    @And("the sales API JSON message should equal {string}")
    public void verifySalesApiMessage(String expectedMessage) {
        assertEquals(expectedMessage, context.getLastJson().path("message").asText(""),
                "Message mismatch in: " + context.getLastResponseText());
    }

    @And("the sales API JSON field {string} should equal {string}")
    public void verifySalesApiJsonField(String path, String expectedValue) {
        assertEquals(expectedValue, resolvePath(context.getLastJson(), path).asText(""),
                "Mismatch for JSON field '" + path + "' in: " + context.getLastResponseText());
    }

    @And("the sales API in-stock payload should be sorted by name ascending, include {string} with stock {int}, and exclude {string}")
    public void verifyInStockPlantsPayload(String includedPlant, int expectedStock, String excludedPlant) {
        JsonNode data = context.getLastJson().path("data");
        assertTrue(data.isArray() && data.size() > 0, "Expected non-empty in-stock plant array");

        String previousName = null;
        boolean foundIncluded = false;
        for (JsonNode plant : data) {
            String name = plant.path("name").asText("");
            int qty = plant.path("quantity").asInt(0);
            String label = plant.path("label").asText("");
            assertTrue(qty > 0, "In-stock plant must have quantity > 0: " + plant);
            assertFalse(excludedPlant.equalsIgnoreCase(name), "Zero-stock plant must be excluded: " + excludedPlant);
            assertEquals(name + " (Stock: " + qty + ")", label, "Label format mismatch for " + name);

            if (previousName != null) {
                assertTrue(previousName.compareToIgnoreCase(name) <= 0,
                        "Expected ascending alphabetical order, got '" + previousName + "' before '" + name + "'");
            }
            previousName = name;

            if (includedPlant.equalsIgnoreCase(name)) {
                foundIncluded = true;
                assertTrue(plant.path("id").asInt(0) > 0, "Expected positive plant id");
                assertTrue(plant.hasNonNull("price"), "Expected price field");
                assertEquals(expectedStock, qty, "Stock mismatch for " + includedPlant);
            }
        }
        assertTrue(foundIncluded, "Expected in-stock list to include " + includedPlant);
    }

    @And("the sales API list should be paginated up to {int} items sorted newest first with UTC soldDate and Admin plus Client customer labels")
    public void verifyPaginatedAdminSalesList(int maxPerPage) {
        JsonNode data = context.getLastJson().path("data");
        JsonNode content = data.path("content");
        assertTrue(content.isArray() && content.size() > 0 && content.size() <= maxPerPage,
                "Expected 1.." + maxPerPage + " sales rows, got " + content.size());

        Instant previous = null;
        boolean sawAdmin = false;
        boolean sawClient = false;
        for (JsonNode item : content) {
            String soldDate = item.path("soldDate").asText("");
            assertTrue(soldDate.endsWith("Z"), "soldDate must be UTC ending with 'Z': " + soldDate);
            Instant current = Instant.parse(soldDate);
            if (previous != null) {
                assertFalse(current.isAfter(previous),
                        "Expected descending soldDate order, found " + previous + " followed by " + current);
            }
            previous = current;

            String customer = item.path("customer").asText("");
            String customerType = item.path("customerType").asText("");
            if ("ADMIN".equalsIgnoreCase(customerType)) {
                assertEquals("Admin", customer);
                sawAdmin = true;
            } else if ("CLIENT".equalsIgnoreCase(customerType)) {
                assertFalse(customer.isBlank(), "Client customer username must not be blank");
                assertNotEquals("Admin", customer);
                sawClient = true;
            }
        }

        if (data.path("totalElements").asInt(0) <= maxPerPage) {
            assertTrue(sawAdmin && sawClient,
                    "Expected both Admin and Client customer labels in sales list: " + context.getLastResponseText());
        }
    }

    @And("every returned sales API item should match {string} case-insensitively and exclude unrelated Client rows")
    public void verifySearchMatchesCaseInsensitively(String query) {
        JsonNode content = context.getLastJson().path("data").path("content");
        assertTrue(content.isArray() && content.size() > 0, "Expected matching sales rows for search: " + query);
        String needle = query.toLowerCase();
        for (JsonNode item : content) {
            String plantName = item.path("plantName").asText("").toLowerCase();
            String customer = item.path("customer").asText("").toLowerCase();
            assertTrue(plantName.contains(needle) || customer.contains(needle),
                    "Returned item does not match '" + query + "': " + item);
        }
    }

    @And("every returned sales API item should be a Client purchase without {string}")
    public void verifyOnlyClientPurchasesReturned(String excludedCustomer) {
        JsonNode content = context.getLastJson().path("data").path("content");
        assertTrue(content.isArray() && content.size() > 0, "Expected Client sales rows");
        for (JsonNode item : content) {
            assertEquals("CLIENT", item.path("customerType").asText(""), "Expected customerType=CLIENT: " + item);
            String customer = item.path("customer").asText("");
            assertFalse(customer.isBlank(), "Expected client username in customer");
            assertNotEquals(excludedCustomer, customer, "Admin customer must be excluded");
        }
    }

    @And("all returned sales API items should fall on today's Sri Lanka date with UTC soldDate timestamps")
    public void verifySalesFallOnTodayColomboDate() {
        LocalDate expectedDate = context.get(TODAY_COLOMBO_KEY);
        int seededSaleId = context.get(CREATED_SALE_ID_KEY);
        JsonNode content = context.getLastJson().path("data").path("content");
        assertTrue(content.isArray() && content.size() > 0, "Expected sales for today in Asia/Colombo");

        boolean foundSeeded = false;
        for (JsonNode item : content) {
            String soldDate = item.path("soldDate").asText("");
            assertTrue(soldDate.endsWith("Z"), "soldDate must be UTC ending with 'Z': " + soldDate);
            LocalDate itemColomboDate = Instant.parse(soldDate)
                    .atZone(SalesFixtureHelper.COLOMBO_ZONE)
                    .toLocalDate();
            assertEquals(expectedDate, itemColomboDate,
                    "Returned sale falls outside Colombo date " + expectedDate + ": " + item);
            if (item.path("id").asInt() == seededSaleId) {
                foundSeeded = true;
            }
        }
        assertTrue(foundSeeded, "Expected freshly seeded sale ID " + seededSaleId + " for date " + expectedDate);
    }

    @And("the historical sale in the sales API response should retain unitPrice {double} and totalPrice {double}")
    public void verifyHistoricalSalePriceImmutability(double expectedUnitPrice, double expectedTotalPrice) {
        int saleId = context.get(CREATED_SALE_ID_KEY);
        JsonNode content = context.getLastJson().path("data").path("content");
        JsonNode matched = null;
        for (JsonNode item : content) {
            if (item.path("id").asInt() == saleId) {
                matched = item;
                break;
            }
        }
        assertNotNull(matched, "Expected historical sale ID " + saleId + " in response");
        assertEquals(expectedUnitPrice, matched.path("unitPrice").asDouble(), 0.001,
                "Historical unitPrice changed unexpectedly");
        assertEquals(expectedTotalPrice, matched.path("totalPrice").asDouble(), 0.001,
                "Historical totalPrice changed unexpectedly");
    }

    @And("the created sales API payload should show plant {string}, quantity {int}, customer {string}, calculated totalPrice, and UTC soldDate")
    public void verifyCreatedAdminSalePayload(String plantName, int quantity, String expectedCustomer) {
        JsonNode data = context.getLastJson().path("data");
        assertEquals(getOrEnsurePlantId(plantName, 12.50, 10), data.path("plantId").asInt());
        assertEquals(quantity, data.path("quantity").asInt());
        double unitPrice = data.path("unitPrice").asDouble();
        assertEquals(unitPrice * quantity, data.path("totalPrice").asDouble(), 0.001);
        assertEquals(expectedCustomer, data.path("customer").asText());

        String soldDate = data.path("soldDate").asText("");
        assertTrue(soldDate.endsWith("Z"), "soldDate must be UTC ending with 'Z': " + soldDate);
        Instant.parse(soldDate);
    }

    @And("the sales module stock for {string} should be {int}")
    public void verifySalesModulePlantStock(String plantName, int expectedStock) {
        int plantId = getOrEnsurePlantId(plantName, 12.50, 10);
        int actual = fixture.getAdminPlantStock(plantId);
        assertEquals(expectedStock, actual, "Unexpected stock for " + plantName);
    }

    @And("the sales API over-stock error message should be {string}")
    public void verifyOverStockError(String expectedMessage) {
        JsonNode root = context.getLastJson();
        String qtyError = root.path("errors").path("quantity").asText("");
        String topMessage = root.path("message").asText("");
        assertTrue(expectedMessage.equals(qtyError) || expectedMessage.equals(topMessage),
                "Expected '" + expectedMessage + "' in errors.quantity or message, got: " + context.getLastResponseText());
    }

    @And("the deleted sale should no longer appear in the sales API list")
    public void verifyDeletedSaleAbsentFromSalesApi() {
        int deletedSaleId = context.get(CREATED_SALE_ID_KEY);
        assertFalse(fixture.saleExists(deletedSaleId),
                "Deleted sale ID " + deletedSaleId + " still appears in GET /api/admin/sales");
    }

    private void storePlantId(String name, int id) {
        Map<String, Integer> map = context.get(PLANT_IDS_KEY);
        if (map == null) {
            map = new HashMap<>();
            context.put(PLANT_IDS_KEY, map);
        }
        map.put(name, id);
    }

    private int getOrEnsurePlantId(String name, double defaultPrice, int defaultStock) {
        Map<String, Integer> map = context.get(PLANT_IDS_KEY);
        if (map != null && map.containsKey(name)) {
            return map.get(name);
        }
        int id = fixture.ensurePlant(name, defaultPrice, defaultStock);
        storePlantId(name, id);
        return id;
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
