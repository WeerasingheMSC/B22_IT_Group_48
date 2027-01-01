package com.itqa.group48.steps.m1_categories;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.m1_categories.CategoryFixtureHelper;
import com.itqa.group48.api.m1_categories.CategoryFixtureHelper.TempSubWithPlant;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import com.itqa.group48.pages.common.AdminLoginPage;
import com.itqa.group48.pages.m1_categories.CategoryFormPage;
import com.itqa.group48.pages.m1_categories.CategoryListPage;
import com.itqa.group48.pages.m1_categories.CategoryListPage.CategoryRow;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 1 Category Management UI scenarios (TC-CAT-UI-01 to TC-CAT-UI-15 plus 01B & 02B).
 */
public class CategoryUiSteps {

    private static final String UI_TEMP_NAME_KEY = "m1UiTempName";
    private static final String UI_TEMP_ID_KEY = "m1UiTempId";
    private static final String UI_SUB_PLANT_KEY = "m1UiTempSubWithPlant";

    private final ScenarioContext context;
    private final CategoryFixtureHelper fixture;

    public CategoryUiSteps(ScenarioContext context, CategoryFixtureHelper fixture) {
        this.context = context;
        this.fixture = fixture;
    }

    private CategoryListPage listPage() {
        return new CategoryListPage(context.getPage());
    }

    private CategoryFormPage formPage() {
        return new CategoryFormPage(context.getPage());
    }

    private void loginAdmin() {
        AdminLoginPage loginPage = new AdminLoginPage(context.getPage());
        loginPage.open();
        loginPage.loginAs(TestConfig.adminUser(), TestConfig.adminPass());
    }

    private static boolean isBlankParentCell(String parentCellText) {
        return "-".equals(parentCellText) || "\u2014".equals(parentCellText) || parentCellText.isBlank();
    }

    @Given("the Admin logs in and opens the Admin Dashboard for the category module")
    public void adminLogsInToDashboard() {
        loginAdmin();
    }

    @Given("the Admin logs in and opens Category List")
    public void adminLogsInAndOpensCategoryList() {
        loginAdmin();
        listPage().open();
    }

    @Given("the Admin logs in and opens the Add Category form")
    public void adminLogsInAndOpensAddCategoryForm() {
        loginAdmin();
        formPage().openAdd();
    }

    @Given("the Admin logs in and opens the Edit Category form for {string}")
    public void adminLogsInAndOpensEditCategoryByName(String categoryName) {
        int id = fixture.ensureCategory(categoryName, null);
        loginAdmin();
        formPage().openEdit(id);
    }

    @Given("sub-category {string} exists under {string} in the category module")
    public void ensureSubCategoryUnderMain(String subName, String mainName) {
        int mainId = fixture.ensureCategory(mainName, null);
        fixture.ensureCategory(subName, mainId);
    }

    @Given("main categories {string} and {string} exist in the category module")
    public void ensureTwoMainCategories(String firstMain, String secondMain) {
        fixture.ensureCategory(firstMain, null);
        fixture.ensureCategory(secondMain, null);
    }

    @Given("main categories {string} and {string} and sub-categories exist in the category module")
    public void ensureTwoMainsAndSubs(String firstMain, String secondMain) {
        fixture.ensureMainWithMinChildren(firstMain, 1);
        fixture.ensureCategory(secondMain, null);
    }

    @Given("main category {string} has at least one sub-category and {string} exists in the category module")
    public void ensureMainHasSubAndOtherMainExists(String mainWithSub, String otherMain) {
        fixture.ensureMainWithMinChildren(mainWithSub, 1);
        fixture.ensureCategory(otherMain, null);
    }

    @Given("a dedicated temporary sub-category under {string} with 1 temporary plant exists in the category module")
    public void createTempSubWithOnePlant(String mainName) {
        fixture.ensureCategory(mainName, null);
        TempSubWithPlant subWithPlant = fixture.createTempSubWithExactOnePlant();
        context.put(UI_SUB_PLANT_KEY, subWithPlant);
    }

    @Given("the Admin logs in and opens the Edit Category form for the temporary sub-category")
    public void adminOpensEditFormForTempSub() {
        TempSubWithPlant subWithPlant = context.get(UI_SUB_PLANT_KEY);
        loginAdmin();
        formPage().openEdit(subWithPlant.subId());
    }

    @Given("an unused temporary main category exists in the category module")
    public void ensureUnusedTempCategory() {
        String name = fixture.uniqueCategoryName("Unu");
        int id = fixture.createCategory(name, null, true);
        context.put(UI_TEMP_NAME_KEY, name);
        context.put(UI_TEMP_ID_KEY, id);
    }

    @When("the Admin clicks Categories in the navigation menu to open Category List")
    public void clickCategoriesNavLink() {
        listPage().openViaSidebar();
    }

    @When("the Admin searches for {string} on the Category List page")
    public void searchOnCategoryList(String term) {
        listPage().search(term);
    }

    @When("the Admin searches for {string} and clicks Reset on the Category List page")
    public void searchAndResetOnCategoryList(String term) {
        CategoryListPage page = listPage();
        page.search(term);
        page.clickReset();
    }

    @When("the Admin selects parent {string} on the Category List page")
    public void selectParentOnCategoryList(String parentLabel) {
        listPage().selectParentFilterByLabel(parentLabel);
    }

    @When("the Admin clicks the Parent column header once to sort ascending on the Category List page")
    @When("the Admin clicks the Parent column header again to sort descending on the Category List page")
    public void clickParentColumnHeader() {
        listPage().clickSortBy("parent");
    }

    @When("the Admin clicks Add Category to open the Category form")
    public void clickAddCategoryButton() {
        listPage().clickAddCategory();
    }

    @When("the Admin submits a unique valid temporary main category name on the Category form")
    public void submitUniqueMainCategoryOnForm() {
        String name = fixture.uniqueCategoryName("Lag");
        context.put(UI_TEMP_NAME_KEY, name);
        fixture.registerCategoryDeleteByName(name, null);
        CategoryFormPage form = formPage();
        form.enterName(name);
        form.clickSaveExpectingRedirect();
    }

    @When("the Admin enters name {string} with no parent and clicks Save on the Category form")
    public void enterNameWithNoParentAndSave(String name) {
        CategoryFormPage form = formPage();
        form.enterName(name);
        form.clearParentSelection();
        form.clickSaveExpectingError();
    }

    @When("the Admin enters name {string} and clicks Save on the Category form")
    public void enterNameAndSave(String name) {
        CategoryFormPage form = formPage();
        form.enterName(name);
        form.clickSaveExpectingError();
    }

    @When("the Admin submits the temporary main category name in uppercase with no parent on the Category form")
    public void submitDuplicateUppercaseMainCategory() {
        String existing = context.get("m1TempName");
        CategoryFormPage form = formPage();
        form.enterName(existing.toUpperCase(Locale.ROOT));
        form.clearParentSelection();
        form.clickSaveExpectingError();
    }

    @When("the Admin creates a unique sub-category name under {string} on the Category form")
    public void createUniqueSubUnderMainOnForm(String parentLabel) {
        String name = fixture.uniqueCategoryName("Sml");
        context.put(UI_TEMP_NAME_KEY, name);
        int parentId = fixture.ensureCategory(parentLabel, null);
        fixture.registerCategoryDeleteByName(name, parentId);
        CategoryFormPage form = formPage();
        form.enterName(name);
        form.selectParentByLabel(parentLabel);
        form.clickSaveExpectingRedirect();
    }

    @When("the Admin opens the Add Category form and creates the same sub-category name under {string}")
    public void openAddAndCreateSameSubNameUnderMain(String parentLabel) {
        String name = context.get(UI_TEMP_NAME_KEY);
        int parentId = fixture.ensureCategory(parentLabel, null);
        fixture.registerCategoryDeleteByName(name, parentId);
        CategoryFormPage form = formPage();
        form.openAdd();
        form.enterName(name);
        form.selectParentByLabel(parentLabel);
        form.clickSaveExpectingRedirect();
    }

    @When("the Admin selects parent {string} and clicks Save on the Category form")
    public void selectParentAndSaveExpectError(String parentLabel) {
        CategoryFormPage form = formPage();
        form.selectParentByLabel(parentLabel);
        form.clickSaveExpectingError();
    }

    @When("the Admin clears the Parent selection and clicks Save on the Category form")
    public void clearParentAndSaveExpectError() {
        CategoryFormPage form = formPage();
        form.clearParentSelection();
        form.clickSaveExpectingError();
    }

    @When("the Admin searches the temporary sub-category and clicks Delete on the Category List page")
    public void searchTempSubAndClickDelete() {
        TempSubWithPlant subWithPlant = context.get(UI_SUB_PLANT_KEY);
        CategoryListPage page = listPage();
        page.search(subWithPlant.subName());
        page.clickDeleteForCategory(subWithPlant.subName());
    }

    @When("the Admin searches the unused temporary category and clicks Delete on the Category List page")
    public void searchUnusedTempAndClickDelete() {
        String name = context.get(UI_TEMP_NAME_KEY);
        CategoryListPage page = listPage();
        page.search(name);
        page.clickDeleteForCategory(name);
    }

    @When("the Admin cancels deletion on the Category List page")
    public void cancelDeletionOnCategoryList() {
        listPage().cancelDeleteModal();
    }

    @When("the Admin clicks Delete again and confirms deletion on the Category List page")
    public void clickDeleteAgainAndConfirm() {
        String name = context.get(UI_TEMP_NAME_KEY);
        CategoryListPage page = listPage();
        page.clickDeleteForCategory(name);
        page.confirmDeleteModal();
    }

    @When("the Admin confirms deletion on the Category List page")
    public void confirmDeletionOnCategoryList() {
        listPage().confirmDeleteModal();
    }

    @Then("the Category List page should be active with URL {string}")
    public void verifyCategoryListActive(String expectedPath) {
        CategoryListPage page = listPage();
        assertTrue(page.currentUrl().contains(expectedPath), "Unexpected URL: " + page.currentUrl());
        assertTrue(page.isCategoriesNavActive(), "Categories menu item should be active");
    }

    @And("the Category List should show at most {int} categories sorted by ID ascending with expected columns and actions")
    public void verifyDefaultCategoryListLayout(int maxRows) {
        CategoryListPage page = listPage();
        List<String> headers = page.getHeaderTitles();
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("ID")), "Missing ID column");
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Name")), "Missing Name column");
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Parent")), "Missing Parent column");
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Actions")), "Missing Actions column");

        List<CategoryRow> rows = page.getRows();
        assertFalse(rows.isEmpty(), "Expected category rows");
        assertTrue(rows.size() <= maxRows, "Expected at most " + maxRows + " rows, got " + rows.size());

        int prevId = 0;
        boolean sawBlankParent = false;
        for (CategoryRow row : rows) {
            assertTrue(row.id() > prevId, "Rows not sorted by ID ascending: " + rows);
            if (isBlankParentCell(row.parent())) {
                sawBlankParent = true;
            }
            prevId = row.id();
        }
        assertTrue(sawBlankParent, "Expected at least one main category showing dash in Parent column");
        assertTrue(page.everyRowHasEditAndDeleteButtons(), "Every row must show Edit and Delete actions");
        assertTrue(page.isAddCategoryVisible(), "Add Category button must be visible");
        assertTrue(page.isPaginationVisible(), "Pagination controls must be visible");
    }

    @Then("the Category List top navigation brand should read {string}")
    public void verifyCategoryNavbarBrandSpelling(String expectedBrand) {
        String actual = listPage().getNavbarBrandText();
        assertEquals(expectedBrand, actual, "Admin top navigation bar spelling mismatch");
    }

    @Then("the Category List should display only categories containing {string} case-insensitively including {string}")
    public void verifyCategoryListSearch(String substring, String expectedName) {
        List<CategoryRow> rows = listPage().getRows();
        assertFalse(rows.isEmpty(), "Expected matching category rows");
        String needle = substring.toLowerCase(Locale.ROOT);
        boolean found = false;
        for (CategoryRow row : rows) {
            assertTrue(row.name().toLowerCase(Locale.ROOT).contains(needle),
                    "Unexpected non-matching row: " + row);
            if (expectedName.equalsIgnoreCase(row.name())) {
                found = true;
            }
        }
        assertTrue(found, "Expected '" + expectedName + "' in search results");
    }

    @Then("the Category List should reload all categories and clear the search input box")
    public void verifyCategoryResetClearedSearch() {
        CategoryListPage page = listPage();
        assertTrue(page.currentUrl().endsWith("/admin/categories"), "Expected clean /admin/categories URL");
        assertTrue(page.getRows().size() > 1, "Expected full category list after Reset");
        assertEquals("", page.getSearchInputValue(), "Reset button did not clear #search input");
    }

    @Then("the Category List should show only sub-categories with Parent {string}")
    public void verifyCategoryListParentFilter(String expectedParent) {
        List<CategoryRow> rows = listPage().getRows();
        assertFalse(rows.isEmpty(), "Expected filtered sub-category rows");
        for (CategoryRow row : rows) {
            assertEquals(expectedParent, row.parent(), "Row parent mismatch: " + row);
        }
    }

    @Then("the Category List should display empty-state message {string} with zero rows")
    public void verifyCategoryListEmptyState(String expectedMsg) {
        CategoryListPage page = listPage();
        assertTrue(page.getBodyText().contains(expectedMsg), "Missing empty-state message: " + expectedMsg);
        assertEquals(0, page.getRows().size(), "Expected zero data rows");
    }

    @Then("the Category List should display main categories first in Parent ascending order")
    public void verifyParentAscOnCategoryList() {
        List<CategoryRow> rows = listPage().getRows();
        assertFalse(rows.isEmpty(), "Expected category rows");
        assertTrue(isBlankParentCell(rows.get(0).parent()),
                "Expected main categories first in Parent ascending sort, got: " + rows.get(0));
    }

    @Then("the Category List should display named parents sorted Z to A first and main categories last on the final page")
    public void verifyParentDescOnCategoryList() {
        CategoryListPage page = listPage();
        List<CategoryRow> firstPageRows = page.getRows();
        assertFalse(firstPageRows.isEmpty(), "Expected rows on page 1");
        assertFalse(isBlankParentCell(firstPageRows.get(0).parent()),
                "Expected sub-categories first in Parent descending sort");

        String prevParent = null;
        for (CategoryRow row : firstPageRows) {
            if (isBlankParentCell(row.parent())) {
                break;
            }
            if (prevParent != null) {
                assertTrue(prevParent.compareToIgnoreCase(row.parent()) >= 0,
                        "Parents not sorted descending: " + prevParent + " then " + row.parent());
            }
            prevParent = row.parent();
        }

        page.goToLastPageIfPresent();
        List<CategoryRow> lastPageRows = page.getRows();
        assertFalse(lastPageRows.isEmpty(), "Expected rows on last page");
        assertTrue(isBlankParentCell(lastPageRows.get(lastPageRows.size() - 1).parent()),
                "Expected main categories at the end of the last page");
    }

    @Then("the Category List should open with success message {string} and list the new main category")
    public void verifyCreatedMainCategoryInUiList(String expectedMsg) {
        CategoryListPage page = listPage();
        assertEquals(expectedMsg, page.getSuccessAlertText(), "Success message mismatch");
        String createdName = context.get(UI_TEMP_NAME_KEY);
        page.search(createdName);
        List<CategoryRow> rows = page.getRows();
        assertTrue(rows.stream().anyMatch(r -> createdName.equals(r.name()) && isBlankParentCell(r.parent())),
                "Created main category '" + createdName + "' not found in list");
    }

    @Then("the Category form should display red name error {string} and remain on {string}")
    public void verifyCategoryFormNameError(String expectedError, String expectedUrlSuffix) {
        CategoryFormPage form = formPage();
        assertEquals(expectedError, form.getNameErrorText(), "Name error text mismatch");
        assertTrue(form.isNameErrorInRed(), "Name error must be rendered in red");
        assertTrue(form.currentUrl().contains(expectedUrlSuffix), "Unexpected URL: " + form.currentUrl());
    }

    @Then("the Category List should open with success message {string}")
    public void verifyCategoryListSuccessMessage(String expectedMsg) {
        assertEquals(expectedMsg, listPage().getSuccessAlertText(), "Success message mismatch");
    }

    @And("searching that sub-category name on the Category List should show rows under both {string} and {string}")
    public void verifyReusedSubCategoryUnderBothParents(String parentOne, String parentTwo) {
        String name = context.get(UI_TEMP_NAME_KEY);
        CategoryListPage page = listPage();
        page.search(name);
        List<CategoryRow> rows = page.getRows();
        boolean hasOne = rows.stream().anyMatch(r -> name.equals(r.name()) && parentOne.equals(r.parent()));
        boolean hasTwo = rows.stream().anyMatch(r -> name.equals(r.name()) && parentTwo.equals(r.parent()));
        assertTrue(hasOne && hasTwo, "Expected '" + name + "' under both " + parentOne + " and " + parentTwo + ", got: " + rows);
    }

    @Then("the Parent dropdown on the Category form should contain only main categories and exclude {string} and sub-categories")
    public void verifyEditParentDropdownOptions(String excludedSelf) {
        List<String> options = formPage().getParentDropdownOptionLabels();
        assertFalse(options.contains(excludedSelf), "Dropdown must exclude self: " + excludedSelf);
        assertTrue(options.stream().anyMatch(o -> o.contains("None")), "Missing None option");
        assertTrue(options.contains("Outdoor"), "Missing main category Outdoor");
        assertFalse(options.contains("Leafy"), "Dropdown must exclude sub-category Leafy");
    }

    @Then("the Category form should display parent error {string}")
    public void verifyCategoryFormParentError(String expectedError) {
        CategoryFormPage form = formPage();
        assertEquals(expectedError, form.getParentErrorText(), "Parent error mismatch");
        assertTrue(form.isParentErrorInRed(), "Parent error must be rendered in red");
    }

    @And("category {string} should remain a main category in the category module")
    public void verifyCategoryRemainsMain(String categoryName) {
        int id = fixture.ensureCategory(categoryName, null);
        JsonNode data = fixture.getCategoryByIdQuiet(id);
        assertTrue(data != null && data.path("parentId").isNull(),
                categoryName + " should still have null parentId");
    }

    @And("the temporary sub-category should remain under {string} in the category module")
    public void verifyTempSubRemainsUnderParent(String expectedParentName) {
        TempSubWithPlant subWithPlant = context.get(UI_SUB_PLANT_KEY);
        JsonNode data = fixture.getCategoryByIdQuiet(subWithPlant.subId());
        assertTrue(data != null && expectedParentName.equals(data.path("parentName").asText("")),
                "Sub-category should still be under " + expectedParentName);
    }

    @Then("the Category List delete dialog should ask to delete the temporary sub-category with Cancel and Delete buttons")
    public void verifyDeleteDialogForTempSub() {
        TempSubWithPlant subWithPlant = context.get(UI_SUB_PLANT_KEY);
        CategoryListPage page = listPage();
        String modalText = page.getConfirmModalText();
        assertTrue(modalText.contains("Are you sure you want to delete the category \"" + subWithPlant.subName() + "\"?"),
                "Unexpected modal text: " + modalText);
        assertTrue(page.isConfirmModalCancelAndDeleteVisible(), "Cancel and Delete buttons must be visible");
    }

    @Then("the Category List should display error message {string} and retain the category")
    public void verifyCategoryListDeleteBlocked(String expectedError) {
        TempSubWithPlant subWithPlant = context.get(UI_SUB_PLANT_KEY);
        CategoryListPage page = listPage();
        assertEquals(expectedError, page.getErrorAlertText(), "Delete error mismatch");
        assertTrue(page.getRows().stream().anyMatch(r -> subWithPlant.subName().equals(r.name())),
                "Blocked category should remain in list");
    }

    @Then("the Category List delete dialog should ask to delete the temporary category with Cancel and Delete buttons")
    public void verifyDeleteDialogForUnusedTemp() {
        String name = context.get(UI_TEMP_NAME_KEY);
        CategoryListPage page = listPage();
        String modalText = page.getConfirmModalText();
        assertTrue(modalText.contains("Are you sure you want to delete the category \"" + name + "\"?"),
                "Unexpected modal text: " + modalText);
        assertTrue(page.isConfirmModalCancelAndDeleteVisible(), "Cancel and Delete buttons must be visible");
    }

    @Then("the unused temporary category should remain on the Category List page")
    public void verifyUnusedTempRetained() {
        String name = context.get(UI_TEMP_NAME_KEY);
        assertTrue(listPage().getRows().stream().anyMatch(r -> name.equals(r.name())),
                "Cancelled category should remain in list");
    }

    @Then("the Category List should display success message {string} and remove the category")
    public void verifyUnusedTempDeleted(String expectedMsg) {
        CategoryListPage page = listPage();
        assertEquals(expectedMsg, page.getSuccessAlertText(), "Delete success message mismatch");
        String name = context.get(UI_TEMP_NAME_KEY);
        page.search(name);
        assertEquals(0, page.getRows().size(), "Deleted category should no longer appear");
    }
}
