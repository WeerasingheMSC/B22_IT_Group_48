package com.itqa.group48.steps.m6_purchasing;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.ApiClientHelper;
import com.itqa.group48.api.ApiClientHelper.ApiResult;
import com.itqa.group48.api.m6_purchasing.PurchasingFixtureHelper;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.Instant;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 6 API scenarios (TC-PURCH-API-01 to TC-PURCH-API-15).
 */
public class PurchasingApiSteps {

    private static final String CLIENT_TOKEN_KEY = "clientToken";
    private static final String ADMIN_TOKEN_KEY = "adminToken";
    private static final String PEER_TOKEN_KEY = "peerToken";
    private static final String PLANT_IDS_KEY = "plantIds";
    private static final String USER_PURCHASE_ID_KEY = "userPurchaseId";
    private static final String PEER_PURCHASE_ID_KEY = "peerPurchaseId";

    private final ScenarioContext context;
    private final ApiClientHelper api;
    private final PurchasingFixtureHelper fixture;

    public PurchasingApiSteps(ScenarioContext context, ApiClientHelper api, PurchasingFixtureHelper fixture) {
        this.context = context;
        this.api = api;
        this.fixture = fixture;
    }

    @Given("a Client bearer token is obtained for the default client")
    public void obtainDefaultClientToken() {
        String token = api.loginClient(TestConfig.clientUser(), TestConfig.clientPass());
        context.put(CLIENT_TOKEN_KEY, token);
    }

    @Given("an Admin bearer token is obtained")
    public void obtainAdminToken() {
        String token = api.loginAdmin();
        context.put(ADMIN_TOKEN_KEY, token);
    }

    @And("plant {string} is ensured with price {double} and stock {int}")
    public void ensurePlant(String name, double price, int stock) {
        int id = fixture.ensurePlant(name, price, stock);
        storePlantId(name, id);
    }

    @And("plant {string} is ensured with price {double} and stock {int} and registered for restore")
    public void ensurePlantAndRegisterRestore(String name, double price, int stock) {
        int id = fixture.ensurePlant(name, price, stock);
        storePlantId(name, id);
        if ("Rose Red".equalsIgnoreCase(name)) {
            fixture.registerPlantRestore(name, 1250.00, 3);
        } else {
            fixture.registerPlantRestore(name, 12.50, 10);
        }
    }

    @And("a peer Client {string} with email {string} is registered and logged in")
    public void ensurePeerClientLoggedIn(String username, String email) {
        fixture.ensureUiRegisteredClient(username, email, TestConfig.clientPass());
        String peerToken = api.loginClient(username, TestConfig.clientPass());
        context.put(PEER_TOKEN_KEY, peerToken);
    }

    @And("the default client purchases quantity {int} of {string} and peer {string} purchases quantity {int} of {string}")
    public void createPurchasesForBothClients(int userQty, String userPlant, String peerUsername, int peerQty, String peerPlant) {
        String clientToken = context.get(CLIENT_TOKEN_KEY);
        String peerToken = context.get(PEER_TOKEN_KEY);
        int userPlantId = getPlantId(userPlant);
        int peerPlantId = getPlantId(peerPlant);

        int userPurchaseId = fixture.createClientPurchase(clientToken, userPlantId, userQty);
        int peerPurchaseId = fixture.createClientPurchase(peerToken, peerPlantId, peerQty);

        context.put(USER_PURCHASE_ID_KEY, userPurchaseId);
        context.put(PEER_PURCHASE_ID_KEY, peerPurchaseId);
    }

    @And("the default client has at least {int} purchase records for {string}")
    public void ensureMinimumPurchases(int minCount, String plantName) {
        int plantId = getPlantId(plantName);
        fixture.ensureMinimumPurchasesForUser(minCount, plantId);
    }

    @When("the Client sends a GET request to the buy-info endpoint for {string}")
    public void clientGetsBuyInfoForPlant(String plantName) {
        String clientToken = context.get(CLIENT_TOKEN_KEY);
        int plantId = getPlantId(plantName);
        api.sendJson("GET", "/api/client/plants/" + plantId + "/buy-info", null, clientToken);
    }

    @When("the Client sends a GET request to {string}")
    public void clientSendsGet(String path) {
        String clientToken = context.get(CLIENT_TOKEN_KEY);
        api.sendJson("GET", path, null, clientToken);
    }

    @When("the Admin sends a GET request to the buy-info endpoint for {string}")
    public void adminGetsBuyInfoForPlant(String plantName) {
        String adminToken = context.get(ADMIN_TOKEN_KEY);
        int plantId = getPlantId(plantName);
        api.sendJson("GET", "/api/client/plants/" + plantId + "/buy-info", null, adminToken);
    }

    @When("the Client purchases quantity {int} of {string} via API")
    @When("the Client attempts to purchase quantity {int} of {string} via API")
    public void clientPurchasesPlant(int quantity, String plantName) {
        String clientToken = context.get(CLIENT_TOKEN_KEY);
        int plantId = getPlantId(plantName);
        api.sendJson("POST", "/api/client/purchases",
                Map.of("plantId", plantId, "quantity", quantity), clientToken);
    }

    @When("the Client sends raw purchase JSON with decimal quantity {double} for {string}")
    public void clientSendsDecimalQuantity(double decimalQty, String plantName) {
        String clientToken = context.get(CLIENT_TOKEN_KEY);
        int plantId = getPlantId(plantName);
        String rawJson = String.format("{\"plantId\": %d, \"quantity\": %s}", plantId, decimalQty);
        api.sendJson("POST", "/api/client/purchases", rawJson, clientToken);
    }

    @When("the Client sends raw purchase JSON with string plantId and string quantity {string} for {string}")
    public void clientSendsNumericStringBody(String qtyString, String plantName) {
        String clientToken = context.get(CLIENT_TOKEN_KEY);
        int plantId = getPlantId(plantName);
        String rawJson = String.format("{\"plantId\": \"%d\", \"quantity\": \"%s\"}", plantId, qtyString);
        api.sendJson("POST", "/api/client/purchases", rawJson, clientToken);
    }

    @When("the Client sends a POST purchase request for nonexistent plantId {int} and quantity {int}")
    public void clientPurchasesNonexistentPlant(int plantId, int quantity) {
        String clientToken = context.get(CLIENT_TOKEN_KEY);
        api.sendJson("POST", "/api/client/purchases",
                Map.of("plantId", plantId, "quantity", quantity), clientToken);
    }

    @When("the default client requests their purchases via GET {string}")
    public void defaultClientRequestsPurchases(String path) {
        String clientToken = context.get(CLIENT_TOKEN_KEY);
        api.sendJson("GET", path, null, clientToken);
    }

    @When("an unauthenticated guest sends a GET request to {string}")
    public void guestSendsGet(String path) {
        api.sendJson("GET", path, null, null);
    }

    @Then("the API response status should be {int}")
    public void verifyStatus(int expectedStatus) {
        assertNotNull(context.getLastResponse(), "Expected an API response");
        assertEquals(expectedStatus, context.getLastResponse().status(),
                "Unexpected HTTP status. Body: " + context.getLastResponseText());
    }

    @And("the JSON boolean field {string} should be true")
    public void verifyJsonBooleanTrue(String field) {
        assertTrue(resolvePath(context.getLastJson(), field).asBoolean(false),
                "Expected '" + field + "' to be true in: " + context.getLastResponseText());
    }

    @And("the JSON boolean field {string} should be false")
    public void verifyJsonBooleanFalse(String field) {
        JsonNode node = resolvePath(context.getLastJson(), field);
        assertFalse(node.isMissingNode(), "Missing JSON field '" + field + "' in: " + context.getLastResponseText());
        assertFalse(node.asBoolean(true),
                "Expected '" + field + "' to be false in: " + context.getLastResponseText());
    }

    @And("the JSON string field {string} should equal {string}")
    @And("the JSON field {string} should equal {string}")
    public void verifyJsonStringField(String path, String expected) {
        JsonNode node = resolvePath(context.getLastJson(), path);
        assertEquals(expected, node.asText(""),
                "Mismatch for JSON field '" + path + "' in: " + context.getLastResponseText());
    }

    @And("the buy-info payload should show plantName {string}, unitPrice {double}, availableStock {int}, and outOfStock false")
    public void verifyBuyInfoInStock(String plantName, double unitPrice, int stock) {
        JsonNode data = context.getLastJson().path("data");
        assertEquals(getPlantId(plantName), data.path("plantId").asInt());
        assertEquals(plantName, data.path("plantName").asText());
        assertEquals(unitPrice, data.path("unitPrice").asDouble(), 0.001);
        assertEquals(stock, data.path("availableStock").asInt());
        assertFalse(data.path("outOfStock").asBoolean(true));
    }

    @And("the buy-info payload should show availableStock {int} and outOfStock true")
    public void verifyBuyInfoOutOfStock(int stock) {
        JsonNode data = context.getLastJson().path("data");
        assertEquals(stock, data.path("availableStock").asInt());
        assertTrue(data.path("outOfStock").asBoolean(false));
    }

    @And("the created purchase data should match plant {string}, quantity {int}, unitPrice {double}, totalPrice {double}, and UTC purchaseDate")
    public void verifyCreatedPurchasePayload(String plantName, int quantity, double unitPrice, double totalPrice) {
        JsonNode data = context.getLastJson().path("data");
        assertEquals(getPlantId(plantName), data.path("plantId").asInt());
        assertEquals(quantity, data.path("quantity").asInt());
        assertEquals(unitPrice, data.path("unitPrice").asDouble(), 0.001);
        assertEquals(totalPrice, data.path("totalPrice").asDouble(), 0.001);

        String purchaseDate = data.path("purchaseDate").asText("");
        assertTrue(purchaseDate.endsWith("Z"),
                "Expected purchaseDate in UTC ISO 8601 format ending with 'Z', got: " + purchaseDate);
        Instant.parse(purchaseDate);
    }

    @And("the Admin sales API should include a sale for {string} with quantity {int} and customer {string}")
    public void verifyAdminSalesContainsPurchase(String plantName, int quantity, String customer) {
        String adminToken = fixture.getAdminToken();
        int expectedPlantId = getPlantId(plantName);
        ApiResult salesRes = api.sendQuiet("GET", "/api/admin/sales?size=20", null, adminToken);
        assertEquals(200, salesRes.status(), "Failed to query Admin sales: " + salesRes.text());

        JsonNode content = salesRes.json().path("data").path("content");
        boolean found = false;
        for (JsonNode sale : content) {
            if (sale.path("plantId").asInt() == expectedPlantId
                    && sale.path("quantity").asInt() == quantity
                    && customer.equals(sale.path("customer").asText(""))) {
                found = true;
                break;
            }
        }
        assertTrue(found, "Expected Admin sales to contain sale for " + plantName + " qty " + quantity
                + " customer " + customer);
    }

    @And("the buy-info endpoint for {string} should report availableStock {int}")
    public void verifyBuyInfoStock(String plantName, int expectedStock) {
        String clientToken = context.get(CLIENT_TOKEN_KEY);
        int plantId = getPlantId(plantName);
        ApiResult res = api.sendQuiet("GET", "/api/client/plants/" + plantId + "/buy-info", null, clientToken);
        assertEquals(200, res.status(), "Failed to retrieve buy-info: " + res.text());
        assertEquals(expectedStock, res.json().path("data").path("availableStock").asInt(),
                "Expected availableStock to be " + expectedStock + " for " + plantName);
    }

    @And("the over-stock error message should be {string}")
    public void verifyOverStockError(String expectedMessage) {
        JsonNode root = context.getLastJson();
        String qtyError = root.path("errors").path("quantity").asText("");
        String topMessage = root.path("message").asText("");
        assertTrue(expectedMessage.equals(qtyError) || expectedMessage.equals(topMessage),
                "Expected '" + expectedMessage + "' in errors.quantity or message, got: " + context.getLastResponseText());
    }

    @And("the JSON errors object should contain only field {string}")
    public void verifySingleErrorField(String expectedField) {
        JsonNode errors = context.getLastJson().path("errors");
        assertTrue(errors.isObject(), "Expected 'errors' JSON object in: " + context.getLastResponseText());
        assertEquals(1, errors.size(), "Expected exactly 1 error field, got: " + errors);
        assertTrue(errors.has(expectedField), "Expected error field '" + expectedField + "' in: " + errors);
    }

    @And("the default client purchases should contain their own purchase and exclude the peer purchase")
    public void verifyDefaultClientIsolation() {
        int userPurchaseId = context.get(USER_PURCHASE_ID_KEY);
        int peerPurchaseId = context.get(PEER_PURCHASE_ID_KEY);
        Set<Integer> ids = extractIds(context.getLastJson().path("data").path("content"));

        assertTrue(ids.contains(userPurchaseId), "Default client list missing own purchase ID " + userPurchaseId);
        assertFalse(ids.contains(peerPurchaseId),
                "Default client purchases leaked peer purchase ID " + peerPurchaseId);
    }

    @And("peer {string} purchases should contain the peer purchase and exclude the default client purchase")
    public void verifyPeerClientIsolation(String peerUsername) {
        String peerToken = context.get(PEER_TOKEN_KEY);
        int userPurchaseId = context.get(USER_PURCHASE_ID_KEY);
        int peerPurchaseId = context.get(PEER_PURCHASE_ID_KEY);

        ApiResult res = api.sendQuiet("GET", "/api/client/purchases?size=100", null, peerToken);
        assertEquals(200, res.status(), "Failed to fetch purchases for " + peerUsername);
        Set<Integer> ids = extractIds(res.json().path("data").path("content"));

        assertTrue(ids.contains(peerPurchaseId), "Peer list missing own purchase ID " + peerPurchaseId);
        assertFalse(ids.contains(userPurchaseId),
                "Peer client purchases leaked default client purchase ID " + userPurchaseId);
    }

    @And("the paginated purchase response should contain {int} items sorted by purchaseDate descending with UTC timestamps")
    public void verifyPaginatedSortedPurchases(int expectedCount) {
        JsonNode content = context.getLastJson().path("data").path("content");
        assertTrue(content.isArray(), "Expected data.content array");
        assertEquals(expectedCount, content.size(), "Expected " + expectedCount + " items on page 1");

        Instant previous = null;
        for (JsonNode item : content) {
            assertTrue(item.hasNonNull("id"), "Missing id");
            assertTrue(item.hasNonNull("plantId"), "Missing plantId");
            assertTrue(item.hasNonNull("plantName"), "Missing plantName");
            assertTrue(item.hasNonNull("quantity"), "Missing quantity");
            assertTrue(item.hasNonNull("unitPrice"), "Missing unitPrice");
            assertTrue(item.hasNonNull("totalPrice"), "Missing totalPrice");

            String purchaseDate = item.path("purchaseDate").asText("");
            assertTrue(purchaseDate.endsWith("Z"), "purchaseDate must be UTC ending with 'Z': " + purchaseDate);
            Instant current = Instant.parse(purchaseDate);
            if (previous != null) {
                assertFalse(current.isAfter(previous),
                        "Purchases not sorted descending by purchaseDate: " + previous + " followed by " + current);
            }
            previous = current;
        }
    }

    @And("the paginated purchase response should contain at least {int} items")
    public void verifyMinimumPageItems(int minItems) {
        JsonNode content = context.getLastJson().path("data").path("content");
        assertTrue(content.isArray(), "Expected data.content array");
        assertTrue(content.size() >= minItems,
                "Expected at least " + minItems + " items, got " + content.size());
    }

    @And("the client profile payload should match default client details in UTC without password fields")
    public void verifyClientProfilePayload() {
        JsonNode data = context.getLastJson().path("data");
        assertTrue(data.path("id").asInt(0) > 0, "Expected positive client id");
        assertEquals(TestConfig.clientUser(), data.path("username").asText());
        assertFalse(data.path("fullName").asText("").isBlank(), "Expected non-blank fullName");
        assertFalse(data.path("email").asText("").isBlank(), "Expected non-blank email");
        assertEquals("CLIENT", data.path("role").asText());
        assertEquals("ACTIVE", data.path("status").asText());

        String registeredAt = data.path("registeredAt").asText("");
        assertTrue(registeredAt.endsWith("Z"),
                "Expected registeredAt in UTC ISO 8601 format ending with 'Z', got: " + registeredAt);
        Instant.parse(registeredAt);

        assertFalse(data.has("password"), "Profile payload must not expose password");
        assertFalse(data.has("passwordHash"), "Profile payload must not expose passwordHash");
        Iterator<String> names = data.fieldNames();
        while (names.hasNext()) {
            String field = names.next().toLowerCase();
            assertFalse(field.contains("password"), "Unexpected password-related field: " + field);
        }
    }

    private void storePlantId(String name, int id) {
        Map<String, Integer> map = context.get(PLANT_IDS_KEY);
        if (map == null) {
            map = new java.util.HashMap<>();
            context.put(PLANT_IDS_KEY, map);
        }
        map.put(name, id);
    }

    private int getPlantId(String name) {
        Map<String, Integer> map = context.get(PLANT_IDS_KEY);
        if (map != null && map.containsKey(name)) {
            return map.get(name);
        }
        int id = fixture.ensurePlant(name, 12.50, 10);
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

    private static Set<Integer> extractIds(JsonNode arrayNode) {
        Set<Integer> ids = new HashSet<>();
        for (JsonNode item : arrayNode) {
            ids.add(item.path("id").asInt());
        }
        return ids;
    }
}
