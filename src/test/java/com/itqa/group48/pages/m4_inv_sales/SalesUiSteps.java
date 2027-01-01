package com.itqa.group48.pages.m4_inv_sales;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.ApiClientHelper;
import com.itqa.group48.api.m4_inv_sales.SalesFixtureHelper;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import com.itqa.group48.pages.common.AdminLoginPage;
import com.itqa.group48.pages.common.ClientLoginPage;
import com.itqa.group48.pages.m4_inv_sales.SalesListPage;
import com.itqa.group48.pages.m4_inv_sales.SalesListPage.SaleRow;
import com.itqa.group48.pages.m4_inv_sales.SellPlantPage;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 4 Inventory and Sales UI scenarios (TC-SALES-UI-01 to TC-SALES-UI-15 + TC-SALES-UI-09B).
 */
public class SalesUiSteps {

    private static final String PLANT_IDS_KEY = "m4UiPlantIds";
    private static final String SEEDED_SALE_ID_KEY = "m4UiSeededSaleId";
    private static final String INITIAL_ROW_COUNT_KEY = "m4UiInitialRowCount";
    private static final String TODAY_COLOMBO_KEY = "m4UiTodayColombo";
    private static final String STOCK_BEFORE_DELETE_KEY = "m4UiStockBeforeDelete";
    private static final String CLIENT_MATCH_COUNT_BEFORE_KEY = "m4UiClientCountBefore";

    private static final DateTimeFormatter UI_DATE_TIME_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter UI_DAY_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    private final ScenarioContext context;
    private final ApiClientHelper api;
    private final SalesFixtureHelper fixture;

    public SalesUiSteps(ScenarioContext context, ApiClientHelper api, SalesFixtureHelper fixture) {
        this.context = context;
        this.api = api;
        this.fixture = fixture;
    }

    private SalesListPage salesListPage() {
        return new SalesListPage(context.getPage());
    }

    private SellPlantPage sellPlantPage() {
        return new SellPlantPage(context.getPage());
    }

    private AdminLoginPage adminLoginPage() {
        return new AdminLoginPage(context.getPage());
    }

    @Given("the Admin logs into the Sales List page")
    public void adminLogsIntoSalesListPage() {
        AdminLoginPage loginPage = adminLoginPage();
        loginPage.open();
        loginPage.loginAs(TestConfig.adminUser(), TestConfig.adminPass());
        salesListPage().open();
    }

    @Given("the Admin opens the Sell Plant page")
    public void adminOpensSellPlantPage() {
        AdminLoginPage loginPage = adminLoginPage();
        loginPage.open();
        loginPage.loginAs(TestConfig.adminUser(), TestConfig.adminPass());
        sellPlantPage().open();
    }

    @Given("plant {string} is ensured in the sales module UI with price {double} and stock {int}")
    public void ensurePlantForSalesUi(String name, double price, int stock) {
        int id = fixture.ensurePlant(name, price, stock);
        storePlantId(name, id);
    }

    @Given("plant {string} is ensured in the sales module UI with price {double} and stock {int} and registered for restore")
    public void ensurePlantForSalesUiWithRestore(String name, double price, int stock) {
        int id = fixture.ensurePlant(name, price, stock);
        storePlantId(name, id);
        if ("Rose Red".equalsIgnoreCase(name)) {
            fixture.registerPlantRestore(name, 1250.00, 3);
        } else if ("Palm Single".equalsIgnoreCase(name)) {
            fixture.registerPlantRestore(name, 10.00, 1);
        } else {
            fixture.registerPlantRestore(name, 12.50, 10);
        }
    }

    @Given("an Admin sale of {int} units of {string} and a Client purchase of {int} unit of {string} exist in the sales module")
    public void seedAdminAndClientSalesForUi(int adminQty, String adminPlant, int clientQty, String clientPlant) {
        int adminPlantId = resolvePlantId(adminPlant);
        int clientPlantId = resolvePlantId(clientPlant);
        JsonNode adminSale = fixture.createAdminSale(adminPlantId, adminQty);
        JsonNode clientSale = fixture.createClientPurchase(clientPlantId, clientQty);
        fixture.registerSaleCleanup(adminSale.path("id").asInt());
        fixture.registerSaleCleanup(clientSale.path("id").asInt());
    }

    @Given("a fresh Admin sale of {string} is seeded today in Sri Lanka time for the sales module")
    public void seedFreshAdminSaleTodayForUi(String plantName) {
        int plantId = resolvePlantId(plantName);
        JsonNode sale = fixture.createAdminSale(plantId, 1);
        fixture.registerSaleCleanup(sale.path("id").asInt());
        context.put(TODAY_COLOMBO_KEY, fixture.todayColombo());
    }

    @Given("an Admin sale of {int} units of {string} is seeded for the Sales List page")
    public void seedAdminSaleForSalesListPage(int qty, String plantName) {
        int plantId = resolvePlantId(plantName);
        JsonNode sale = fixture.createAdminSale(plantId, qty);
        int saleId = sale.path("id").asInt();
        fixture.registerSaleCleanup(saleId);
        context.put(SEEDED_SALE_ID_KEY, saleId);
    }

    @Given("the Client purchases {int} unit of {string} via API for the Sales List page sync test")
    public void seedClientPurchaseForSyncTest(int qty, String plantName) {
        int plantId = resolvePlantId(plantName);
        JsonNode purchase = fixture.createClientPurchase(plantId, qty);
        int purchaseId = purchase.path("id").asInt();
        fixture.registerSaleCleanup(purchaseId);
        context.put(SEEDED_SALE_ID_KEY, purchaseId);
        context.put(STOCK_BEFORE_DELETE_KEY, fixture.getAdminPlantStock(plantId));
    }

    @Given("the Client session checks {string} quantity {int} on My Purchases before deletion on the Sales List page")
    public void clientChecksPurchaseCountBeforeDeletion(String plantName, int quantity) {
        int count = countClientPurchasesInSeparateBrowser(plantName, quantity);
        assertTrue(count >= 1, "Expected at least 1 purchase for " + plantName + " qty " + quantity + " on /client/purchases");
        context.put(CLIENT_MATCH_COUNT_BEFORE_KEY, count);
    }

    @When("the Admin searches {string} on the Sales List page")
    public void searchOnSalesListPage(String term) {
        salesListPage().search(term);
    }

    @When("the Admin resets filters and searches {string} on the Sales List page")
    public void resetAndSearchOnSalesListPage(String term) {
        SalesListPage page = salesListPage();
        page.clickReset();
        page.search(term);
    }

    @When("the Admin selects Customer Type {string} on the Sales List page")
    public void selectCustomerTypeOnSalesListPage(String customerTypeValue) {
        salesListPage().selectCustomerType(customerTypeValue);
    }

    @When("the Admin filters the Sales List page by today's Sri Lanka date for both Sold from and Sold to")
    public void filterSalesListByTodayColombo() {
        LocalDate today = context.get(TODAY_COLOMBO_KEY);
        if (today == null) {
            today = fixture.todayColombo();
            context.put(TODAY_COLOMBO_KEY, today);
        }
        String isoDate = today.toString();
        salesListPage().filterByDateRange(isoDate, isoDate);
    }

    @When("the Admin enters inverted dates Sold from {string} and Sold to {string} on the Sales List page")
    public void enterInvertedDatesOnSalesListPage(String soldFrom, String soldTo) {
        SalesListPage page = salesListPage();
        context.put(INITIAL_ROW_COUNT_KEY, page.getSaleRows().size());
        page.filterByDateRange(soldFrom, soldTo);
    }

    @When("the Admin clicks Sell Plant on the Sales List page")
    public void clickSellPlantOnSalesListPage() {
        salesListPage().clickSellPlant();
    }

    @When("the Admin selects {string} and enters quantity {string} on the Sell Plant page")
    public void selectPlantAndEnterQuantityOnSellPlantPage(String plantName, String quantity) {
        SellPlantPage page = sellPlantPage();
        page.selectPlantByName(plantName);
        page.enterQuantity(quantity);
    }

    @When("the Admin submits the sale on the Sell Plant page")
    public void submitSaleAndWaitForSalesList() {
        sellPlantPage().clickSellAndWaitForSalesList();
    }

    @When("the Admin selects {string}, enters quantity {string}, and clicks Sell on the Sell Plant page")
    public void selectPlantEnterQtyAndClickSell(String plantName, String quantity) {
        SellPlantPage page = sellPlantPage();
        page.selectPlantByName(plantName);
        page.enterQuantity(quantity);
        page.clickSell();
    }

    @When("the Admin changes quantity to {string} on the Sell Plant page")
    public void changeQuantityOnSellPlantPage(String quantity) {
        sellPlantPage().enterQuantity(quantity);
    }

    @When("the Admin submits empty Plant and Quantity on the Sell Plant page")
    public void submitEmptyFieldsOnSellPlantPage() {
        sellPlantPage().clickSell();
    }

    @When("the Admin selects {string} on the Sell Plant page")
    public void selectPlantOnSellPlantPage(String plantName) {
        sellPlantPage().selectPlantByName(plantName);
    }

    @When("another session sells {int} unit of {string} via API while the Admin is on the Sell Plant page")
    public void sellPlantInBackgroundWhileOnSellPlantPage(int qty, String plantName) {
        fixture.createAdminSale(resolvePlantId(plantName), qty);
    }

    @When("the Admin enters quantity {string} and clicks Sell on the Sell Plant page")
    public void enterQuantityAndClickSell(String quantity) {
        SellPlantPage page = sellPlantPage();
        page.enterQuantity(quantity);
        page.clickSell();
    }

    @When("the Admin clicks Cancel on the Sell Plant page")
    public void clickCancelOnSellPlantPage() {
        sellPlantPage().clickCancel();
    }

    @When("the Admin clicks Delete on the {int}-unit {string} row for {string} on the Sales List page")
    public void clickDeleteOnMatchingSalesRow(int quantity, String plantName, String customer) {
        salesListPage().clickDeleteOnRow(plantName, quantity, customer);
    }

    @When("the Admin cancels the delete confirmation dialog on the Sales List page")
    public void cancelDeleteDialogOnSalesListPage() {
        salesListPage().cancelDeleteDialog();
    }

    @When("the Admin confirms the delete confirmation dialog on the Sales List page")
    public void confirmDeleteDialogOnSalesListPage() {
        salesListPage().confirmDeleteDialog();
    }

    @Then("the Sales List page should show summary line, columns, descending dates, thousands-separated totals, Customer badges, and Sell Plant button")
    public void verifySalesListLayoutAndContent() {
        SalesListPage page = salesListPage();
        assertTrue(page.isSellPlantButtonVisible(), "Sell Plant button must be visible");

        String summary = page.getSummaryLineText();
        assertFalse(summary.isBlank(), "Expected summary line 'Showing X-Y of Z sales'");

        List<String> headers = page.getColumnHeaders();
        assertTrue(headers.stream().anyMatch(h -> h.contains("Plant")), "Missing Plant header");
        assertTrue(headers.stream().anyMatch(h -> h.contains("Quantity")), "Missing Quantity header");
        assertTrue(headers.stream().anyMatch(h -> h.contains("Total price")), "Missing Total price header");
        assertTrue(headers.stream().anyMatch(h -> h.contains("Sold date")), "Missing Sold date header");
        assertTrue(headers.stream().anyMatch(h -> h.contains("Customer")), "Missing Customer header");
        assertTrue(headers.stream().anyMatch(h -> h.contains("Actions")), "Missing Actions header");

        List<SaleRow> rows = page.getSaleRows();
        assertTrue(rows.size() >= 2 && rows.size() <= 10, "Expected 2..10 rows on page 1, got " + rows.size());

        LocalDateTime previousDate = null;
        boolean sawAdminBadge = false;
        boolean sawDefaultClient = false;
        boolean sawThousandsSeparator = false;
        for (SaleRow row : rows) {
            assertTrue(row.totalPrice().matches("\\d{1,3}(,\\d{3})*\\.\\d{2}"),
                    "Invalid totalPrice format: " + row.totalPrice());
            if (row.totalPrice().contains(",")) {
                sawThousandsSeparator = true;
            }
            LocalDateTime parsedDate = LocalDateTime.parse(row.soldDate(), UI_DATE_TIME_FMT);
            if (previousDate != null) {
                assertFalse(parsedDate.isAfter(previousDate),
                        "Rows not sorted by Sold date descending: " + previousDate + " before " + parsedDate);
            }
            previousDate = parsedDate;

            if ("Admin".equals(row.customer())) {
                assertTrue(row.hasAdminBadge(), "Admin row must show grey Admin badge");
                sawAdminBadge = true;
            }
            if (TestConfig.clientUser().equals(row.customer())) {
                sawDefaultClient = true;
            }
            assertTrue(row.hasDeleteButton(), "Each row must have a Delete button");
        }
        assertTrue(sawAdminBadge, "Expected at least one Admin row with grey badge on page 1");
        assertTrue(sawDefaultClient, "Expected at least one Client row for 'user' on page 1");
        assertTrue(sawThousandsSeparator, "Expected at least one thousands-separated total price (e.g. 2,500.00)");
    }

    @Then("all displayed rows on the Sales List page should match {string} case-insensitively")
    public void verifySalesListRowsMatchSearch(String term) {
        List<SaleRow> rows = salesListPage().getSaleRows();
        assertFalse(rows.isEmpty(), "Expected matching rows for '" + term + "'");
        String needle = term.toLowerCase();
        for (SaleRow row : rows) {
            assertTrue(row.plantName().toLowerCase().contains(needle)
                            || row.customer().toLowerCase().contains(needle),
                    "Row did not match '" + term + "': " + row);
        }
    }

    @Then("the default Customer Type filter on the Sales List page should be {string} showing both Admin and Client rows")
    public void verifyDefaultCustomerTypeFilter(String expectedValue) {
        SalesListPage page = salesListPage();
        assertEquals(expectedValue, page.getSelectedCustomerType(), "Default Customer Type mismatch");
        List<SaleRow> rows = page.getSaleRows();
        boolean sawAdmin = rows.stream().anyMatch(r -> "Admin".equals(r.customer()));
        boolean sawClient = rows.stream().anyMatch(r -> !"Admin".equals(r.customer()));
        assertTrue(sawAdmin && sawClient, "Expected both Admin and Client rows under All filter");
    }

    @Then("all displayed rows on the Sales List page should have Customer {string}")
    public void verifyAllRowsHaveCustomer(String expectedCustomer) {
        List<SaleRow> rows = salesListPage().getSaleRows();
        assertFalse(rows.isEmpty(), "Expected rows for customer " + expectedCustomer);
        for (SaleRow row : rows) {
            assertEquals(expectedCustomer, row.customer(), "Unexpected customer in filtered table");
        }
    }

    @Then("all displayed rows on the Sales List page should be Client usernames without {string}")
    public void verifyAllRowsAreClients(String excludedCustomer) {
        List<SaleRow> rows = salesListPage().getSaleRows();
        assertFalse(rows.isEmpty(), "Expected Client rows");
        for (SaleRow row : rows) {
            assertFalse(excludedCustomer.equalsIgnoreCase(row.customer()),
                    "Admin row must not appear under Client filter: " + row);
            assertFalse(row.customer().isBlank(), "Client username must not be blank");
        }
    }

    @Then("all displayed rows on the Sales List page should include both Admin and Client sales again")
    public void verifyAllFilterRestoredBothTypes() {
        List<SaleRow> rows = salesListPage().getSaleRows();
        boolean sawAdmin = rows.stream().anyMatch(r -> "Admin".equals(r.customer()));
        boolean sawClient = rows.stream().anyMatch(r -> !"Admin".equals(r.customer()));
        assertTrue(sawAdmin && sawClient, "Expected both Admin and Client rows after selecting All");
    }

    @Then("the Sales List page should display only sales from today's Sri Lanka calendar day")
    public void verifySalesListShowsOnlyTodayColombo() {
        LocalDate today = context.get(TODAY_COLOMBO_KEY);
        String expectedDayPrefix = today.format(UI_DAY_FMT);
        List<SaleRow> rows = salesListPage().getSaleRows();
        assertFalse(rows.isEmpty(), "Expected at least one sale for Colombo date " + expectedDayPrefix);
        for (SaleRow row : rows) {
            LocalDateTime.parse(row.soldDate(), UI_DATE_TIME_FMT);
            assertTrue(row.soldDate().startsWith(expectedDayPrefix),
                    "Expected Sold date starting with '" + expectedDayPrefix + "', got: " + row.soldDate());
        }
    }

    @Then("the Sales List page should show date validation error {string} and keep existing rows")
    public void verifyInvertedDateErrorAndRowsKept(String expectedError) {
        SalesListPage page = salesListPage();
        assertEquals(expectedError, page.getSoldToValidationError(), "Sold to validation error mismatch");
        int beforeCount = context.get(INITIAL_ROW_COUNT_KEY);
        assertTrue(beforeCount > 0, "Expected non-zero rows before invalid filter");
        assertEquals(beforeCount, page.getSaleRows().size(),
                "Existing sales table rows should remain displayed after validation error");
    }

    @Then("sorting by Total price on the Sales List page should reorder rows ascending then descending")
    public void verifyTotalPriceSortingOnSalesListPage() {
        SalesListPage page = salesListPage();

        page.clickSortTotalPrice();
        List<Double> ascTotals = extractTotals(page.getSaleRows());
        assertTrue(ascTotals.size() >= 2, "Need at least 2 rows to verify Total price sorting");
        for (int i = 1; i < ascTotals.size(); i++) {
            assertTrue(ascTotals.get(i - 1) <= ascTotals.get(i),
                    "Expected ascending Total price order, found " + ascTotals);
        }

        page.clickSortTotalPrice();
        List<Double> descTotals = extractTotals(page.getSaleRows());
        for (int i = 1; i < descTotals.size(); i++) {
            assertTrue(descTotals.get(i - 1) >= descTotals.get(i),
                    "Expected descending Total price order, found " + descTotals);
        }
    }

    @Then("the Sales List page should display empty state {string} with zero rows")
    public void verifyEmptyStateOnSalesListPage(String expectedMessage) {
        SalesListPage page = salesListPage();
        assertTrue(page.isEmptyStateVisible(), "Expected empty state '" + expectedMessage + "'");
        assertTrue(page.getBodyText().contains(expectedMessage));
        assertEquals(0, page.getSaleRows().size(), "Expected 0 data rows in empty state");
    }

    @Then("the Sell Plant page dropdown should list only in-stock plants alphabetically including {string} and excluding {string}")
    public void verifySellPlantDropdownOptions(String includedOption, String excludedPlant) {
        SellPlantPage page = sellPlantPage();
        assertTrue(page.currentUrl().endsWith("/admin/sales/new"),
                "Expected URL /admin/sales/new, got: " + page.currentUrl());

        List<String> options = page.getSelectablePlantOptions();
        assertFalse(options.isEmpty(), "Expected at least one in-stock plant option");
        assertTrue(options.contains(includedOption), "Dropdown missing expected option: " + includedOption);
        assertFalse(options.stream().anyMatch(o -> o.startsWith(excludedPlant)),
                "Zero-stock plant must not appear in dropdown: " + excludedPlant);

        String previousPlantName = null;
        for (String option : options) {
            assertTrue(option.matches(".+ \\(Stock: [1-9]\\d*\\)"),
                    "Option must have positive stock label format: " + option);
            String nameOnly = option.substring(0, option.lastIndexOf(" (Stock:")).trim();
            if (previousPlantName != null) {
                assertTrue(previousPlantName.compareToIgnoreCase(nameOnly) <= 0,
                        "Dropdown options not sorted alphabetically: " + options);
            }
            previousPlantName = nameOnly;
        }
    }

    @Then("the Sell Plant page price summary should display unit price {string}, quantity {int}, and total {string}")
    public void verifySellPlantPriceSummary(String unitPrice, int qty, String total) {
        String summary = sellPlantPage().getPriceSummaryText();
        String expected = "Unit price " + unitPrice + " \u00d7 " + qty + " = Total " + total;
        assertEquals(expected, summary, "Price summary mismatch on Sell Plant page");
    }

    @Then("the Sales List page should show success alert {string} and a top row for {string}, quantity {int}, total {string}, and Admin badge")
    public void verifyCreatedSaleOnSalesListPage(String alertText, String plantName, int qty, String totalPrice) {
        SalesListPage page = salesListPage();
        assertTrue(page.currentUrl().contains("/admin/sales") && !page.currentUrl().contains("/new"),
                "Expected redirect to /admin/sales, got: " + page.currentUrl());
        assertEquals(alertText, page.getSuccessAlertText(), "Success alert mismatch");

        List<SaleRow> rows = page.getSaleRows();
        assertFalse(rows.isEmpty(), "Expected new sale row on /admin/sales");
        SaleRow top = rows.get(0);
        assertEquals(plantName, top.plantName());
        assertEquals(qty, top.quantity());
        assertEquals(totalPrice, top.totalPrice());
        assertEquals("Admin", top.customer());
        assertTrue(top.hasAdminBadge(), "Expected grey Admin badge on new Admin sale");
    }

    @And("the Admin Plants page in the sales module should display stock {int} for {string}")
    public void verifyPlantStockOnAdminPlantsPage(int expectedStock, String plantName) {
        int uiStock = salesListPage().readPlantStockFromAdminPlantsPage(plantName);
        assertEquals(expectedStock, uiStock, "Stock mismatch on /admin/plants for " + plantName);
    }

    @Then("the Sell Plant page should display quantity error {string} and keep stock for {string} at {int}")
    public void verifySellPlantQuantityErrorAndStock(String expectedError, String plantName, int expectedStock) {
        SellPlantPage page = sellPlantPage();
        assertTrue(page.currentUrl().contains("/admin/sales/new"), "Should stay on Sell Plant page");
        assertEquals(expectedError, page.getQuantityErrorText(), "Quantity error mismatch");
        assertEquals(expectedStock, fixture.getAdminPlantStock(resolvePlantId(plantName)),
                "Stock changed unexpectedly for " + plantName);
    }

    @Then("the Sell Plant page should clear the invalid stock error on the quantity field")
    public void verifyQuantityErrorClearedOnSellPlantPage() {
        SellPlantPage page = sellPlantPage();
        assertFalse(page.isQuantityMarkedInvalid(),
                "Expected #quantity to clear 'is-invalid' after correcting to valid quantity, but error remained: "
                        + page.getQuantityErrorText());
        assertEquals("", page.getQuantityErrorText(), "Expected #quantity-error to clear when corrected");
    }

    @Then("the Sell Plant page should show red validation errors {string} and {string}")
    public void verifyRequiredErrorsInRedOnSellPlantPage(String plantErr, String qtyErr) {
        SellPlantPage page = sellPlantPage();
        assertEquals(plantErr, page.getPlantErrorText(), "Plant validation error mismatch");
        assertEquals(qtyErr, page.getQuantityErrorText(), "Quantity validation error mismatch");
        assertTrue(page.isPlantErrorDisplayedInRed(), "Plant error must be rendered in red");
        assertTrue(page.isQuantityErrorDisplayedInRed(), "Quantity error must be rendered in red");
    }

    @Then("the Sell Plant page should show red quantity validation error {string} and keep stock for {string} at {int}")
    public void verifyRedQuantityErrorAndStockOnSellPlantPage(String expectedError, String plantName, int expectedStock) {
        SellPlantPage page = sellPlantPage();
        assertEquals(expectedError, page.getQuantityErrorText(), "Quantity validation error mismatch");
        assertTrue(page.isQuantityErrorDisplayedInRed(), "Quantity validation error must be rendered in red");
        assertEquals(expectedStock, fixture.getAdminPlantStock(resolvePlantId(plantName)),
                "Stock changed unexpectedly for " + plantName);
    }

    @Then("the Sell Plant page should show out-of-stock alert {string}, remove {string} from the dropdown, and keep stock at {int}")
    public void verifyConcurrentOutOfStockAlertAndDropdownReload(String expectedAlert, String plantName, int expectedStock) {
        SellPlantPage page = sellPlantPage();
        assertEquals(expectedAlert, page.getPageAlertErrorText(), "Out-of-stock alert mismatch");
        List<String> options = page.getSelectablePlantOptions();
        assertFalse(options.stream().anyMatch(o -> o.startsWith(plantName + " (") || o.equalsIgnoreCase(plantName)),
                "Sold-out plant '" + plantName + "' should be removed from reloaded dropdown: " + options);
        assertEquals(expectedStock, fixture.getAdminPlantStock(resolvePlantId(plantName)),
                "Stock should remain " + expectedStock);
    }

    @Then("the browser should be on the Sales List page with no sale created and stock for {string} at {int}")
    public void verifyCancelReturnedToSalesList(String plantName, int expectedStock) {
        SalesListPage page = salesListPage();
        assertTrue(page.currentUrl().endsWith("/admin/sales"),
                "Expected URL ending /admin/sales, got: " + page.currentUrl());
        assertEquals("", page.getSuccessAlertText(), "No success alert should appear on Cancel");
        assertEquals(expectedStock, fixture.getAdminPlantStock(resolvePlantId(plantName)),
                "Stock changed unexpectedly after Cancel");
    }

    @Then("the Sales List page should show delete confirmation for {int} units of {string} to {string} with Cancel and Delete buttons")
    public void verifyDeleteConfirmationModal(int qty, String plantName, String customer) {
        SalesListPage page = salesListPage();
        String expectedPrompt = "Are you sure you want to delete the sale of " + qty
                + " \u00d7 \"" + plantName + "\" to " + customer + "? The quantity will be returned to stock.";
        String actualText = page.getConfirmDialogText();
        assertTrue(actualText.contains(expectedPrompt),
                "Confirmation text mismatch. Expected '" + expectedPrompt + "' inside '" + actualText + "'");
        assertTrue(page.areConfirmDialogButtonsVisible(), "Cancel and Delete buttons must be visible");
    }

    @And("the {int}-unit {string} row for {string} should still exist on the Sales List page with stock at {int}")
    public void verifyRowKeptAfterCancelDelete(int qty, String plantName, String customer, int expectedStock) {
        List<SaleRow> rows = salesListPage().getSaleRows();
        boolean found = rows.stream().anyMatch(r ->
                plantName.equalsIgnoreCase(r.plantName())
                        && r.quantity() == qty
                        && customer.equalsIgnoreCase(r.customer()));
        assertTrue(found, "Sale row should remain after cancelling delete");
        assertEquals(expectedStock, fixture.getAdminPlantStock(resolvePlantId(plantName)));
    }

    @Then("the Sales List page should show success alert {string} and remove the deleted sale")
    public void verifySaleDeletedSuccessAndRemoved(String expectedAlert) {
        SalesListPage page = salesListPage();
        assertEquals(expectedAlert, page.getSuccessAlertText(), "Delete success alert mismatch");
        int deletedId = context.get(SEEDED_SALE_ID_KEY);
        assertFalse(fixture.saleExists(deletedId),
                "Deleted sale ID " + deletedId + " still exists in backend");
    }

    @And("reloading Client My Purchases in the sales module should remove the deleted {string} quantity {int} purchase and stock should increase by 1")
    public void verifyClientMyPurchasesRemovedAndStockIncreased(String plantName, int quantity) {
        int beforeCount = context.get(CLIENT_MATCH_COUNT_BEFORE_KEY);
        int afterCount = countClientPurchasesInSeparateBrowser(plantName, quantity);
        assertEquals(beforeCount - 1, afterCount,
                "Expected Client My Purchases count for " + plantName + " qty " + quantity + " to decrease by 1");

        int stockBefore = context.get(STOCK_BEFORE_DELETE_KEY);
        int uiStockAfter = salesListPage().readPlantStockFromAdminPlantsPage(plantName);
        assertEquals(stockBefore + 1, uiStockAfter,
                "Expected " + plantName + " stock to increase by 1 after deleting Client purchase");
    }

    private int countClientPurchasesInSeparateBrowser(String plantName, int quantity) {
        try (BrowserContext clientCtx = context.getBrowser().newContext(
                new Browser.NewContextOptions()
                        .setViewportSize(1360, 900)
                        .setTimezoneId(TestConfig.timezoneId()))) {
            Page clientPage = clientCtx.newPage();
            clientPage.setDefaultTimeout(10000);

            ClientLoginPage login = new ClientLoginPage(clientPage);
            login.open();
            login.loginAs(TestConfig.clientUser(), TestConfig.clientPass());

            clientPage.navigate(TestConfig.baseUrl() + "/client/purchases?size=100");
            clientPage.waitForLoadState(LoadState.DOMCONTENTLOADED);
            clientPage.waitForLoadState(LoadState.NETWORKIDLE);
            try {
                clientPage.locator("table tbody tr, a:has-text('Browse plants')")
                        .first()
                        .waitFor(new Locator.WaitForOptions()
                                .setState(WaitForSelectorState.VISIBLE)
                                .setTimeout(5000));
            } catch (Exception ignored) {
                // Handle empty table
            }

            int matches = 0;
            Locator trs = clientPage.locator("table tbody tr");
            for (int i = 0; i < trs.count(); i++) {
                Locator cells = trs.nth(i).locator("td");
                if (cells.count() < 2) {
                    continue;
                }
                String rowPlant = cells.nth(0).innerText().trim();
                int rowQty = Integer.parseInt(cells.nth(1).innerText().trim().replaceAll("[^0-9]", ""));
                if (plantName.equalsIgnoreCase(rowPlant) && rowQty == quantity) {
                    matches++;
                }
            }
            return matches;
        }
    }

    private void storePlantId(String name, int id) {
        Map<String, Integer> map = context.get(PLANT_IDS_KEY);
        if (map == null) {
            map = new HashMap<>();
            context.put(PLANT_IDS_KEY, map);
        }
        map.put(name, id);
    }

    private int resolvePlantId(String name) {
        Map<String, Integer> map = context.get(PLANT_IDS_KEY);
        if (map != null && map.containsKey(name)) {
            return map.get(name);
        }
        int id = fixture.ensurePlant(name, 12.50, 10);
        storePlantId(name, id);
        return id;
    }

    private static List<Double> extractTotals(List<SaleRow> rows) {
        return rows.stream()
                .map(r -> Double.parseDouble(r.totalPrice().replace(",", "")))
                .toList();
    }
}
