package com.itqa.group48.steps.m3_plants;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.m3_plants.PlantFixtureHelper;
import com.itqa.group48.api.m3_plants.PlantFixtureHelper.TempSoldPlant;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import com.itqa.group48.pages.common.AdminLoginPage;
import com.itqa.group48.pages.m3_plants.PlantFormPage;
import com.itqa.group48.pages.m3_plants.PlantListPage;
import com.itqa.group48.pages.m3_plants.PlantListPage.PlantRow;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 3 Admin Plant Management UI scenarios (TC-PLANT-UI-01 to TC-PLANT-UI-15).
 */
public class PlantUiSteps {

    private static final String UI_PLANT_NAME_KEY = "m3UiPlantName";
    private static final String UI_SUB_CAT_ID_KEY = "m3UiSubCatId";

    private final ScenarioContext context;
    private final PlantFixtureHelper fixture;

    public PlantUiSteps(ScenarioContext context, PlantFixtureHelper fixture) {
        this.context = context;
        this.fixture = fixture;
    }

    private PlantListPage listPage() {
        return new PlantListPage(context.getPage());
    }

    private PlantFormPage formPage() {
        return new PlantFormPage(context.getPage());
    }

    private void loginAdmin() {
        AdminLoginPage loginPage = new AdminLoginPage(context.getPage());
        loginPage.open();
        loginPage.loginAs(TestConfig.adminUser(), TestConfig.adminPass());
    }

    @Given("at least {int} plants exist including {string} qty {int}, {string} qty {int}, {string} qty {int}, and {string} price {double} in the plant admin module")
    public void ensurePlantListBoundaryFixtures(int minCount, String p0, int q0, String p4, int q4,
                                                String p5, int q5, String pNorm, double normPrice) {
        fixture.ensurePlantWithRestore(p0, "Leafy", "Indoor", 12.50, q0);
        fixture.ensurePlantWithRestore(p4, "Cactus", "Indoor", 11.00, q4);
        fixture.ensurePlantWithRestore(p5, "Herbs", "Garden", 10.00, q5);
        fixture.ensurePlantWithRestore(pNorm, "Leafy", "Indoor", normPrice, 10);
        fixture.ensureMinimumPlants(minCount);
    }

    @Given("the Admin logs in and opens the Admin Dashboard for the plant admin module")
    public void adminLogsInToDashboard() {
        loginAdmin();
    }

    @Given("the Admin logs in and opens Plant List")
    public void adminLogsInAndOpensPlantList() {
        loginAdmin();
        listPage().open();
    }

    @Given("the Admin logs in and opens the Add Plant form")
    public void adminLogsInAndOpensAddPlantForm() {
        loginAdmin();
        formPage().openAdd();
    }

    @Given("the Admin logs in and opens the Edit Plant form for ID {int}")
    public void adminLogsInAndOpensEditPlantById(int id) {
        loginAdmin();
        formPage().openEdit(id);
    }

    @Given("a temporary plant containing {string} exists in the plant admin module")
    public void createTempPlantContainingSubstring(String substring) {
        int subCatId = fixture.ensureAnySubCategory();
        String name = fixture.uniquePlantName(substring);
        fixture.createTempPlant(name, subCatId, 14.00, 7, true);
        context.put(UI_PLANT_NAME_KEY, name);
    }

    @Given("main category {string} has sub-category {string} with plants and {string} also has plants in the plant admin module")
    public void ensureSubCategoryAndParentsWithPlants(String primaryMain, String subCat, String secondaryMain) {
        int subId = fixture.ensureSubCategory(subCat, primaryMain);
        context.put(UI_SUB_CAT_ID_KEY, subId);
        fixture.ensureMainCategory(secondaryMain);
        fixture.ensureIndoorAndOutdoorPlants();
    }

    @Given("at least {int} plants with varying prices and quantities exist in the plant admin module")
    public void ensureVaryingPlants(int minCount) {
        fixture.ensureMinimumPlants(minCount);
    }

    @Given("main category {string} has sub-categories in the plant admin module")
    public void ensureMainHasSubCategories(String mainName) {
        fixture.ensureSubCategory("Cactus", mainName);
        fixture.ensureSubCategory("Leafy", mainName);
    }

    @Given("a temporary plant with zero sales exists in the plant admin module")
    public void createTempUnsoldPlant() {
        int subCatId = fixture.ensureAnySubCategory();
        String name = fixture.uniquePlantName("DelPlt");
        fixture.createTempPlant(name, subCatId, 16.00, 6, true);
        context.put(UI_PLANT_NAME_KEY, name);
    }

    @When("the Admin clicks Plants in the navigation menu to open Plant List")
    public void clickPlantsNavLink() {
        listPage().openViaSidebar();
    }

    @When("the Admin searches for {string} on the Plant List page")
    public void searchOnPlantList(String term) {
        listPage().search(term);
    }

    @When("the Admin selects main category filter {string} on the Plant List page")
    public void selectMainCategoryFilter(String label) {
        listPage().selectCategoryByLabel(label);
    }

    @When("the Admin selects sub-category filter {string} on the Plant List page")
    public void selectSubCategoryFilter(String subLabel) {
        Integer subId = context.get(UI_SUB_CAT_ID_KEY);
        if (subId != null) {
            listPage().selectCategoryById(subId);
        } else {
            listPage().selectCategoryByLabel(subLabel);
        }
    }

    @When("the Admin clicks the Quantity column header once to sort ascending on the Plant List page")
    @When("the Admin clicks the Quantity column header again to sort descending on the Plant List page")
    public void clickQuantitySortHeader() {
        listPage().clickSortBy("quantity");
    }

    @When("the Admin clicks the Price column header once to sort ascending on the Plant List page")
    public void clickPriceSortHeader() {
        listPage().clickSortBy("price");
    }

    @When("the Admin clicks Add Plant to open the Plant form")
    public void clickAddPlantButton() {
        listPage().clickAddPlant();
    }

    @When("the Admin submits a unique valid plant with price {string} and quantity {string} on the Plant form")
    public void submitUniqueValidPlantOnForm(String price, String quantity) {
        int subCatId = fixture.ensureAnySubCategory();
        String name = fixture.uniquePlantName("UiPlt");
        context.put(UI_PLANT_NAME_KEY, name);
        fixture.registerPlantDeleteByName(name);

        PlantFormPage form = formPage();
        form.enterName(name);
        form.selectCategoryById(subCatId);
        form.enterPrice(price);
        form.enterQuantity(quantity);
        form.clickSaveExpectingRedirect();
    }

    @When("the Admin leaves all fields empty and clicks Save on the Plant form")
    public void submitEmptyPlantForm() {
        formPage().clickSaveExpectingError();
    }

    @When("the Admin fills a unique valid plant with quantity {string} and price {string} and clicks Save expecting error on the Plant form")
    public void fillPlantWithPriceAndSaveExpectingError(String qty, String price) {
        int subCatId = fixture.ensureAnySubCategory();
        String name = fixture.uniquePlantName("BvaPlt");
        context.put(UI_PLANT_NAME_KEY, name);
        fixture.registerPlantDeleteByName(name);

        PlantFormPage form = formPage();
        form.enterName(name);
        form.selectCategoryById(subCatId);
        form.enterPrice(price);
        form.enterQuantity(qty);
        form.clickSaveExpectingError();
    }

    @When("the Admin fills a unique valid plant with price {string} and quantity {string} and clicks Save expecting error on the Plant form")
    public void fillPlantWithQtyAndSaveExpectingError(String price, String qty) {
        fillPlantWithPriceAndSaveExpectingError(qty, price);
    }

    @When("the Admin changes price to {string} and clicks Save expecting redirect on the Plant form")
    public void changePriceAndSaveExpectingRedirect(String price) {
        PlantFormPage form = formPage();
        form.enterPrice(price);
        form.clickSaveExpectingRedirect();
    }

    @When("the Admin changes price to {string} and clicks Save expecting error on the Plant form")
    public void changePriceAndSaveExpectingError(String price) {
        PlantFormPage form = formPage();
        form.enterPrice(price);
        form.clickSaveExpectingError();
    }

    @When("the Admin submits the temporary plant name in uppercase with price {string} and quantity {string} on the Plant form")
    public void submitDuplicatePlantUppercaseOnForm(String price, String qty) {
        String existingName = context.get("m3PlantName");
        int subCatId = fixture.ensureAnySubCategory();
        PlantFormPage form = formPage();
        form.enterName(existingName.toUpperCase(Locale.ROOT));
        form.selectCategoryById(subCatId);
        form.enterPrice(price);
        form.enterQuantity(qty);
        form.clickSaveExpectingError();
    }

    @When("the Admin opens Plant List, edits the temporary plant name without saving, and clicks Cancel on the Plant form")
    public void editTempPlantAndClickCancel() {
        String name = context.get("m3PlantName");
        PlantListPage list = listPage();
        list.open();
        list.search(name);
        list.clickEditForPlant(name);
        PlantFormPage form = formPage();
        form.enterName("Temp Changed Name");
        form.clickCancel();
    }

    @When("the Admin searches the temporary plant and clicks Delete on the Plant List page")
    public void searchTempPlantAndClickDelete() {
        String name = context.get(UI_PLANT_NAME_KEY);
        PlantListPage page = listPage();
        page.search(name);
        page.clickDeleteForPlant(name);
    }

    @When("the Admin cancels deletion on the Plant List page")
    public void cancelDeletionOnPlantList() {
        listPage().cancelDeleteModal();
    }

    @When("the Admin clicks Delete again and confirms deletion on the Plant List page")
    public void clickDeleteAgainAndConfirm() {
        String name = context.get(UI_PLANT_NAME_KEY);
        PlantListPage page = listPage();
        page.clickDeleteForPlant(name);
        page.confirmDeleteModal();
    }

    @When("the Admin searches the sold temporary plant, clicks Delete, and confirms deletion on the Plant List page")
    public void searchSoldPlantAndConfirmDelete() {
        TempSoldPlant sold = context.get("m3SoldPlant");
        PlantListPage page = listPage();
        page.search(sold.plantName());
        page.clickDeleteForPlant(sold.plantName());
        page.confirmDeleteModal();
    }

    @Then("the Plant List page should show at most {int} plants sorted by Name ascending with expected columns and two-decimal prices")
    public void verifyPlantListDefaultLayout(int maxRows) {
        PlantListPage page = listPage();
        assertTrue(page.currentUrl().contains("/admin/plants"), "Unexpected URL: " + page.currentUrl());
        List<String> headers = page.getHeaderTitles();
        assertFalse(headers.stream().anyMatch(h -> h.equalsIgnoreCase("ID")), "ID column should not appear");
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Name")));
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Category")));
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Price")));
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Quantity")));
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Actions")));

        List<PlantRow> rows = page.getRows();
        assertFalse(rows.isEmpty(), "Expected plant rows");
        assertTrue(rows.size() <= maxRows, "Expected at most " + maxRows + " rows, got " + rows.size());

        String prevName = null;
        for (PlantRow row : rows) {
            if (prevName != null) {
                assertTrue(prevName.compareToIgnoreCase(row.name()) <= 0,
                        "Rows not sorted by Name ascending: " + prevName + " then " + row.name());
            }
            assertFalse(row.parentCategory().isBlank(), "Expected parent category sub-label under sub-category");
            assertTrue(row.priceText().matches(".*\\.\\d{2}$"),
                    "Price should have 2 decimal places: " + row.priceText());
            prevName = row.name();
        }
        assertTrue(page.everyRowHasEditAndDeleteButtons(), "Every row must have Edit and Delete actions");
        assertTrue(page.isAddPlantVisible(), "Add Plant button must be visible");
    }

    @And("the Plant List should show a yellow Low badge for stock 0 and 4 and no Low badge for stock 5")
    public void verifyLowStockBadges() {
        PlantListPage page = listPage();

        page.search("Zero Fern");
        PlantRow zeroRow = page.getRows().stream()
                .filter(r -> "Zero Fern".equalsIgnoreCase(r.name()))
                .findFirst().orElseThrow(() -> new AssertionError("Zero Fern not found"));
        assertTrue(zeroRow.hasLowBadge(), "Quantity 0 must show Low badge");

        page.search("Aloe Vera");
        PlantRow fourRow = page.getRows().stream()
                .filter(r -> "Aloe Vera".equalsIgnoreCase(r.name()))
                .findFirst().orElseThrow(() -> new AssertionError("Aloe Vera not found"));
        assertTrue(fourRow.hasLowBadge(), "Quantity 4 must show Low badge");

        page.search("Mint Herb");
        PlantRow fiveRow = page.getRows().stream()
                .filter(r -> "Mint Herb".equalsIgnoreCase(r.name()))
                .findFirst().orElseThrow(() -> new AssertionError("Mint Herb not found"));
        assertFalse(fiveRow.hasLowBadge(), "Quantity 5 must NOT show Low badge");
    }

    @Then("the Plant List should display only plants containing {string} case-insensitively including the temporary Lily plant")
    public void verifyPlantSearchCaseInsensitive(String substring) {
        String expectedName = context.get(UI_PLANT_NAME_KEY);
        List<PlantRow> rows = listPage().getRows();
        assertFalse(rows.isEmpty(), "Expected matching plant rows");
        String needle = substring.toLowerCase(Locale.ROOT);
        boolean foundTemp = false;
        for (PlantRow row : rows) {
            assertTrue(row.name().toLowerCase(Locale.ROOT).contains(needle),
                    "Unexpected plant row without '" + substring + "': " + row);
            if (expectedName.equalsIgnoreCase(row.name())) {
                foundTemp = true;
            }
        }
        assertTrue(foundTemp, "Expected '" + expectedName + "' in search results");
    }

    @Then("the Plant List should display only plants under parent category {string}")
    public void verifyPlantListParentFilter(String expectedParent) {
        List<PlantRow> rows = listPage().getRows();
        assertFalse(rows.isEmpty(), "Expected plants under " + expectedParent);
        for (PlantRow row : rows) {
            assertEquals(expectedParent, row.parentCategory(), "Parent category mismatch for row: " + row);
        }
    }

    @Then("the Plant List should display only plants under sub-category {string}")
    public void verifyPlantListSubCategoryFilter(String expectedSubCat) {
        List<PlantRow> rows = listPage().getRows();
        assertFalse(rows.isEmpty(), "Expected plants under " + expectedSubCat);
        for (PlantRow row : rows) {
            assertEquals(expectedSubCat, row.subCategory(), "Sub-category mismatch for row: " + row);
        }
    }

    @Then("the Plant List rows should be sorted by Quantity ascending")
    public void verifyPlantRowsSortedByQtyAsc() {
        List<PlantRow> rows = listPage().getRows();
        assertTrue(rows.size() >= 2, "Expected at least 2 rows");
        for (int i = 1; i < rows.size(); i++) {
            assertTrue(rows.get(i - 1).quantity() <= rows.get(i).quantity(),
                    "Quantity not ascending: " + rows);
        }
    }

    @Then("the Plant List rows should be sorted by Quantity descending")
    public void verifyPlantRowsSortedByQtyDesc() {
        List<PlantRow> rows = listPage().getRows();
        assertTrue(rows.size() >= 2, "Expected at least 2 rows");
        for (int i = 1; i < rows.size(); i++) {
            assertTrue(rows.get(i - 1).quantity() >= rows.get(i).quantity(),
                    "Quantity not descending: " + rows);
        }
    }

    @Then("the Plant List rows should be sorted by Price ascending")
    public void verifyPlantRowsSortedByPriceAsc() {
        List<PlantRow> rows = listPage().getRows();
        assertTrue(rows.size() >= 2, "Expected at least 2 rows");
        for (int i = 1; i < rows.size(); i++) {
            assertTrue(rows.get(i - 1).numericPrice() <= rows.get(i).numericPrice(),
                    "Price not ascending: " + rows);
        }
    }

    @Then("the Plant List should display empty-state message {string} with zero rows")
    public void verifyPlantListEmptyState(String expectedMsg) {
        PlantListPage page = listPage();
        assertTrue(page.getBodyText().contains(expectedMsg), "Missing empty-state message: " + expectedMsg);
        assertEquals(0, page.getRows().size(), "Expected zero plant rows");
    }

    @Then("the Plant List should open with success message {string} and show the new plant at price {string} and quantity {int}")
    public void verifyCreatedPlantInList(String expectedMsg, String expectedPrice, int expectedQty) {
        PlantListPage page = listPage();
        assertEquals(expectedMsg, page.getSuccessAlertText(), "Success message mismatch");
        String name = context.get(UI_PLANT_NAME_KEY);
        page.search(name);
        PlantRow row = page.getRows().stream()
                .filter(r -> name.equals(r.name()))
                .findFirst().orElseThrow(() -> new AssertionError("Created plant '" + name + "' not found"));
        assertEquals(expectedPrice, row.priceText(), "Price display mismatch");
        assertEquals(expectedQty, row.quantity(), "Quantity display mismatch");
    }

    @Then("the Plant form should show red required errors for Name, Category, Price, and Quantity and stay on {string}")
    public void verifyFourRequiredPlantErrors(String expectedUrlSuffix) {
        PlantFormPage form = formPage();
        assertEquals("Plant name is required", form.getFieldErrorText("name"));
        assertEquals("Category is required", form.getFieldErrorText("categoryId"));
        assertEquals("Price is required", form.getFieldErrorText("price"));
        assertEquals("Quantity is required", form.getFieldErrorText("quantity"));
        assertTrue(form.isFieldErrorInRed("name"));
        assertTrue(form.isFieldErrorInRed("categoryId"));
        assertTrue(form.isFieldErrorInRed("price"));
        assertTrue(form.isFieldErrorInRed("quantity"));
        assertTrue(form.currentUrl().contains(expectedUrlSuffix));
    }

    @Then("the Plant form should display red price error {string}")
    public void verifyPlantFormPriceError(String expectedError) {
        PlantFormPage form = formPage();
        assertEquals(expectedError, form.getFieldErrorText("price"));
        assertTrue(form.isFieldErrorInRed("price"), "Price error must be red");
    }

    @Then("the Plant form should display red price error {string} and stay on {string}")
    public void verifyPlantFormPriceErrorAndUrl(String expectedError, String expectedUrlSuffix) {
        verifyPlantFormPriceError(expectedError);
        assertTrue(formPage().currentUrl().contains(expectedUrlSuffix));
    }

    @Then("the Plant List should open with success message {string} and show the new plant at price {string}")
    public void verifyCreatedPlantPriceOnly(String expectedMsg, String expectedPrice) {
        PlantListPage page = listPage();
        assertEquals(expectedMsg, page.getSuccessAlertText());
        String name = context.get(UI_PLANT_NAME_KEY);
        page.search(name);
        PlantRow row = page.getRows().stream()
                .filter(r -> name.equals(r.name()))
                .findFirst().orElseThrow(() -> new AssertionError("Created plant '" + name + "' not found"));
        assertEquals(expectedPrice, row.priceText());
    }

    @Then("the Plant form should display red quantity error {string} and stay on {string}")
    public void verifyPlantFormQuantityError(String expectedError, String expectedUrlSuffix) {
        PlantFormPage form = formPage();
        assertEquals(expectedError, form.getFieldErrorText("quantity"));
        assertTrue(form.isFieldErrorInRed("quantity"), "Quantity error must be red");
        assertTrue(form.currentUrl().contains(expectedUrlSuffix));
    }

    @Then("the Plant form should display red name error {string} and stay on {string}")
    public void verifyPlantFormNameError(String expectedError, String expectedUrlSuffix) {
        PlantFormPage form = formPage();
        assertEquals(expectedError, form.getFieldErrorText("name"));
        assertTrue(form.isFieldErrorInRed("name"), "Name error must be red");
        assertTrue(form.currentUrl().contains(expectedUrlSuffix));
    }

    @Then("the Category dropdown on the Plant form should list sub-categories and exclude main categories like {string}")
    public void verifyPlantFormCategoryDropdownSubOnly(String excludedMain) {
        List<String> options = formPage().getCategoryDropdownOptionLabels();
        assertTrue(options.contains("Cactus"), "Expected sub-category Cactus");
        assertTrue(options.contains("Leafy"), "Expected sub-category Leafy");
        assertFalse(options.contains(excludedMain), "Main category '" + excludedMain + "' must be excluded");
        assertFalse(options.contains("Outdoor"), "Main category 'Outdoor' must be excluded");
    }

    @Then("the Plant form should display {string} with a Back to Plants button")
    public void verifyPlantNotFoundOnEdit(String expectedMsg) {
        PlantFormPage form = formPage();
        assertTrue(form.isPlantNotFoundDisplayed(), "Expected '" + expectedMsg + "' and Back to Plants button");
    }

    @Then("the browser should return to Plant List and the temporary plant name should remain unchanged")
    public void verifyEditCancelPreservedName() {
        String name = context.get("m3PlantName");
        assertTrue(listPage().currentUrl().endsWith("/admin/plants"), "Expected /admin/plants after Cancel");
        JsonNode found = fixture.findPlantByNameQuiet(name);
        assertNotNull(found, "Original plant name '" + name + "' should remain unchanged");
    }

    @Then("the Plant List delete dialog should ask to delete the temporary plant with Cancel and Delete buttons")
    public void verifyDeleteModalForTempPlant() {
        String name = context.get(UI_PLANT_NAME_KEY);
        PlantListPage page = listPage();
        String modalText = page.getConfirmModalText();
        assertTrue(modalText.contains("Are you sure you want to delete the plant \"" + name + "\"?"),
                "Unexpected modal text: " + modalText);
        assertTrue(page.isConfirmModalCancelAndDeleteVisible());
    }

    @Then("the temporary plant should remain on the Plant List page")
    public void verifyTempPlantRetained() {
        String name = context.get(UI_PLANT_NAME_KEY);
        assertTrue(listPage().getRows().stream().anyMatch(r -> name.equals(r.name())),
                "Cancelled plant should remain in list");
    }

    @Then("the Plant List should display success message {string} and remove the plant")
    public void verifyTempPlantDeleted(String expectedMsg) {
        PlantListPage page = listPage();
        assertEquals(expectedMsg, page.getSuccessAlertText());
        String name = context.get(UI_PLANT_NAME_KEY);
        page.search(name);
        assertEquals(0, page.getRows().size(), "Deleted plant should not appear");
    }

    @Then("the Plant List should display error message {string} and retain the plant")
    public void verifySoldPlantDeleteBlocked(String expectedError) {
        TempSoldPlant sold = context.get("m3SoldPlant");
        PlantListPage page = listPage();
        assertEquals(expectedError, page.getErrorAlertText());
        assertTrue(page.getRows().stream().anyMatch(r -> sold.plantName().equals(r.name())),
                "Sold plant should remain in list");
    }
}
