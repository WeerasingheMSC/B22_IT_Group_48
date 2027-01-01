package com.itqa.group48.steps.m1_categories;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.ApiClientHelper;
import com.itqa.group48.api.ApiClientHelper.ApiResult;
import com.itqa.group48.api.m1_categories.CategoryFixtureHelper;
import com.itqa.group48.api.m1_categories.CategoryFixtureHelper.TempParentGroup;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 1 Category Management API scenarios (TC-CAT-API-01 to TC-CAT-API-15).
 */
public class CategoryApiSteps {

    private static final String ADMIN_TOKEN_KEY = "m1AdminToken";
    private static final String CLIENT_TOKEN_KEY = "m1ClientToken";
    private static final String MAIN_ID_KEY = "m1MainId";
    private static final String SUB_ID_KEY = "m1SubId";
    private static final String TEMP_ID_KEY = "m1TempId";
    private static final String TEMP_NAME_KEY = "m1TempName";
    private static final String RENAMED_NAME_KEY = "m1RenamedName";
    private static final String PARENT_GROUP_KEY = "m1TempParentGroup";

    private final ScenarioContext context;
    private final ApiClientHelper api;
    private final CategoryFixtureHelper fixture;

    public CategoryApiSteps(ScenarioContext context, ApiClientHelper api, CategoryFixtureHelper fixture) {
        this.context = context;
        this.api = api;
        this.fixture = fixture;
    }

    @Given("an Admin bearer token is obtained for the category module")
    public void obtainAdminTokenForCategoryModule() {
        context.put(ADMIN_TOKEN_KEY, api.loginAdmin());
    }

    @Given("a Client bearer token is obtained for the category module")
    public void obtainClientTokenForCategoryModule() {
        context.put(CLIENT_TOKEN_KEY, api.loginClient(TestConfig.clientUser(), TestConfig.clientPass()));
    }

    @And("at least {int} categories exist in the category module")
    public void ensureMinimumCategories(int minCount) {
        fixture.ensureMinimumCategories(minCount);
    }

    @And("main category {string} exists in the category module")
    public void ensureMainCategory(String name) {
        int id = fixture.ensureCategory(name, null);
        context.put(MAIN_ID_KEY, id);
    }

    @And("main category {string} has at least {int} sub-categories and {string} also has sub-categories in the category module")
    public void ensureParentsWithSubCategories(String primaryMain, int minChildren, String secondaryMain) {
        int primaryId = fixture.ensureMainWithMinChildren(primaryMain, minChildren);
        fixture.ensureMainWithMinChildren(secondaryMain, 1);
        context.put(MAIN_ID_KEY, primaryId);
    }

    @And("main categories and sub-categories under at least two different parents exist in the category module")
    public void ensureMultipleParentsWithSubCategories() {
        fixture.ensureMainWithMinChildren("Indoor", 1);
        fixture.ensureMainWithMinChildren("Outdoor", 1);
    }

    @And("a temporary sub-category exists under {string} in the category module")
    public void createTempSubCategoryUnderMain(String mainName) {
        int mainId = fixture.ensureCategory(mainName, null);
        String subName = fixture.uniqueCategoryName("Dup");
        int subId = fixture.createCategory(subName, mainId, true);
        context.put(MAIN_ID_KEY, mainId);
        context.put(SUB_ID_KEY, subId);
        context.put(TEMP_NAME_KEY, subName);
    }

    @And("a sub-category exists in the category module")
    public void ensureAnySubCategory() {
        context.put(SUB_ID_KEY, fixture.ensureAnySubCategory());
    }

    @And("a temporary main category is created in the category module")
    public void createTempMainCategory() {
        String name = fixture.uniqueCategoryName("Tmp");
        int id = fixture.createCategory(name, null, true);
        context.put(TEMP_ID_KEY, id);
        context.put(TEMP_NAME_KEY, name);
    }

    @And("a dedicated temporary main category with exactly 2 temporary sub-categories exists in the category module")
    public void createDedicatedParentWithTwoSubs() {
        TempParentGroup group = fixture.createTempMainWithExactTwoSubs();
        context.put(PARENT_GROUP_KEY, group);
    }

    @When("the Admin sends a GET request to {string} on the category API")
    public void adminSendsGetOnCategoryApi(String path) {
        api.sendJson("GET", path, null, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin requests direct sub-categories of {string} on the category API")
    public void adminRequestsSubCategoriesOfMain(String mainName) {
        int mainId = fixture.ensureCategory(mainName, null);
        context.put(MAIN_ID_KEY, mainId);
        api.sendJson("GET", "/api/admin/categories?parentId=" + mainId, null, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin creates a unique temporary main category via the category API")
    public void adminCreatesTempMainCategory() {
        String tempName = fixture.uniqueCategoryName("Hrb");
        context.put(TEMP_NAME_KEY, tempName);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", tempName);
        body.put("parentId", null);
        api.sendJson("POST", "/api/admin/categories", body, context.get(ADMIN_TOKEN_KEY));
        if (context.getLastResponse().status() == 201 && context.getLastJson() != null) {
            int createdId = context.getLastJson().path("data").path("id").asInt(0);
            if (createdId > 0) {
                context.put(TEMP_ID_KEY, createdId);
                fixture.registerCategoryDelete(createdId);
            }
        }
    }

    @When("the Admin creates a unique temporary sub-category under {string} via the category API")
    public void adminCreatesTempSubCategory(String mainName) {
        int mainId = fixture.ensureCategory(mainName, null);
        context.put(MAIN_ID_KEY, mainId);
        String subName = fixture.uniqueCategoryName("Sub");
        context.put(TEMP_NAME_KEY, subName);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", subName);
        body.put("parentId", mainId);
        api.sendJson("POST", "/api/admin/categories", body, context.get(ADMIN_TOKEN_KEY));
        if (context.getLastResponse().status() == 201 && context.getLastJson() != null) {
            int createdId = context.getLastJson().path("data").path("id").asInt(0);
            if (createdId > 0) {
                context.put(TEMP_ID_KEY, createdId);
                fixture.registerCategoryDelete(createdId);
            }
        }
    }

    @When("the Admin sends a POST request to the category API with name {string} and null parent")
    public void adminSendsPostWithNullParent(String name) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("parentId", null);
        api.sendJson("POST", "/api/admin/categories", body, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin creates a duplicate sub-category using uppercase name under {string} on the category API")
    public void adminCreatesDuplicateSubUppercase(String mainName) {
        int mainId = context.get(MAIN_ID_KEY);
        String existingName = context.get(TEMP_NAME_KEY);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", existingName.toUpperCase(Locale.ROOT));
        body.put("parentId", mainId);
        api.sendJson("POST", "/api/admin/categories", body, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin creates category {string} referencing the sub-category as parent on the category API")
    public void adminCreatesCategoryWithSubAsParent(String name) {
        int subId = context.get(SUB_ID_KEY);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("parentId", subId);
        api.sendJson("POST", "/api/admin/categories", body, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin updates the temporary category with its own ID as parent on the category API")
    public void adminUpdatesCategorySelfParent() {
        int id = context.get(TEMP_ID_KEY);
        String name = context.get(TEMP_NAME_KEY);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("parentId", id);
        api.sendJson("PUT", "/api/admin/categories/" + id, body, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin renames the temporary category to a new unique valid name on the category API")
    public void adminRenamesTemporaryCategory() {
        int id = context.get(TEMP_ID_KEY);
        String newName = fixture.uniqueCategoryName("Ren");
        context.put(RENAMED_NAME_KEY, newName);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", newName);
        body.put("parentId", null);
        api.sendJson("PUT", "/api/admin/categories/" + id, body, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Admin sends a DELETE request for the temporary parent category on the category API")
    public void adminDeletesTempParentCategory() {
        TempParentGroup group = context.get(PARENT_GROUP_KEY);
        api.sendJson("DELETE", "/api/admin/categories/" + group.mainId(), null, context.get(ADMIN_TOKEN_KEY));
    }

    @When("the Client attempts to create category {string} on the category API")
    public void clientAttemptsCreateCategory(String name) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("parentId", null);
        api.sendJson("POST", "/api/admin/categories", body, context.get(CLIENT_TOKEN_KEY));
    }

    @Then("the category API response status should be {int}")
    public void verifyCategoryApiStatus(int expectedStatus) {
        assertNotNull(context.getLastResponse(), "Expected an API response");
        assertEquals(expectedStatus, context.getLastResponse().status(),
                "Unexpected HTTP status. Body: " + context.getLastResponseText());
    }

    @And("the category API JSON boolean {string} should be true")
    public void verifyCategoryJsonBooleanTrue(String path) {
        assertTrue(resolvePath(context.getLastJson(), path).asBoolean(false),
                "Expected '" + path + "' to be true in: " + context.getLastResponseText());
    }

    @And("the category API JSON boolean {string} should be false")
    public void verifyCategoryJsonBooleanFalse(String path) {
        JsonNode node = resolvePath(context.getLastJson(), path);
        assertFalse(node.isMissingNode(), "Missing JSON field '" + path + "'");
        assertFalse(node.asBoolean(true),
                "Expected '" + path + "' to be false in: " + context.getLastResponseText());
    }

    @And("the category API JSON string {string} should equal {string}")
    public void verifyCategoryJsonString(String path, String expected) {
        assertEquals(expected, resolvePath(context.getLastJson(), path).asText(""),
                "Mismatch for JSON field '" + path + "' in: " + context.getLastResponseText());
    }

    @And("the category API default page should return {int} items sorted by id ascending with required fields")
    public void verifyDefaultCategoryPage(int expectedSize) {
        JsonNode data = context.getLastJson().path("data");
        assertEquals(1, data.path("page").asInt());
        assertEquals(expectedSize, data.path("size").asInt());
        JsonNode content = data.path("content");
        assertEquals(expectedSize, content.size(), "Expected " + expectedSize + " items on page 1");

        int prevId = 0;
        for (JsonNode item : content) {
            assertTrue(item.has("id") && item.path("id").asInt() > prevId, "IDs not ascending: " + item);
            assertTrue(item.hasNonNull("name"), "Missing name: " + item);
            assertTrue(item.has("parentId"), "Missing parentId field: " + item);
            assertTrue(item.has("parentName"), "Missing parentName field: " + item);
            prevId = item.path("id").asInt();
        }
    }

    @And("every item in the category API search result should match {string} case-insensitively and include {string}")
    public void verifyCategorySearchResults(String substring, String expectedMatch) {
        JsonNode data = context.getLastJson().path("data");
        JsonNode content = data.path("content");
        assertTrue(content.size() >= 1, "Expected at least 1 search match");

        boolean foundExpected = false;
        String lowerNeedle = substring.toLowerCase(Locale.ROOT);
        for (JsonNode item : content) {
            String name = item.path("name").asText("");
            assertTrue(name.toLowerCase(Locale.ROOT).contains(lowerNeedle),
                    "Category '" + name + "' does not contain '" + substring + "'");
            if (expectedMatch.equalsIgnoreCase(name)) {
                foundExpected = true;
            }
        }
        assertTrue(foundExpected, "Expected search results to include '" + expectedMatch + "'");
    }

    @And("every category returned on the category API should have parent {string} and exclude main or other-parent categories")
    public void verifyParentFilteredCategories(String parentName) {
        int expectedParentId = context.get(MAIN_ID_KEY);
        JsonNode content = context.getLastJson().path("data").path("content");
        assertTrue(content.size() >= 2, "Expected at least 2 sub-categories under " + parentName);
        for (JsonNode item : content) {
            assertEquals(expectedParentId, item.path("parentId").asInt(), "Unexpected parentId in: " + item);
            assertEquals(parentName, item.path("parentName").asText(), "Unexpected parentName in: " + item);
        }
    }

    @And("the category API list should place sub-categories sorted by parentName descending before main categories")
    public void verifyParentDescSorting() {
        JsonNode content = context.getLastJson().path("data").path("content");
        assertTrue(content.size() >= 4, "Expected main and sub categories");

        boolean seenMain = false;
        String prevParent = null;
        int prevIdForSameParent = 0;

        for (JsonNode item : content) {
            boolean isMain = item.path("parentId").isNull() || item.path("parentName").isNull();
            if (isMain) {
                seenMain = true;
                assertTrue(item.path("parentId").isNull(), "Main category parentId should be null");
                assertTrue(item.path("parentName").isNull(), "Main category parentName should be null");
            } else {
                assertFalse(seenMain, "Sub-category appeared after main category: " + item);
                String parentName = item.path("parentName").asText("");
                int id = item.path("id").asInt();
                if (prevParent != null) {
                    int cmp = prevParent.compareToIgnoreCase(parentName);
                    assertTrue(cmp >= 0,
                            "parentName not descending: '" + prevParent + "' followed by '" + parentName + "'");
                    if (cmp == 0) {
                        assertTrue(id > prevIdForSameParent,
                                "Equal parentName records not ordered by id ascending: " + prevIdForSameParent + " then " + id);
                    }
                }
                prevParent = parentName;
                prevIdForSameParent = id;
            }
        }
        assertTrue(seenMain, "Expected main categories at the end of the sorted list");
    }

    @And("the created main category on the category API should persist on follow-up GET with null parent")
    public void verifyCreatedMainCategoryPersists() {
        int id = context.get(TEMP_ID_KEY);
        String name = context.get(TEMP_NAME_KEY);
        JsonNode data = context.getLastJson().path("data");
        assertEquals(id, data.path("id").asInt());
        assertEquals(name, data.path("name").asText());
        assertTrue(data.path("parentId").isNull());
        assertTrue(data.path("parentName").isNull());

        ApiResult getRes = api.sendQuiet("GET", "/api/admin/categories/" + id, null, context.get(ADMIN_TOKEN_KEY));
        assertEquals(200, getRes.status());
        assertEquals(name, getRes.json().path("data").path("name").asText());
        assertTrue(getRes.json().path("data").path("parentId").isNull());
    }

    @And("the created sub-category on the category API should have parent {string}")
    public void verifyCreatedSubCategoryParent(String expectedParentName) {
        int expectedParentId = context.get(MAIN_ID_KEY);
        String expectedName = context.get(TEMP_NAME_KEY);
        JsonNode data = context.getLastJson().path("data");
        assertTrue(data.path("id").asInt(0) > 0);
        assertEquals(expectedName, data.path("name").asText());
        assertEquals(expectedParentId, data.path("parentId").asInt());
        assertEquals(expectedParentName, data.path("parentName").asText());
    }

    @And("the renamed category on the category API should persist on follow-up GET with null parent")
    public void verifyRenamedCategoryPersists() {
        int id = context.get(TEMP_ID_KEY);
        String renamed = context.get(RENAMED_NAME_KEY);
        JsonNode data = context.getLastJson().path("data");
        assertEquals(id, data.path("id").asInt());
        assertEquals(renamed, data.path("name").asText());
        assertTrue(data.path("parentId").isNull());

        ApiResult getRes = api.sendQuiet("GET", "/api/admin/categories/" + id, null, context.get(ADMIN_TOKEN_KEY));
        assertEquals(200, getRes.status());
        assertEquals(renamed, getRes.json().path("data").path("name").asText());
    }

    @And("the temporary parent category should still exist on follow-up GET in the category API")
    public void verifyParentCategoryStillExists() {
        TempParentGroup group = context.get(PARENT_GROUP_KEY);
        ApiResult getRes = api.sendQuiet("GET", "/api/admin/categories/" + group.mainId(),
                null, context.get(ADMIN_TOKEN_KEY));
        assertEquals(200, getRes.status(), "Parent category should not have been deleted");
        assertEquals(group.mainName(), getRes.json().path("data").path("name").asText());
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
