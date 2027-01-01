package com.itqa.group48.steps.m5_users_dash;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.ApiClientHelper;
import com.itqa.group48.api.ApiClientHelper.ApiResult;
import com.itqa.group48.api.m5_users_dash.UsersDashFixtureHelper;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 5 User Management, Dashboard, and Health API scenarios (TC-DASH-API-01 to 15).
 */
public class UsersDashApiSteps {

    private static final String ADMIN_TOKEN_KEY = "m5AdminToken";
    private static final String CLIENT_TOKEN_KEY = "m5ClientToken";
    private static final String TARGET_USER_ID_KEY = "m5TargetUserId";
    private static final String SAVED_OLD_TOKEN_KEY = "m5SavedOldToken";

    private final ScenarioContext context;
    private final ApiClientHelper api;
    private final UsersDashFixtureHelper fixture;

    public UsersDashApiSteps(ScenarioContext context, ApiClientHelper api, UsersDashFixtureHelper fixture) {
        this.context = context;
        this.api = api;
        this.fixture = fixture;
    }

    @Given("an Admin bearer token is obtained for the user admin module")
    public void obtainAdminToken() {
        context.put(ADMIN_TOKEN_KEY, api.loginAdmin());
    }

    @Given("a Client bearer token is obtained for the user admin module")
    public void obtainClientToken() {
        context.put(CLIENT_TOKEN_KEY, api.loginClient(TestConfig.clientUser(), TestConfig.clientPass()));
    }

    @And("dedicated client {string} exists as ACTIVE in the user admin module")
    public void ensureDedicatedClientActive(String username) {
        int id = fixture.ensureClientStatus(username, UsersDashFixtureHelper.M5_CLIENT_EMAIL,
                UsersDashFixtureHelper.M5_CLIENT_PASS, "ACTIVE", false);
        context.put(TARGET_USER_ID_KEY, id);
    }

    @And("dedicated client {string} is set to ACTIVE with cleanup restore in the user admin module")
    public void ensureDedicatedClientActiveWithRestore(String username) {
        int id = fixture.ensureClientStatus(username, UsersDashFixtureHelper.M5_CLIENT_EMAIL,
                UsersDashFixtureHelper.M5_CLIENT_PASS, "ACTIVE", true);
        context.put(TARGET_USER_ID_KEY, id);
    }

    @And("dedicated client {string} is set to INACTIVE with cleanup restore in the user admin module")
    public void ensureDedicatedClientInactiveWithRestore(String username) {
        int id = fixture.ensureClientStatus(username, UsersDashFixtureHelper.M5_CLIENT_EMAIL,
                UsersDashFixtureHelper.M5_CLIENT_PASS, "INACTIVE", true);
        context.put(TARGET_USER_ID_KEY, id);
    }

    @And("dedicated client {string} is logged in with a saved pre-deactivation token in the user admin module")
    public void loginAndSavePreDeactivationToken(String username) {
        int id = fixture.ensureClientStatus(username, UsersDashFixtureHelper.M5_CLIENT_EMAIL,
                UsersDashFixtureHelper.M5_CLIENT_PASS, "ACTIVE", true);
        context.put(TARGET_USER_ID_KEY, id);
        String oldToken = api.loginClient(username, UsersDashFixtureHelper.M5_CLIENT_PASS);
        context.put(SAVED_OLD_TOKEN_KEY, oldToken);
    }

    @And("dedicated client {string} has a pre-deactivation token and is currently INACTIVE in the user admin module")
    public void saveTokenThenDeactivateClient(String username) {
        int id = fixture.ensureClientStatus(username, UsersDashFixtureHelper.M5_CLIENT_EMAIL,
                UsersDashFixtureHelper.M5_CLIENT_PASS, "ACTIVE", true);
        context.put(TARGET_USER_ID_KEY, id);
        String oldToken = api.loginClient(username, UsersDashFixtureHelper.M5_CLIENT_PASS);
        context.put(SAVED_OLD_TOKEN_KEY, oldToken);
        fixture.deactivateUserQuietly(id);
    }

    @When("the Admin sends a GET request to {string} on the user admin API")
    public void adminSendsGet(String path) {
        api.sendJson("GET", path, null, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Client sends a GET request to {string} on the user admin API")
    public void clientSendsGet(String path) {
        api.sendJson("GET", path, null, context.get(CLIENT_TOKEN_KEY));
    }

    @When("the Admin sends a PATCH request to {string} on the user admin API")
    public void adminSendsPatch(String path) {
        api.sendJson("PATCH", path, null, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin sends a PATCH deactivate request for {string} on the user admin API")
    public void adminDeactivatesTargetUser(String username) {
        int id = context.get(TARGET_USER_ID_KEY);
        api.sendJson("PATCH", "/api/admin/users/" + id + "/deactivate", null, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin sends a PATCH activate request for {string} on the user admin API")
    public void adminActivatesTargetUser(String username) {
        int id = context.get(TARGET_USER_ID_KEY);
        api.sendJson("PATCH", "/api/admin/users/" + id + "/activate", null, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin deactivates {string} and {string} calls {string} with the old token on the user admin API")
    public void deactivateAndCallClientEndpointWithOldToken(String username, String sameUser, String path) {
        int id = context.get(TARGET_USER_ID_KEY);
        ApiResult deactivateRes = api.sendQuiet("PATCH", "/api/admin/users/" + id + "/deactivate",
                null, context.get(ADMIN_TOKEN_KEY));
        assertEquals(200, deactivateRes.status(), "Failed to deactivate " + username);

        String oldToken = context.get(SAVED_OLD_TOKEN_KEY);
        api.sendJson("GET", path, null, oldToken);
    }

    @When("an unauthenticated guest sends a GET request to {string} on the user admin API")
    @When("an unauthenticated guest sends a GET request to {string} on the health endpoint")
    public void guestSendsGet(String path) {
        api.sendJson("GET", path, null, null);
    }

    @Then("the user admin API response status should be {int}")
    public void verifyStatus(int expectedStatus) {
        assertNotNull(context.getLastResponse(), "Expected an API response");
        assertEquals(expectedStatus, context.getLastResponse().status(),
                "Unexpected HTTP status. Body: " + context.getLastResponseText());
    }

    @And("the user admin API JSON boolean {string} should be true")
    public void verifyJsonBooleanTrue(String path) {
        assertTrue(resolvePath(context.getLastJson(), path).asBoolean(false),
                "Expected '" + path + "' to be true in: " + context.getLastResponseText());
    }

    @And("the user admin API JSON boolean {string} should be false")
    public void verifyJsonBooleanFalse(String path) {
        JsonNode node = resolvePath(context.getLastJson(), path);
        assertFalse(node.isMissingNode(), "Missing JSON field '" + path + "'");
        assertFalse(node.asBoolean(true),
                "Expected '" + path + "' to be false in: " + context.getLastResponseText());
    }

    @And("the user admin API JSON string {string} should equal {string}")
    public void verifyJsonStringEquals(String path, String expected) {
        assertEquals(expected, resolvePath(context.getLastJson(), path).asText(""),
                "Mismatch for JSON field '" + path + "' in: " + context.getLastResponseText());
    }

    @And("the user admin API JSON string {string} should contain {string}")
    public void verifyJsonStringContains(String path, String expectedSub) {
        String actual = resolvePath(context.getLastJson(), path).asText("");
        assertTrue(actual.contains(expectedSub),
                "Expected '" + path + "' to contain '" + expectedSub + "', got: " + actual);
    }

    @And("the user admin API list should contain only CLIENT accounts sorted by registeredAt descending with UTC timestamps")
    public void verifyUsersListClientOnlyAndSortedDesc() {
        JsonNode data = context.getLastJson().path("data");
        assertEquals(1, data.path("page").asInt());
        assertEquals(10, data.path("size").asInt());
        JsonNode content = data.path("content");
        assertFalse(content.isEmpty(), "Expected client users in content");
        assertTrue(content.size() <= 10);

        Instant previous = null;
        for (JsonNode user : content) {
            assertTrue(user.hasNonNull("id"));
            assertTrue(user.hasNonNull("username"));
            assertTrue(user.hasNonNull("fullName"));
            assertTrue(user.hasNonNull("email"));
            assertEquals("CLIENT", user.path("role").asText());
            assertFalse("admin".equalsIgnoreCase(user.path("username").asText("")),
                    "Admin account must be excluded");
            assertTrue(user.hasNonNull("status"));

            String regAt = user.path("registeredAt").asText("");
            assertTrue(regAt.endsWith("Z"), "registeredAt must be UTC ending with Z: " + regAt);
            Instant current = Instant.parse(regAt);
            if (previous != null) {
                assertFalse(current.isAfter(previous),
                        "Users not sorted by registeredAt descending: " + previous + " followed by " + current);
            }
            previous = current;
        }
    }

    @And("the user admin API search results should match {string} in username or email including {string}")
    public void verifyUserSearchResults(String needle, String expectedUsername) {
        JsonNode content = context.getLastJson().path("data").path("content");
        assertFalse(content.isEmpty(), "Expected matching users for '" + needle + "'");
        String lowerNeedle = needle.toLowerCase(Locale.ROOT);
        boolean foundExpected = false;
        for (JsonNode user : content) {
            String uname = user.path("username").asText("");
            String email = user.path("email").asText("");
            assertTrue(uname.toLowerCase(Locale.ROOT).contains(lowerNeedle)
                            || email.toLowerCase(Locale.ROOT).contains(lowerNeedle),
                    "User did not match '" + needle + "': " + user);
            if (expectedUsername.equalsIgnoreCase(uname)) {
                foundExpected = true;
            }
        }
        assertTrue(foundExpected, "Expected user '" + expectedUsername + "' in search results");
    }

    @And("every user returned by the user admin API should have status {string} and include {string}")
    public void verifyStatusFilteredUsers(String expectedStatus, String expectedUsername) {
        JsonNode content = context.getLastJson().path("data").path("content");
        assertFalse(content.isEmpty(), "Expected users with status " + expectedStatus);
        boolean foundExpected = false;
        for (JsonNode user : content) {
            assertEquals(expectedStatus, user.path("status").asText(), "Unexpected user status: " + user);
            if (expectedUsername.equalsIgnoreCase(user.path("username").asText(""))) {
                foundExpected = true;
            }
        }
        assertTrue(foundExpected, "Expected '" + expectedUsername + "' in " + expectedStatus + " users");
    }

    @And("the Admin account should remain active in the user admin module")
    public void verifyAdminAccountStillActive() {
        String token = api.loginAdmin();
        assertFalse(token.isBlank(), "Admin should still be able to authenticate");
    }

    @And("the old token for {string} should still receive 401 while a fresh login succeeds on the user admin API")
    public void verifyOldTokenInvalidAndNewLoginWorks(String username) {
        String oldToken = context.get(SAVED_OLD_TOKEN_KEY);
        ApiResult oldRes = api.sendQuiet("GET", "/api/client/me", null, oldToken);
        assertEquals(401, oldRes.status(), "Pre-deactivation token must remain invalid after reactivation");

        String newToken = api.loginClient(username, UsersDashFixtureHelper.M5_CLIENT_PASS);
        ApiResult freshRes = api.sendQuiet("GET", "/api/client/me", null, newToken);
        assertEquals(200, freshRes.status(), "Fresh login token should succeed on /api/client/me");
        assertEquals(username, freshRes.json().path("data").path("username").asText());
    }

    @And("the Admin Dashboard summary counts and revenue should match the list endpoints on the user admin API")
    public void verifyDashboardSummaryMatchesAllListEndpoints() {
        JsonNode summary = context.getLastJson().path("data");

        List<JsonNode> categories = fixture.fetchAllPages("/api/admin/categories");
        long mainCount = categories.stream().filter(c -> c.path("parentId").isNull()).count();
        long subCount = categories.stream().filter(c -> !c.path("parentId").isNull()).count();
        assertEquals(mainCount, summary.path("categories").path("mainCategories").asLong(), "Main categories mismatch");
        assertEquals(subCount, summary.path("categories").path("subCategories").asLong(), "Sub-categories mismatch");

        List<JsonNode> plants = fixture.fetchAllPages("/api/admin/plants");
        long lowStockCount = plants.stream().filter(p -> p.path("quantity").asInt() < 5).count();
        assertEquals(plants.size(), summary.path("plants").path("total").asLong(), "Total plants mismatch");
        assertEquals(lowStockCount, summary.path("plants").path("lowStock").asLong(), "Low stock count mismatch");

        List<JsonNode> sales = fixture.fetchAllPages("/api/admin/sales");
        double expectedRevenue = sales.stream().mapToDouble(s -> s.path("totalPrice").asDouble(0.0)).sum();
        assertEquals(sales.size(), summary.path("sales").path("total").asLong(), "Total sales mismatch");
        assertEquals(expectedRevenue, summary.path("sales").path("revenue").asDouble(), 0.01, "Total revenue mismatch");

        List<JsonNode> users = fixture.fetchAllPages("/api/admin/users");
        long activeUsers = users.stream().filter(u -> "ACTIVE".equalsIgnoreCase(u.path("status").asText())).count();
        long inactiveUsers = users.stream().filter(u -> "INACTIVE".equalsIgnoreCase(u.path("status").asText())).count();
        assertEquals(users.size(), summary.path("users").path("total").asLong(), "Total users mismatch");
        assertEquals(activeUsers, summary.path("users").path("active").asLong(), "Active users mismatch");
        assertEquals(inactiveUsers, summary.path("users").path("inactive").asLong(), "Inactive users mismatch");
    }

    @And("the health endpoint response should report status {string} and database {string}")
    public void verifyHealthPayload(String expectedStatus, String expectedDatabase) {
        JsonNode data = context.getLastJson().path("data");
        assertEquals(expectedStatus, data.path("status").asText());
        assertEquals(expectedDatabase, data.path("database").asText());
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
