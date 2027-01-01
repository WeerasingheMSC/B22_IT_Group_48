package com.itqa.group48.steps.m6_purchasing;

import com.itqa.group48.api.ApiClientHelper;
import com.itqa.group48.api.m6_purchasing.PurchasingFixtureHelper;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import com.itqa.group48.pages.common.AdminLoginPage;
import com.itqa.group48.pages.common.ClientLoginPage;
import com.itqa.group48.pages.m6_purchasing.BuyPlantPage;
import com.itqa.group48.pages.m6_purchasing.MyPurchasesPage;
import com.itqa.group48.pages.m6_purchasing.MyPurchasesPage.PurchaseRow;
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

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 6 UI scenarios (TC-PURCH-UI-01 to TC-PURCH-UI-15 plus TC-PURCH-UI-02B).
 */
public class PurchasingUiSteps {

    private static final String PLANT_IDS_KEY = "plantIds";
    private static final DateTimeFormatter UI_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private final ScenarioContext context;
    private final ApiClientHelper api;
    private final PurchasingFixtureHelper fixture;

    public PurchasingUiSteps(ScenarioContext context, ApiClientHelper api, PurchasingFixtureHelper fixture) {
        this.context = context;
        this.api = api;
        this.fixture = fixture;
    }

    private BuyPlantPage buyPlantPage() {
        return new BuyPlantPage(context.getPage());
    }

    private MyPurchasesPage myPurchasesPage() {
        return new MyPurchasesPage(context.getPage());
    }

    private ClientLoginPage clientLoginPage() {
        return new ClientLoginPage(context.getPage());
    }

    @Given("the default client logs into the UI")
    public void defaultClientLogsIntoUi() {
        ClientLoginPage loginPage = clientLoginPage();
        loginPage.open();
        loginPage.loginAs(TestConfig.clientUser(), TestConfig.clientPass());
    }

    @Given("the client opens the Buy Plant page for {string}")
    public void openBuyPlantPageForPlant(String plantName) {
        int id = resolvePlantId(plantName);
        buyPlantPage().openDirect(String.valueOf(id));
    }

    @Given("a peer Client {string} with email {string} exists for UI isolation check")
    public void ensurePeerClientForUi(String username, String email) {
        fixture.ensureUiRegisteredClient(username, email, TestConfig.clientPass());
    }

    @Given("the default client purchases {int} unit of {string} and peer {string} purchases {int} unit of {string}")
    public void seedClientAndPeerPurchases(int userQty, String userPlant, String peerUsername, int peerQty, String peerPlant) {
        String userToken = api.loginClient(TestConfig.clientUser(), TestConfig.clientPass());
        String peerToken = api.loginClient(peerUsername, TestConfig.clientPass());
        fixture.createClientPurchase(userToken, resolvePlantId(userPlant), userQty);
        fixture.createClientPurchase(peerToken, resolvePlantId(peerPlant), peerQty);
    }

    @Given("the default client has at least 3 varied purchases across different plants, quantities, and totals")
    public void seedVariedPurchases() {
        fixture.ensureVariedPurchasesForUser();
    }

    @Given("a brand-new client with zero purchases registers and logs into the UI")
    public void registerAndLoginFreshZeroPurchaseClient() {
        String username = "emp48_" + (System.currentTimeMillis() % 1000000);
        String email = username + "@example.com";
        fixture.ensureUiRegisteredClient(username, email, TestConfig.clientPass());
        ClientLoginPage loginPage = clientLoginPage();
        loginPage.open();
        loginPage.loginAs(username, TestConfig.clientPass());
    }

    @Given("the default client purchases {int} units of {string} at the current price")
    @When("the default client purchases {int} more unit of {string} at the updated price and reloads My Purchases")
    public void purchaseViaApiAndOptionalReload(int qty, String plantName) {
        String token = api.loginClient(TestConfig.clientUser(), TestConfig.clientPass());
        fixture.createClientPurchase(token, resolvePlantId(plantName), qty);
        if (context.getPage() != null && context.getPage().url().contains("/client/purchases")) {
            myPurchasesPage().open();
        }
    }

    @Given("an Admin updates {string} price to {double}")
    public void adminUpdatesPlantPrice(String plantName, double newPrice) {
        fixture.ensurePlant(plantName, newPrice, 10);
    }

    @When("the client navigates from the catalog to buy {string}")
    public void navigateFromCatalogToBuy(String plantName) {
        buyPlantPage().openFromCatalog(plantName);
    }

    @When("the client opens the Buy Plant page directly for {string}")
    public void openBuyPlantDirectlyByName(String plantName) {
        int id = resolvePlantId(plantName);
        buyPlantPage().openDirect(String.valueOf(id));
    }

    @When("the client opens the Buy Plant page directly for ID {string}")
    public void openBuyPlantDirectlyById(String rawId) {
        buyPlantPage().openDirect(rawId);
    }

    @When("the client enters quantity {string}")
    public void enterQuantity(String qty) {
        buyPlantPage().enterQuantity(qty);
    }

    @When("the client enters quantity {string} and submits the purchase")
    public void enterQuantityAndSubmitPurchase(String qty) {
        buyPlantPage().enterQuantity(qty);
        buyPlantPage().clickConfirmPurchaseAndWaitForPurchases();
    }

    @When("the client enters quantity {string} and clicks Confirm Purchase")
    public void enterQuantityAndClickConfirm(String qty) {
        buyPlantPage().enterQuantity(qty);
        buyPlantPage().clickConfirmPurchase();
    }

    @When("an Admin sells {int} units of {string} via API in the background")
    public void adminSellsInBackground(int qty, String plantName) {
        fixture.createAdminSale(resolvePlantId(plantName), qty);
    }

    @When("the client clicks Confirm Purchase")
    public void clickConfirmPurchase() {
        buyPlantPage().clickConfirmPurchase();
    }

    @When("the client enters quantity {string} and clicks Cancel")
    public void enterQuantityAndClickCancel(String qty) {
        buyPlantPage().enterQuantity(qty);
        buyPlantPage().clickCancel();
    }

    @When("the client clicks Back to Catalog")
    public void clickBackToCatalog() {
        buyPlantPage().clickBackToCatalog();
    }

    @When("an unauthenticated guest opens {string}")
    public void guestOpensPath(String path) {
        context.getPage().navigate(TestConfig.baseUrl() + path);
        context.getPage().waitForLoadState(LoadState.DOMCONTENTLOADED);
        context.getPage().waitForLoadState(LoadState.NETWORKIDLE);
    }

    @When("the guest logs in as the default client on the login page")
    public void guestLogsInOnLoginPage() {
        clientLoginPage().loginAs(TestConfig.clientUser(), TestConfig.clientPass());
    }

    @When("the client opens My Purchases")
    public void openMyPurchases() {
        myPurchasesPage().open();
    }

    @Then("the Buy Plant page should display plant {string}, unit price {string}, and available stock {string}")
    public void verifyBuyPlantInitialDetails(String plantName, String unitPrice, String stock) {
        BuyPlantPage page = buyPlantPage();
        assertTrue(page.currentUrl().matches(".*/client/plants/\\d+/buy$"),
                "Expected Buy Plant URL, got: " + page.currentUrl());
        context.getPage().locator("body")
                .filter(new Locator.FilterOptions().setHasText(plantName))
                .first()
                .waitFor();
        String body = page.getBodyText();
        assertTrue(body.contains("Buy Plant"), "Missing 'Buy Plant' heading");
        assertTrue(body.contains(plantName), "Missing plant name: " + plantName);
        assertEquals(unitPrice, page.getDisplayedValueAfterLabel("Unit Price"), "Unit Price mismatch");
        assertEquals(stock, page.getDisplayedValueAfterLabel("Available Stock"), "Available Stock mismatch");
    }

    @And("the quantity input should default to {string}, total price should display {string}, and Confirm Purchase and Cancel should be visible")
    public void verifyBuyPlantDefaultQuantityAndButtons(String expectedQty, String expectedTotal) {
        BuyPlantPage page = buyPlantPage();
        assertEquals(expectedQty, page.getQuantityValue(), "Default quantity mismatch");
        assertEquals(expectedTotal, page.getDisplayedValueAfterLabel("Total Price"), "Default total price mismatch");
        assertTrue(page.isConfirmPurchaseVisible(), "Confirm Purchase button should be visible");
        assertTrue(page.isCancelVisible(), "Cancel button should be visible");
    }

    @Then("the displayed Total Price should be {string}")
    public void verifyDisplayedTotalPrice(String expectedTotal) {
        assertEquals(expectedTotal, buyPlantPage().getDisplayedValueAfterLabel("Total Price"),
                "Total Price calculation mismatch");
    }

    @Then("the displayed Total Price should show a dash placeholder")
    public void verifyDisplayedTotalPriceDash() {
        String actual = buyPlantPage().getDisplayedValueAfterLabel("Total Price");
        assertTrue("-".equals(actual) || "\u2013".equals(actual),
                "Expected dash placeholder for Total Price, got: '" + actual + "'");
    }

    @Then("the browser should redirect to My Purchases with success message {string}")
    public void verifyRedirectToMyPurchasesWithMessage(String expectedMsg) {
        MyPurchasesPage page = myPurchasesPage();
        assertTrue(page.currentUrl().contains("/client/purchases"),
                "Expected /client/purchases URL, got: " + page.currentUrl());
        assertEquals(expectedMsg, page.getSuccessAlertText(), "Success alert mismatch");
    }

    @And("the My Purchases table should list {string} with quantity {int}, unit price {string}, and total price {string}")
    public void verifyMyPurchasesTopRow(String plantName, int qty, String unitPrice, String totalPrice) {
        List<PurchaseRow> rows = myPurchasesPage().getTableRows();
        assertFalse(rows.isEmpty(), "Expected at least one purchase row on My Purchases");
        PurchaseRow top = rows.get(0);
        assertEquals(plantName, top.plantName());
        assertEquals(qty, top.quantity());
        assertEquals(unitPrice, top.unitPrice());
        assertEquals(totalPrice, top.totalPrice());
    }

    @And("the Admin sales page should display a sale for {string} with quantity {int} and customer {string}")
    public void verifyAdminSalesPageDisplaysSale(String plantName, int qty, String customer) {
        try (BrowserContext adminCtx = context.getBrowser().newContext(
                new Browser.NewContextOptions()
                        .setViewportSize(1360, 900)
                        .setTimezoneId(TestConfig.timezoneId()))) {
            Page adminPage = adminCtx.newPage();
            adminPage.setDefaultTimeout(10000);
            AdminLoginPage adminLogin = new AdminLoginPage(adminPage);
            adminLogin.open();
            adminLogin.loginAs(TestConfig.adminUser(), TestConfig.adminPass());

            adminPage.navigate(TestConfig.baseUrl() + "/admin/sales");
            adminPage.waitForLoadState(LoadState.DOMCONTENTLOADED);
            adminPage.waitForLoadState(LoadState.NETWORKIDLE);
            try {
                adminPage.locator("table tbody tr")
                        .first()
                        .waitFor(new Locator.WaitForOptions()
                                .setState(WaitForSelectorState.VISIBLE)
                                .setTimeout(5000));
            } catch (Exception ignored) {
                // Fall through to assertion
            }

            String tableText = adminPage.locator("table tbody").innerText();
            assertTrue(tableText.contains(plantName) && tableText.contains(customer)
                            && tableText.contains(String.valueOf(qty)),
                    "Expected /admin/sales to display sale for " + plantName + " qty " + qty + " customer " + customer);
        }
    }

    @And("reopening the Buy Plant page for {string} should show available stock {string}")
    public void verifyReopenedBuyPlantStock(String plantName, String expectedStock) {
        BuyPlantPage page = buyPlantPage();
        page.openDirect(String.valueOf(resolvePlantId(plantName)));
        assertEquals(expectedStock, page.getDisplayedValueAfterLabel("Available Stock"),
                "Available Stock on Buy Plant did not decrease as expected");
    }

    @Then("the Buy Plant page should show out-of-stock banner {string}")
    public void verifyOutOfStockBanner(String expectedText) {
        assertTrue(buyPlantPage().getOutOfStockAlertText().contains(expectedText),
                "Expected out-of-stock alert '" + expectedText + "', got: '"
                        + buyPlantPage().getOutOfStockAlertText() + "'");
    }

    @And("the Confirm Purchase button should be disabled")
    public void verifyConfirmButtonDisabled() {
        assertTrue(buyPlantPage().isConfirmPurchaseDisabled(), "Confirm Purchase should be disabled");
    }

    @Then("the Buy Plant page should display {string} with a Back to Catalog link and hide Confirm Purchase")
    public void verifyPlantNotFound(String expectedHeading) {
        BuyPlantPage page = buyPlantPage();
        assertTrue(page.isPlantNotFoundDisplayed(), "Expected 'Plant not found' and 'Back to Catalog'");
        assertTrue(page.getBodyText().contains(expectedHeading));
        assertFalse(page.isConfirmPurchaseVisible(), "Confirm Purchase should not be visible for missing plant");
    }

    @Then("the browser URL should end with {string}")
    public void verifyUrlEndsWith(String suffix) {
        String url = context.getPage().url();
        assertTrue(url.endsWith(suffix), "Expected URL ending with '" + suffix + "', got: " + url);
    }

    @Then("a red quantity validation error {string} should be displayed on the Buy Plant page")
    public void verifyRedQuantityValidationError(String expectedError) {
        BuyPlantPage page = buyPlantPage();
        String actual = page.getQuantityErrorText();
        assertEquals(expectedError, actual, "Quantity validation error mismatch");
        assertTrue(page.isQuantityErrorDisplayedInRed(), "Quantity validation error should be rendered in red");
        assertTrue(page.currentUrl().contains("/buy"), "Should remain on Buy Plant page after validation error");
    }

    @Then("the Buy Plant page should show error {string}")
    public void verifyBuyPlantError(String expectedError) {
        String actual = buyPlantPage().waitForErrorContaining(expectedError);
        assertTrue(actual.contains(expectedError),
                "Expected error '" + expectedError + "', got: '" + actual + "'");
        assertTrue(buyPlantPage().currentUrl().contains("/buy"), "Should stay on Buy Plant page on error");
    }

    @And("the Buy Plant page should refresh Available Stock to {string}")
    public void verifyRefreshedAvailableStock(String expectedStock) {
        assertEquals(expectedStock, buyPlantPage().getDisplayedValueAfterLabel("Available Stock"),
                "Expected Available Stock to refresh to " + expectedStock);
    }

    @And("the stock for {string} should remain {int}")
    public void verifyPlantStockUnchanged(String plantName, int expectedStock) {
        assertEquals(expectedStock, fixture.getAdminPlantStock(resolvePlantId(plantName)),
                "Stock changed unexpectedly for " + plantName);
    }

    @Then("the browser should navigate to the Plant Details page for {string}")
    public void verifyNavigatedToPlantDetails(String plantName) {
        int id = resolvePlantId(plantName);
        String url = context.getPage().url();
        assertTrue(url.endsWith("/client/plants/" + id),
                "Expected Plant Details URL /client/plants/" + id + ", got: " + url);
        context.getPage().waitForLoadState(LoadState.NETWORKIDLE);
        context.getPage().locator("body")
                .filter(new Locator.FilterOptions().setHasText(plantName))
                .first()
                .waitFor();
        assertTrue(context.getPage().locator("body").innerText().contains(plantName));
    }

    @Then("the browser should redirect to the Client login page with returnTo {string}")
    public void verifyRedirectToClientLoginWithReturnTo(String expectedReturnTo) {
        String url = context.getPage().url();
        assertTrue(url.contains("/client/login"), "Expected redirect to /client/login, got: " + url);
        assertTrue(url.contains("returnTo="), "Expected returnTo query param in URL: " + url);
        assertTrue(url.contains("returnTo=%2Fclient%2Fpurchases") || url.contains("returnTo=" + expectedReturnTo),
                "Expected returnTo for " + expectedReturnTo + " in URL: " + url);
    }

    @Then("the My Purchases navigation bar should display {string}, {string}, {string}, {string}, and {string}")
    public void verifyNavbarLinks(String brand, String plants, String username, String myPurchases, String logout) {
        String nav = myPurchasesPage().getNavbarText();
        assertTrue(nav.contains(brand), "Navbar missing " + brand);
        assertTrue(nav.contains(plants), "Navbar missing " + plants);
        assertTrue(nav.contains(username), "Navbar missing " + username);
        assertTrue(nav.contains(myPurchases), "Navbar missing " + myPurchases);
        assertTrue(nav.contains(logout), "Navbar missing " + logout);
    }

    @And("the My Purchases summary line and read-only columns should be displayed with Sri Lanka timestamps")
    public void verifyMyPurchasesStructureAndColomboTime() {
        MyPurchasesPage page = myPurchasesPage();
        String summary = page.getSummaryLineText();
        assertFalse(summary.isBlank(), "Expected summary line 'Showing X-Y of Z purchases'");
        assertFalse(page.hasEditOrDeleteActions(), "My Purchases table must be read-only with no edit/cancel actions");

        List<PurchaseRow> rows = page.getTableRows();
        assertFalse(rows.isEmpty(), "Expected purchase rows on My Purchases");
        assertTrue(rows.size() <= 10, "Expected at most 10 rows per page, got " + rows.size());

        PurchaseRow newest = rows.get(0);
        assertTrue(newest.plantHref().matches("/client/plants/\\d+"),
                "Expected plant link /client/plants/{id}, got: " + newest.plantHref());

        LocalDateTime displayedColombo = LocalDateTime.parse(newest.purchaseDate(), UI_DATE_FORMAT);
        ZonedDateTime nowColombo = ZonedDateTime.now(ZoneId.of("Asia/Colombo"));
        long diffMinutes = Math.abs(ChronoUnit.MINUTES.between(displayedColombo, nowColombo.toLocalDateTime()));
        assertTrue(diffMinutes <= 10,
                "Expected Purchase Date in Asia/Colombo time (~" + nowColombo.format(UI_DATE_FORMAT)
                        + "), but UI showed: " + newest.purchaseDate());
    }

    @And("the My Purchases table should not contain peer plant {string}")
    public void verifyPeerPlantAbsent(String peerPlantName) {
        List<PurchaseRow> rows = myPurchasesPage().getTableRows();
        boolean leaked = rows.stream().anyMatch(r -> peerPlantName.equalsIgnoreCase(r.plantName()));
        assertFalse(leaked, "My Purchases leaked peer client's purchase of '" + peerPlantName + "'");
    }

    @Then("sorting by {string} should order rows alphabetically ascending and descending")
    public void verifyAlphabeticalSorting(String sortField) {
        MyPurchasesPage page = myPurchasesPage();
        page.clickColumnSort(sortField);
        List<String> ascNames = page.getTableRows().stream().map(PurchaseRow::plantName).toList();
        assertTrue(ascNames.size() >= 2, "Need at least 2 rows to verify sorting");
        for (int i = 1; i < ascNames.size(); i++) {
            assertTrue(ascNames.get(i - 1).compareToIgnoreCase(ascNames.get(i)) <= 0,
                    "Expected ascending plantName order, found " + ascNames);
        }

        page.clickColumnSort(sortField);
        List<String> descNames = page.getTableRows().stream().map(PurchaseRow::plantName).toList();
        for (int i = 1; i < descNames.size(); i++) {
            assertTrue(descNames.get(i - 1).compareToIgnoreCase(descNames.get(i)) >= 0,
                    "Expected descending plantName order, found " + descNames);
        }
    }

    @And("sorting by {string} should order rows numerically ascending and descending")
    public void verifyNumericSorting(String sortField) {
        MyPurchasesPage page = myPurchasesPage();
        page.clickColumnSort(sortField);
        List<Double> ascVals = extractNumericValues(page.getTableRows(), sortField);
        for (int i = 1; i < ascVals.size(); i++) {
            assertTrue(ascVals.get(i - 1) <= ascVals.get(i),
                    "Expected ascending numeric order for " + sortField + ", found " + ascVals);
        }

        page.clickColumnSort(sortField);
        List<Double> descVals = extractNumericValues(page.getTableRows(), sortField);
        for (int i = 1; i < descVals.size(); i++) {
            assertTrue(descVals.get(i - 1) >= descVals.get(i),
                    "Expected descending numeric order for " + sortField + ", found " + descVals);
        }
    }

    @And("the Unit Price column header should not be sortable")
    public void verifyUnitPriceNotSortable() {
        assertFalse(myPurchasesPage().isUnitPriceSortable(), "Unit Price column header must not have a sort button");
    }

    @Then("the My Purchases page should display the empty-state message and Browse plants button with zero table rows")
    public void verifyEmptyState() {
        MyPurchasesPage page = myPurchasesPage();
        assertTrue(page.isEmptyStateVisible(),
                "Expected empty-state message 'You have not made any purchases yet.' and 'Browse plants' button");
        assertEquals(0, page.getTableRows().size(), "Expected zero table rows for brand-new client");
    }

    @Then("the latest 2-unit {string} purchase row should still display unit price {string} and total price {string}")
    public void verifyHistoricalPurchaseSnapshot(String plantName, String expectedUnit, String expectedTotal) {
        PurchaseRow row = myPurchasesPage().getTableRows().stream()
                .filter(r -> plantName.equalsIgnoreCase(r.plantName()) && r.quantity() == 2)
                .findFirst()
                .orElseThrow(() -> new AssertionError("No 2-unit purchase row found for " + plantName));

        assertEquals(expectedUnit, row.unitPrice(), "Historical unit price mutated after plant price update");
        assertEquals(expectedTotal, row.totalPrice(), "Historical total price mutated after plant price update");
    }

    @Then("the newest row should display unit price {string} and total price {string} while the earlier row remains {string} and {string}")
    public void verifyNewAndOldPriceRows(String newUnit, String newTotal, String oldUnit, String oldTotal) {
        List<PurchaseRow> rows = myPurchasesPage().getTableRows();
        assertTrue(rows.size() >= 2, "Expected at least 2 rows");

        PurchaseRow newest = rows.get(0);
        assertEquals(newUnit, newest.unitPrice(), "New purchase should use updated unit price");
        assertEquals(newTotal, newest.totalPrice(), "New purchase should use updated total price");

        PurchaseRow earlierTwoUnit = rows.stream()
                .skip(1)
                .filter(r -> "Snake Plant".equalsIgnoreCase(r.plantName()) && r.quantity() == 2)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Earlier 2-unit Snake Plant purchase not found"));

        assertEquals(oldUnit, earlierTwoUnit.unitPrice());
        assertEquals(oldTotal, earlierTwoUnit.totalPrice());
    }

    private int resolvePlantId(String name) {
        Map<String, Integer> map = context.get(PLANT_IDS_KEY);
        if (map != null && map.containsKey(name)) {
            return map.get(name);
        }
        int id = fixture.ensurePlant(name, 12.50, 10);
        if (map == null) {
            map = new HashMap<>();
            context.put(PLANT_IDS_KEY, map);
        }
        map.put(name, id);
        return id;
    }

    private static List<Double> extractNumericValues(List<PurchaseRow> rows, String sortField) {
        return rows.stream().map(r -> switch (sortField) {
            case "quantity" -> (double) r.quantity();
            case "totalPrice" -> Double.parseDouble(r.totalPrice().replace(",", ""));
            default -> throw new IllegalArgumentException("Unsupported numeric sort field: " + sortField);
        }).toList();
    }
}
