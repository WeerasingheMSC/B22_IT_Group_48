package com.itqa.group48.steps.m5_users_dash;

import com.fasterxml.jackson.databind.JsonNode;
import com.itqa.group48.api.ApiClientHelper;
import com.itqa.group48.api.ApiClientHelper.ApiResult;
import com.itqa.group48.api.m5_users_dash.UsersDashFixtureHelper;
import com.itqa.group48.api.m5_users_dash.UsersDashFixtureHelper.TempPlant;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import com.itqa.group48.pages.common.AdminLoginPage;
import com.itqa.group48.pages.common.ClientLoginPage;
import com.itqa.group48.pages.m5_users_dash.AdminDashboardPage;
import com.itqa.group48.pages.m5_users_dash.AdminDashboardPage.DashboardSnapshot;
import com.itqa.group48.pages.m5_users_dash.UserManagementPage;
import com.itqa.group48.pages.m5_users_dash.UserManagementPage.UserRow;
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

import java.text.Collator;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 5 User Management and Dashboard UI scenarios (TC-DASH-UI-01 to 15 plus 11B).
 */
public class UsersDashUiSteps {

    private static final String BASELINE_DASH_KEY = "m5BaselineDash";
    private static final String REG_USERNAME_KEY = "m5RegisteredUsername";
    private static final String CLIENT_CTX_KEY = "m5ClientBrowserContext";
    private static final String CLIENT_PAGE_KEY = "m5ClientPage";
    private static final String TEMP_PLANT_KEY = "m5TempPlant";
    private static final DateTimeFormatter USER_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    private final ScenarioContext context;
    private final ApiClientHelper api;
    private final UsersDashFixtureHelper fixture;

    public UsersDashUiSteps(ScenarioContext context, ApiClientHelper api, UsersDashFixtureHelper fixture) {
        this.context = context;
        this.api = api;
        this.fixture = fixture;
    }

    private UserManagementPage userPage() {
        return new UserManagementPage(context.getPage());
    }

    private AdminDashboardPage dashboardPage() {
        return new AdminDashboardPage(context.getPage());
    }

    private void loginAdmin() {
        AdminLoginPage loginPage = new AdminLoginPage(context.getPage());
        loginPage.open();
        loginPage.loginAs(TestConfig.adminUser(), TestConfig.adminPass());
    }

    @Given("the Admin logs in and opens User Management")
    public void adminLogsInAndOpensUserManagement() {
        loginAdmin();
        userPage().open();
    }

    @Given("the Admin logs in and opens the Admin Dashboard")
    public void adminLogsInAndOpensAdminDashboard() {
        loginAdmin();
        dashboardPage().open();
    }

    @Given("the Admin logs in and records initial counts on the Admin Dashboard")
    @Given("the Admin logs in and records initial sales and revenue on the Admin Dashboard")
    public void adminLogsInAndRecordsDashboardSnapshot() {
        loginAdmin();
        AdminDashboardPage dash = dashboardPage();
        dash.open();
        context.put(BASELINE_DASH_KEY, dash.readSnapshot());
    }

    @Given("at least {int} Client accounts exist in the user admin module")
    public void ensureMinClients(int minCount) {
        fixture.ensureMinimumClients(minCount);
    }

    @Given("a separate Client browser session is logged in as {string} for the user admin module")
    public void openSeparateLoggedInClientSession(String username) {
        BrowserContext clientCtx = context.getBrowser().newContext(
                new Browser.NewContextOptions()
                        .setViewportSize(1360, 900)
                        .setTimezoneId(TestConfig.timezoneId())
        );
        context.addCleanup(clientCtx::close);
        Page clientPage = clientCtx.newPage();
        clientPage.setDefaultTimeout(10000);

        ClientLoginPage clientLogin = new ClientLoginPage(clientPage);
        clientLogin.open();
        clientLogin.loginAs(username, UsersDashFixtureHelper.M5_CLIENT_PASS);
        clientPage.navigate(TestConfig.baseUrl() + "/client/plants");
        clientPage.waitForLoadState(LoadState.DOMCONTENTLOADED);
        clientPage.waitForLoadState(LoadState.NETWORKIDLE);

        context.put(CLIENT_CTX_KEY, clientCtx);
        context.put(CLIENT_PAGE_KEY, clientPage);
    }

    @Given("dedicated client {string} has a historical purchase and is deactivated with cleanup restore in the user admin module")
    public void ensureClientHasPurchaseThenDeactivate(String username) {
        int userId = fixture.ensureClientStatus(username, UsersDashFixtureHelper.M5_CLIENT_EMAIL,
                UsersDashFixtureHelper.M5_CLIENT_PASS, "ACTIVE", true);
        int plantId = fixture.ensurePlantWithRestore("Snake Plant", 12.50, 2);
        fixture.createClientPurchaseWithSaleCleanup(username, UsersDashFixtureHelper.M5_CLIENT_PASS, plantId, 1);
        fixture.deactivateUserQuietly(userId);
    }

    @Given("dedicated clients {string} and {string} exist in the user admin module")
    public void ensureBothWildcardClientsExist(String firstUser, String secondUser) {
        fixture.ensureClientExists(firstUser, UsersDashFixtureHelper.M5_CLIENT_EMAIL, UsersDashFixtureHelper.M5_CLIENT_PASS);
        fixture.ensureClientExists(secondUser, UsersDashFixtureHelper.M5_ALT_EMAIL, UsersDashFixtureHelper.M5_CLIENT_PASS);
    }

    @Given("a temporary plant with quantity {int} exists for the Admin Dashboard low-stock update check")
    public void createTempPlantForLowStockCheck(int initialQty) {
        TempPlant temp = fixture.createTempPlantWithCleanup(initialQty);
        context.put(TEMP_PLANT_KEY, temp);
    }

    @Given("plant {string} is ensured at price {double} with stock at least {int} in the user admin module")
    public void ensurePlantForDashboardSalesCheck(String plantName, double price, int minStock) {
        fixture.ensurePlantWithRestore(plantName, price, minStock);
    }

    @When("the Admin logs in at {string} for the Admin Dashboard")
    public void adminLogsInDirectlyAtLogin(String loginPath) {
        AdminLoginPage login = new AdminLoginPage(context.getPage());
        login.navigateTo(loginPath);
        login.loginAs(TestConfig.adminUser(), TestConfig.adminPass());
        dashboardPage().waitForDashboardReady();
    }

    @When("the Admin searches for {string} on the User Management page")
    public void searchOnUserManagement(String term) {
        userPage().search(term);
    }

    @When("the Admin selects status filter {string} on the User Management page")
    public void selectStatusFilterOnUserManagement(String status) {
        userPage().selectStatus(status);
    }

    @When("the Admin selects status filter {string} and searches {string} on the User Management page")
    public void selectStatusAndSearchOnUserManagement(String status, String term) {
        UserManagementPage page = userPage();
        page.selectStatus(status);
        page.search(term);
    }

    @When("the Admin clicks the Username column header once to sort ascending on the User Management page")
    @When("the Admin clicks the Username column header again to sort descending on the User Management page")
    public void clickUsernameSortHeader() {
        userPage().clickSortBy("username");
    }

    @When("the Admin clicks the Registered Date column header on the User Management page")
    public void clickRegisteredDateSortHeader() {
        userPage().clickSortBy("registeredDate");
    }

    @When("the Admin searches {string} and clicks Deactivate on the User Management page")
    public void searchAndClickDeactivate(String username) {
        UserManagementPage page = userPage();
        page.search(username);
        page.clickDeactivateForUser(username);
    }

    @When("the Admin clicks Cancel in the User Management deactivation dialog")
    public void cancelDeactivationDialog() {
        userPage().cancelDeactivateModal();
    }

    @When("the Admin searches {string} and clicks Activate on the User Management page")
    public void searchAndClickActivate(String username) {
        UserManagementPage page = userPage();
        page.search(username);
        page.clickActivateForUser(username);
    }

    @When("a Guest registers a new unique Client account on the registration page for the user admin module")
    public void guestRegistersNewClientInSeparateSession() {
        String username = fixture.uniqueUsername("dil_");
        context.put(REG_USERNAME_KEY, username);

        try (BrowserContext guestCtx = context.getBrowser().newContext(
                new Browser.NewContextOptions().setTimezoneId(TestConfig.timezoneId()))) {
            Page guestPage = guestCtx.newPage();
            guestPage.setDefaultTimeout(10000);
            guestPage.navigate(TestConfig.baseUrl() + "/client/register");
            guestPage.waitForLoadState(LoadState.NETWORKIDLE);
            guestPage.locator("#fullName").fill("Dilani Wije");
            guestPage.locator("#email").fill(username + "@example.com");
            guestPage.locator("#username").fill(username);
            guestPage.locator("#password").fill(UsersDashFixtureHelper.M5_CLIENT_PASS);
            guestPage.locator("#confirmPassword").fill(UsersDashFixtureHelper.M5_CLIENT_PASS);
            guestPage.locator("#register-submit").click();
            guestPage.waitForURL(url -> url.contains("/client/login"));
            guestPage.waitForLoadState(LoadState.NETWORKIDLE);

            String alertText = guestPage.locator(".alert-success").first().innerText().trim();
            assertEquals("Registration successful. Please log in.", alertText);
        }
    }

    @When("the Admin deactivates {string} on the User Management page")
    public void adminDeactivatesUserOnUi(String username) {
        loginAdmin();
        UserManagementPage page = userPage();
        page.open();
        page.search(username);
        page.clickDeactivateForUser(username);
        page.confirmDeactivateModal();
    }

    @When("an unauthenticated Guest opens the plant catalog in the user admin module")
    public void guestOpensCatalog() {
        context.getPage().navigate(TestConfig.baseUrl() + "/client/plants");
        context.getPage().waitForLoadState(LoadState.DOMCONTENTLOADED);
        context.getPage().waitForLoadState(LoadState.NETWORKIDLE);
    }

    @When("the Admin clicks the View users link on the Admin Dashboard")
    public void clickViewUsersOnDashboard() {
        dashboardPage().clickViewUsersCardLink();
    }

    @When("the Admin deactivates {string} on User Management and updates the temporary plant quantity to {int} in the user admin module")
    public void deactivateUserAndDropPlantStockToZero(String username, int newQty) {
        UserManagementPage users = userPage();
        users.open();
        users.search(username);
        users.clickDeactivateForUser(username);
        users.confirmDeactivateModal();

        TempPlant temp = context.get(TEMP_PLANT_KEY);
        context.getPage().navigate(TestConfig.baseUrl() + "/admin/plants/edit/" + temp.id());
        context.getPage().waitForLoadState(LoadState.DOMCONTENTLOADED);
        context.getPage().waitForLoadState(LoadState.NETWORKIDLE);
        context.getPage().locator("#quantity").fill(String.valueOf(newQty));
        context.getPage().locator("#save-button").click();
        context.getPage().waitForURL(url -> url.contains("/admin/plants") && !url.contains("/edit"));
        context.getPage().waitForLoadState(LoadState.NETWORKIDLE);
    }

    @When("an unauthenticated Guest navigates directly to {string} in the user admin module")
    public void guestNavigatesDirectlyToAdminUrl(String path) {
        context.getPage().navigate(TestConfig.baseUrl() + path);
        context.getPage().waitForLoadState(LoadState.DOMCONTENTLOADED);
        context.getPage().waitForLoadState(LoadState.NETWORKIDLE);
    }

    @When("a Guest attempts to register with inactive username {string} on the registration page for the user admin module")
    public void guestAttemptsRegisterWithInactiveUsername(String inactiveUsername) {
        Page page = context.getPage();
        page.navigate(TestConfig.baseUrl() + "/client/register");
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.locator("#fullName").fill("Nimal Three");
        page.locator("#email").fill("m5reuse_" + (System.currentTimeMillis() % 1000000) + "@example.com");
        page.locator("#username").fill(inactiveUsername);
        page.locator("#password").fill(UsersDashFixtureHelper.M5_CLIENT_PASS);
        page.locator("#confirmPassword").fill(UsersDashFixtureHelper.M5_CLIENT_PASS);
        page.locator("#register-submit").click();
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.locator("#username-error").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000)
        );
    }

    @When("a Client completes a purchase of {int} {string} at {double} for the Admin Dashboard sales check")
    public void clientCompletesPurchaseForDashboardSalesCheck(int qty, String plantName, double price) {
        int plantId = fixture.ensurePlantWithRestore(plantName, price, qty + 1);
        fixture.createClientPurchaseWithSaleCleanup(TestConfig.clientUser(), TestConfig.clientPass(), plantId, qty);
    }

    @Then("the User Management page should list only Client accounts sorted newest first with valid badges and actions")
    public void verifyUserManagementDefaultList() {
        UserManagementPage page = userPage();
        assertTrue(page.currentUrl().contains("/admin/users"));
        List<String> headers = page.getHeaderTitles();
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Username")));
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Full Name")));
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Email")));
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Registered Date")));
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Status")));
        assertTrue(headers.stream().anyMatch(h -> h.startsWith("Action")));

        List<UserRow> rows = page.getRows();
        assertFalse(rows.isEmpty(), "Expected client rows");
        assertTrue(rows.size() <= 10, "Expected at most 10 rows per page");

        LocalDate prevDate = null;
        for (UserRow row : rows) {
            assertFalse("admin".equalsIgnoreCase(row.username()), "Admin must not appear in /admin/users");
            LocalDate parsed = LocalDate.parse(row.registeredDate(), USER_DATE_FORMAT);
            if (prevDate != null) {
                assertFalse(parsed.isAfter(prevDate), "Expected newest first dates, got " + prevDate + " then " + parsed);
            }
            prevDate = parsed;

            if ("Active".equalsIgnoreCase(row.statusText())) {
                assertTrue(row.statusClass().contains("text-bg-success") || row.statusClass().contains("status-active"));
                assertTrue(row.actionText().contains("Deactivate"));
            } else if ("Inactive".equalsIgnoreCase(row.statusText())) {
                assertTrue(row.statusClass().contains("text-bg-secondary") || row.statusClass().contains("status-inactive"));
                assertTrue(row.actionText().contains("Activate"));
            }
        }

        page.search(UsersDashFixtureHelper.M5_CLIENT_USER);
        List<UserRow> inactiveRows = page.getRows();
        assertFalse(inactiveRows.isEmpty(), "Expected inactive m5user_01");
        assertEquals("Inactive", inactiveRows.get(0).statusText());
        assertTrue(inactiveRows.get(0).actionText().contains("Activate"));
    }

    @Then("the User Management table should display users matching {string} including {string}")
    public void verifyUserManagementSearchMatch(String needle, String expectedUser) {
        List<UserRow> rows = userPage().getRows();
        assertFalse(rows.isEmpty(), "Expected matching user rows");
        String lower = needle.toLowerCase(Locale.ROOT);
        boolean found = false;
        for (UserRow row : rows) {
            assertTrue(row.username().toLowerCase(Locale.ROOT).contains(lower)
                            || row.email().toLowerCase(Locale.ROOT).contains(lower),
                    "Row did not match '" + needle + "': " + row);
            if (expectedUser.equalsIgnoreCase(row.username())) {
                found = true;
            }
        }
        assertTrue(found, "Expected '" + expectedUser + "' in User Management search results");
    }

    @Then("the User Management default status filter should be {string}")
    public void verifyDefaultStatusFilter(String expectedStatus) {
        assertEquals(expectedStatus, userPage().getSelectedStatusValue());
    }

    @Then("all displayed rows on the User Management page should have status {string}")
    public void verifyAllRowsHaveStatus(String expectedStatus) {
        List<UserRow> rows = userPage().getRows();
        assertFalse(rows.isEmpty(), "Expected rows with status " + expectedStatus);
        for (UserRow row : rows) {
            assertEquals(expectedStatus, row.statusText(), "Unexpected status in row: " + row);
        }
    }

    @Then("the User Management page should display empty-state message {string} with zero rows")
    public void verifyUserManagementEmptyState(String expectedMsg) {
        UserManagementPage page = userPage();
        assertTrue(page.getBodyText().contains(expectedMsg), "Missing empty message: " + expectedMsg);
        assertEquals(0, page.getRows().size(), "Expected zero user rows");
    }

    // Compare punctuation, digits and letters in linguistic order (e.g. peer_m6 before peer48).
    private int compareUsernames(UserRow left, UserRow right) {
        Collator order = Collator.getInstance(Locale.ENGLISH);
        order.setStrength(Collator.PRIMARY);
        return order.compare(left.username(), right.username());
    }

    @Then("the User Management rows should be sorted alphabetically by Username ascending")
    public void verifyUsernamesSortedAsc() {
        List<UserRow> rows = userPage().getRows();
        assertTrue(rows.size() >= 2);
        for (int i = 1; i < rows.size(); i++) {
            assertTrue(compareUsernames(rows.get(i - 1), rows.get(i)) <= 0,
                    "Usernames not ascending: " + rows);
        }
    }

    @Then("the User Management rows should be sorted alphabetically by Username descending")
    public void verifyUsernamesSortedDesc() {
        List<UserRow> rows = userPage().getRows();
        assertTrue(rows.size() >= 2);
        for (int i = 1; i < rows.size(); i++) {
            assertTrue(compareUsernames(rows.get(i - 1), rows.get(i)) >= 0,
                    "Usernames not descending: " + rows);
        }
    }

    @Then("the User Management rows should reorder by Registered Date")
    public void verifyRegisteredDateReorder() {
        assertTrue(userPage().currentUrl().contains("sortBy=registeredDate")
                || userPage().currentUrl().contains("sortDir=asc"),
                "Expected URL to reflect Registered Date sort, got: " + userPage().currentUrl());
        List<UserRow> rows = userPage().getRows();
        assertTrue(rows.size() >= 2);
        LocalDate prev = null;
        for (UserRow row : rows) {
            LocalDate current = LocalDate.parse(row.registeredDate(), USER_DATE_FORMAT);
            if (prev != null) {
                assertFalse(current.isBefore(prev), "Expected oldest-first chronological order");
            }
            prev = current;
        }
    }

    @Then("the User Management deactivation dialog should display title {string} and message for {string} with Cancel and Deactivate buttons")
    public void verifyDeactivateModalDetails(String expectedTitle, String username) {
        UserManagementPage page = userPage();
        String modalText = page.getConfirmModalText();
        assertTrue(modalText.contains(expectedTitle), "Missing dialog title: " + modalText);
        assertTrue(modalText.contains("Are you sure you want to deactivate " + username + "?"),
                "Unexpected dialog prompt: " + modalText);
        assertTrue(page.isDeactivateModalCancelAndConfirmVisible(), "Cancel and Deactivate buttons must be visible");
    }

    @Then("{string} should remain Active on the User Management page")
    public void verifyUserRemainsActiveAfterCancel(String username) {
        List<UserRow> rows = userPage().getRows();
        UserRow target = rows.stream()
                .filter(r -> username.equalsIgnoreCase(r.username()))
                .findFirst().orElseThrow(() -> new AssertionError(username + " not found"));
        assertEquals("Active", target.statusText(), "Cancelling deactivation should keep user Active");
    }

    @Then("the User Management page should activate {string} immediately with message {string} and no modal")
    public void verifyImmediateActivationWithoutModal(String username, String expectedAlert) {
        UserManagementPage page = userPage();
        assertFalse(page.isModalVisible(), "Activate must not open a confirmation modal");
        assertEquals(expectedAlert, page.getSuccessAlertText());
        UserRow target = page.getRows().stream()
                .filter(r -> username.equalsIgnoreCase(r.username()))
                .findFirst().orElseThrow(() -> new AssertionError(username + " not found"));
        assertEquals("Active", target.statusText());
        assertTrue(target.actionText().contains("Deactivate"));
    }

    @Then("the newly registered Client should appear first in User Management as Active and increment Admin Dashboard client counts by 1")
    public void verifyNewClientSyncedToUsersAndDashboard() {
        String newUser = context.get(REG_USERNAME_KEY);
        DashboardSnapshot before = context.get(BASELINE_DASH_KEY);

        UserManagementPage users = userPage();
        users.open();
        List<UserRow> rows = users.getRows();
        assertFalse(rows.isEmpty());
        assertEquals(newUser, rows.get(0).username(), "Newly registered client should appear first");
        assertEquals("Active", rows.get(0).statusText());
        assertTrue(rows.get(0).actionText().contains("Deactivate"));

        AdminDashboardPage dash = dashboardPage();
        dash.open();
        DashboardSnapshot after = dash.readSnapshot();
        assertEquals(before.totalUsers() + 1, after.totalUsers(), "Total users should increase by 1");
        assertEquals(before.activeUsers() + 1, after.activeUsers(), "Active users should increase by 1");
    }

    @Then("the Client session opening My Purchases should be redirected to login with {string} in the user admin module")
    public void verifyClientSessionTerminatedOnProtectedPage(String expectedMsg) {
        Page clientPage = context.get(CLIENT_PAGE_KEY);
        clientPage.navigate(TestConfig.baseUrl() + "/client/purchases");
        clientPage.waitForURL(url -> url.contains("/client/login"));
        clientPage.waitForLoadState(LoadState.DOMCONTENTLOADED);
        clientPage.waitForLoadState(LoadState.NETWORKIDLE);
        String body = clientPage.locator("body").innerText();
        assertTrue(body.contains(expectedMsg), "Expected inactive session warning '" + expectedMsg + "', got: " + body);
    }

    @And("attempting Client login as {string} with wrong password then valid password should show exact SRS errors in the user admin module")
    public void verifyInactiveClientLoginErrors(String username) {
        Page clientPage = context.get(CLIENT_PAGE_KEY);
        clientPage.locator("#username").fill(username);
        clientPage.locator("#password").fill("WrongPass@123");
        clientPage.waitForResponse("**/api/client/public/auth/login",
                () -> clientPage.locator("#login-submit").click());
        clientPage.waitForLoadState(LoadState.NETWORKIDLE);
        assertTrue(clientPage.locator(".alert-danger").first().innerText().contains("Invalid username or password."));

        clientPage.locator("#username").fill(username);
        clientPage.locator("#password").fill(UsersDashFixtureHelper.M5_CLIENT_PASS);
        clientPage.waitForResponse("**/api/client/public/auth/login",
                () -> clientPage.locator("#login-submit").click());
        clientPage.waitForLoadState(LoadState.NETWORKIDLE);
        assertTrue(clientPage.locator(".alert-danger").first().innerText()
                .contains("Your account is inactive. Please contact support."));
    }

    @Then("the Guest catalog should load normally without requiring login for the user admin module")
    public void verifyGuestCatalogLoadsWithoutLogin() {
        Page page = context.getPage();
        assertTrue(page.url().contains("/client/plants"), "Expected /client/plants, got: " + page.url());
        assertTrue(page.locator("body").innerText().contains("Plant Catalog"));
    }

    @And("the Admin Sales page should retain the historical purchase for {string} in the user admin module")
    public void verifyAdminSalesRetainsDeactivatedClientHistory(String username) {
        loginAdmin();
        Page page = context.getPage();
        page.navigate(TestConfig.baseUrl() + "/admin/sales");
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.locator("#search").fill(username);
        page.locator("#filter-form [type=submit]").click();
        page.waitForLoadState(LoadState.NETWORKIDLE);
        String tableText = page.locator("table tbody").innerText();
        assertTrue(tableText.contains(username), "Expected historical sale for " + username + " in /admin/sales");
    }

    @Then("the User Management table should display {string} and exclude {string}")
    public void verifyUnderscoreLiteralMatch(String expectedUser, String excludedUser) {
        List<UserRow> rows = userPage().getRows();
        assertTrue(rows.stream().anyMatch(r -> expectedUser.equalsIgnoreCase(r.username())),
                "Expected literal underscore match for " + expectedUser);
        assertFalse(rows.stream().anyMatch(r -> excludedUser.equalsIgnoreCase(r.username())),
                "Wildcard '_' must not match " + excludedUser);
    }

    @Then("the Admin Dashboard should be active with four summary cards matching API totals and formatted numbers")
    public void verifyAdminDashboardSummaryAndFormatting() {
        AdminDashboardPage dash = dashboardPage();
        assertTrue(dash.currentUrl().contains("/admin/dashboard"), "Expected /admin/dashboard, got: " + dash.currentUrl());
        assertTrue(dash.isDashboardNavActive(), "Dashboard nav item must be active");
        assertTrue(dash.areAllFourCardLinksVisible(), "All 4 View links must be visible");

        DashboardSnapshot ui = dash.readSnapshot();
        assertTrue(ui.totalRevenueText().matches("[0-9,]+\\.\\d{2}"),
                "Revenue must have 2 decimals and valid thousands formatting: " + ui.totalRevenueText());

        ApiResult apiRes = api.sendQuiet("GET", "/api/admin/dashboard/summary", null, fixture.getAdminToken());
        assertEquals(200, apiRes.status());
        JsonNode data = apiRes.json().path("data");
        assertEquals(data.path("categories").path("mainCategories").asInt(), ui.mainCategories());
        assertEquals(data.path("categories").path("subCategories").asInt(), ui.subCategories());
        assertEquals(data.path("plants").path("total").asInt(), ui.totalPlants());
        assertEquals(data.path("plants").path("lowStock").asInt(), ui.lowStockPlants());
        assertEquals(data.path("sales").path("total").asInt(), ui.totalSales());
        assertEquals(data.path("sales").path("revenue").asDouble(), ui.totalRevenueValue(), 0.01);
        assertEquals(data.path("users").path("total").asInt(), ui.totalUsers());
        assertEquals(data.path("users").path("active").asInt(), ui.activeUsers());
        assertEquals(data.path("users").path("inactive").asInt(), ui.inactiveUsers());
    }

    @Then("the browser should navigate to {string} from the Admin Dashboard")
    public void verifyDashboardNavigationToUsers(String expectedPath) {
        String url = context.getPage().url();
        assertTrue(url.endsWith(expectedPath),
                "Expected View users link to navigate to '" + expectedPath + "', but went to: " + url);
    }

    @Then("returning to the Admin Dashboard should show Active decreased by 1, Inactive increased by 1, and Low stock increased by 1")
    public void verifyDashboardMetricsUpdatedAfterChanges() {
        DashboardSnapshot before = context.get(BASELINE_DASH_KEY);
        AdminDashboardPage dash = dashboardPage();
        dash.open();
        DashboardSnapshot after = dash.readSnapshot();

        assertEquals(before.activeUsers() - 1, after.activeUsers(), "Active users should decrease by 1");
        assertEquals(before.inactiveUsers() + 1, after.inactiveUsers(), "Inactive users should increase by 1");
        assertEquals(before.lowStockPlants() + 1, after.lowStockPlants(), "Low stock plants should increase by 1");
    }

    @Then("the browser should redirect to {string} without exposing Admin Dashboard data")
    @Then("the browser should redirect to {string} without exposing User Management data")
    public void verifyAdminRedirectToLogin(String expectedLoginPath) {
        Page page = context.getPage();
        assertTrue(page.url().contains(expectedLoginPath), "Expected redirect to " + expectedLoginPath + ", got: " + page.url());
        String body = page.locator("body").innerText();
        assertFalse(body.contains("Total revenue"), "Protected dashboard data leaked");
        assertFalse(body.contains("Deactivate"), "Protected user management data leaked");
    }

    @Then("the registration form should display red error {string} for the user admin module")
    public void verifyRegistrationUsernameTakenError(String expectedError) {
        Locator err = context.getPage().locator("#username-error");
        assertEquals(expectedError, err.innerText().trim());
        Object colorObj = err.evaluate("el => window.getComputedStyle(el).color");
        String color = colorObj == null ? "" : colorObj.toString();
        assertTrue(color.contains("220, 53, 69") || color.contains("255, 0, 0") || color.startsWith("rgb(220"),
                "Expected red validation error color, got: " + color);
    }

    @Then("reloading the Admin Dashboard should show total sales increased by {int} and revenue increased by {double} with two decimals")
    public void verifyDashboardSalesAndRevenueIncremented(int salesDelta, double revenueDelta) {
        DashboardSnapshot before = context.get(BASELINE_DASH_KEY);
        AdminDashboardPage dash = dashboardPage();
        dash.open();
        DashboardSnapshot after = dash.readSnapshot();

        assertEquals(before.totalSales() + salesDelta, after.totalSales(), "Total sales did not increment");
        assertEquals(before.totalRevenueValue() + revenueDelta, after.totalRevenueValue(), 0.01,
                "Total revenue did not increment");
        assertTrue(after.totalRevenueText().matches("[0-9,]+\\.\\d{2}"),
                "Revenue must have 2 decimals: " + after.totalRevenueText());
    }
}
