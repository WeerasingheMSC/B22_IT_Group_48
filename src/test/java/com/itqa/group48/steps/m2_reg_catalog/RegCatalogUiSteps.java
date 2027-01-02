package com.itqa.group48.steps.m2_reg_catalog;

import com.itqa.group48.api.m2_reg_catalog.CatalogFixtureHelper;
import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import com.itqa.group48.pages.common.ClientLoginPage;
import com.itqa.group48.pages.m2_reg_catalog.ClientRegistrationPage;
import com.itqa.group48.pages.m2_reg_catalog.PlantCatalogPage;
import com.itqa.group48.pages.m2_reg_catalog.PlantDetailsPage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.LoadState;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 2 UI scenarios (Registration, Plant Catalog & Plant Details).
 */
public class RegCatalogUiSteps {

    private static final AtomicInteger UNIQUE_SEQ = new AtomicInteger(200);
    private static final String EXISTING_UI_EMAIL_KEY = "m2ExistingUiEmail";
    private static final String SNAKE_PLANT_ID_KEY = "m2UiSnakePlantId";

    private final ScenarioContext context;
    private final CatalogFixtureHelper fixture;

    public RegCatalogUiSteps(ScenarioContext context, CatalogFixtureHelper fixture) {
        this.context = context;
        this.fixture = fixture;
    }

    private ClientRegistrationPage registrationPage() {
        return new ClientRegistrationPage(context.getPage());
    }

    private PlantCatalogPage catalogPage() {
        return new PlantCatalogPage(context.getPage());
    }

    private PlantDetailsPage detailsPage() {
        return new PlantDetailsPage(context.getPage());
    }

    @Given("a guest opens the client registration page")
    public void guestOpensRegistrationPage() {
        registrationPage().open();
    }

    @Given("the M2 catalog module ensures an existing UI client with email {string}")
    public void ensureExistingUiClientEmail(String email) {
        fixture.ensureRegisteredAccount("m2_seed_ui", email, "Seed UI Client", "Secret@123");
        context.put(EXISTING_UI_EMAIL_KEY, email);
    }

    @Given("the default client logs in for the M2 catalog module UI")
    public void defaultClientLogsInForM2Ui() {
        ClientLoginPage loginPage = new ClientLoginPage(context.getPage());
        loginPage.open();
        loginPage.loginAs(TestConfig.clientUser(), TestConfig.clientPass());
    }

    @Given("the M2 catalog module seeds at least {int} plants for UI testing")
    public void seedCatalogPlantsForUi(int minCount) {
        fixture.ensureMinimumCatalogPlants(minCount);
        context.put(SNAKE_PLANT_ID_KEY, fixture.findPlantIdByName("Snake Plant"));
    }

    @Given("a guest opens the Plant Catalog page")
    public void guestOpensPlantCatalogPage() {
        catalogPage().openCatalog();
    }

    @Given("the client opens the Plant Catalog page for M2 filtering")
    public void clientOpensPlantCatalogPage() {
        catalogPage().openCatalog();
    }

    @When("the guest submits valid unique registration details on the registration page")
    public void guestSubmitsValidUniqueRegistration() {
        String suffix = uniqueSuffix();
        registrationPage().fillForm(
                "Nimal Perera",
                "nimal.ui" + suffix + "@example.com",
                "nimu_" + suffix,
                "Secret@123",
                "Secret@123"
        );
        registrationPage().submitAndWaitForLoginRedirect();
    }

    @When("the guest verifies password masking and submits an empty registration page")
    public void guestVerifiesMaskingAndSubmitsEmptyForm() {
        ClientRegistrationPage page = registrationPage();
        assertTrue(page.getHeadingText().contains("Create an account"),
                "Expected 'Create an account' heading, got: " + page.getHeadingText());
        String body = page.getBodyText();
        assertTrue(body.contains("Full Name *"), "Missing mandatory marker on Full Name");
        assertTrue(body.contains("Email *"), "Missing mandatory marker on Email");
        assertTrue(body.contains("Username *"), "Missing mandatory marker on Username");
        assertTrue(body.contains("Password *"), "Missing mandatory marker on Password");
        assertTrue(body.contains("Confirm Password *"), "Missing mandatory marker on Confirm Password");
        assertTrue(body.contains("4 to 20 characters: letters, numbers and underscores."),
                "Missing Username hint text");
        assertTrue(body.contains("8 to 20 characters, with an uppercase letter, a lowercase letter and a number."),
                "Missing Password hint text");

        page.enterPasswordSamplesAndClear();
        assertTrue(page.arePasswordInputsMasked(), "Password and Confirm Password inputs must use type='password'");
        page.submit();
    }

    @When("the guest submits registration details with Full Name {string}, Email {string}, Username {string}, Password {string}, and Confirm Password {string} on the registration page")
    public void guestSubmitsRegistrationDetails(String fullName, String email, String username,
                                                String password, String confirmPassword) {
        registrationPage().fillForm(fullName, email, username, password, confirmPassword);
        registrationPage().submit();
    }

    @When("the guest submits duplicate username {string} with a unique email on the registration page")
    public void guestSubmitsDuplicateUsernameOnUi(String username) {
        String suffix = uniqueSuffix();
        registrationPage().fillForm(
                "Test Person",
                "dupui." + suffix + "@example.com",
                username,
                "Secret@123",
                "Secret@123"
        );
        registrationPage().submit();
    }

    @When("the guest submits a unique username with uppercase existing email on the registration page")
    public void guestSubmitsUppercaseExistingEmailOnUi() {
        String suffix = uniqueSuffix();
        String existingEmail = context.get(EXISTING_UI_EMAIL_KEY);
        registrationPage().fillForm(
                "Nimal Two UI",
                existingEmail.toUpperCase(),
                "nim2_" + suffix,
                "Secret@123",
                "Secret@123"
        );
        registrationPage().submit();
    }

    @When("the logged-in client navigates directly to the registration page")
    public void loggedInClientNavigatesToRegister() {
        context.getPage().navigate(TestConfig.baseUrl() + "/client/register");
        context.getPage().waitForLoadState(LoadState.DOMCONTENTLOADED);
        context.getPage().waitForLoadState(LoadState.NETWORKIDLE);
    }

    @When("a guest navigates to the Client root path on the Plant Catalog module")
    public void guestNavigatesToClientRoot() {
        catalogPage().openRoot();
    }

    @When("the guest navigates to page {int} of the Plant Catalog")
    public void guestNavigatesToCatalogPage(int pageNumber) {
        catalogPage().goToPage(pageNumber);
    }

    @When("the guest searches {string} on the Plant Catalog page")
    public void guestSearchesOnCatalog(String searchTerm) {
        catalogPage().searchByName(searchTerm);
    }

    @When("the guest resets filters and searches {string} on the Plant Catalog page")
    public void guestResetsAndSearchesOnCatalog(String searchTerm) {
        PlantCatalogPage page = catalogPage();
        page.resetFilters();
        page.searchByName(searchTerm);
    }

    @When("the client selects main category {string} on the Plant Catalog page")
    public void clientSelectsMainCategoryOnCatalog(String mainCategoryName) {
        PlantCatalogPage page = catalogPage();
        assertEquals("All categories", page.getSelectedCategoryText(),
                "Expected default category option 'All categories'");
        List<String> options = page.getCategoryOptionTexts();
        assertTrue(options.contains("All " + mainCategoryName),
                "Expected grouped option 'All " + mainCategoryName + "' in: " + options);

        int catId = fixture.ensureMainCategory(mainCategoryName);
        page.selectCategoryById(catId);
    }

    @When("the client selects sort option {string} on the Plant Catalog page")
    public void clientSelectsSortOnCatalog(String sortValue) {
        catalogPage().selectSort(sortValue);
    }

    @When("the guest clicks plant {string} on the Plant Catalog page")
    public void guestClicksPlantOnCatalog(String plantName) {
        catalogPage().clickPlantName(plantName);
    }

    @When("the guest clicks Back to Catalog on the Plant Details page")
    public void guestClicksBackToCatalog() {
        detailsPage().clickBackToCatalog();
    }

    @When("the guest reopens {string} on the Plant Catalog and clicks Buy on the Plant Details page")
    public void guestReopensDetailsAndClicksBuy(String plantName) {
        catalogPage().clickPlantName(plantName);
        detailsPage().clickBuyAndWaitForLoginRedirect();
    }

    @When("a guest navigates directly to Plant Details ID {string}")
    public void guestOpensPlantDetailsDirect(String plantId) {
        detailsPage().open(plantId);
    }

    @Then("the registration page should redirect to login with banner {string} and guest header")
    public void verifyRedirectToLoginWithGuestHeader(String expectedBanner) {
        ClientRegistrationPage page = registrationPage();
        assertTrue(page.currentUrl().contains("/client/login"),
                "Expected redirect to /client/login, got: " + page.currentUrl());
        assertEquals(expectedBanner, page.getLoginSuccessBannerText(), "Login success banner mismatch");

        String nav = page.getNavbarText();
        assertTrue(nav.contains("QA Training App"), "Navbar missing QA Training App");
        assertTrue(nav.contains("Plants"), "Navbar missing Plants");
        assertTrue(nav.contains("Login"), "Navbar missing Login (user should not be auto-logged in)");
        assertTrue(nav.contains("Register"), "Navbar missing Register");
    }

    @Then("all five registration page inputs should show required errors and login link")
    public void verifyAllFiveRequiredErrorsAndLoginLink() {
        ClientRegistrationPage page = registrationPage();
        assertEquals("Full name is required", page.getFieldError("fullName"));
        assertEquals("Email is required", page.getFieldError("email"));
        assertEquals("Username is required", page.getFieldError("username"));
        assertEquals("Password is required", page.getFieldError("password"));
        assertEquals("Please confirm your password", page.getFieldError("confirmPassword"));

        assertTrue(page.isFieldErrorRed("fullName"), "fullName error should be red");
        assertTrue(page.isFieldErrorRed("email"), "email error should be red");
        assertTrue(page.isFieldErrorRed("username"), "username error should be red");
        assertTrue(page.isFieldErrorRed("password"), "password error should be red");
        assertTrue(page.isFieldErrorRed("confirmPassword"), "confirmPassword error should be red");
        assertTrue(page.isLoginLinkVisible(), "Expected 'Already have an account? Log in' link to be visible");
    }

    @Then("the registration page field {string} should show red error {string} and remain on registration")
    public void verifyFieldErrorOnRegistrationPage(String fieldId, String expectedError) {
        ClientRegistrationPage page = registrationPage();
        assertEquals(expectedError, page.getFieldError(fieldId),
                "Validation error mismatch for field " + fieldId);
        assertTrue(page.isFieldErrorRed(fieldId), "Validation error for " + fieldId + " should be red");
        assertTrue(page.currentUrl().contains("/client/register"),
                "Expected browser to stay on /client/register, got: " + page.currentUrl());
    }

    @Then("the logged-in client should be redirected to the Plant Catalog without showing the registration form")
    public void verifyLoggedInClientRedirectedToCatalog() {
        ClientRegistrationPage page = registrationPage();
        assertTrue(page.currentUrl().contains("/client/plants"),
                "Expected redirect to /client/plants, got: " + page.currentUrl());
        assertFalse(page.isFormDisplayed(), "Registration form must not be displayed to logged-in client");
    }

    @Then("the Plant Catalog should display guest navigation, 12 sorted cards with two-decimal prices, and summary line")
    public void verifyPlantCatalogPageOne() {
        PlantCatalogPage page = catalogPage();
        assertTrue(page.currentUrl().contains("/client/plants"),
                "Expected redirect from /client to /client/plants, got: " + page.currentUrl());

        String nav = page.getNavbarText();
        assertTrue(nav.contains("QA Training App") && nav.contains("Plants")
                && nav.contains("Login") && nav.contains("Register"),
                "Unexpected guest navbar: " + nav);

        String summary = page.getSummaryLineText().replace('\u2013', '-');
        assertTrue(summary.matches("^Showing 1-12 of \\d+ plants$"),
                "Expected 'Showing 1-12 of X plants', got: '" + summary + "'");

        int count = page.getCardCount();
        assertEquals(12, count, "Expected 12 plant cards on page 1");

        List<String> names = page.getCardNames();
        for (int i = 1; i < names.size(); i++) {
            assertTrue(names.get(i - 1).compareToIgnoreCase(names.get(i)) <= 0,
                    "Page 1 cards not sorted by Name ascending: " + names);
        }

        List<String> paths = page.getCardCategoryPaths();
        assertEquals(12, paths.size(), "Every plant card should display 'Main > Sub' category path");

        for (int i = 0; i < count; i++) {
            List<String> lines = page.getCardRawLines(i);
            boolean hasTwoDecimalPrice = lines.stream().anyMatch(l -> l.matches("\\d[\\d,]*\\.\\d{2}"));
            assertTrue(hasTwoDecimalPrice, "Card " + i + " missing two-decimal price: " + lines);
            assertTrue(page.cardHasStockBadgeAndBuyButton(i),
                    "Card " + i + " missing stock badge or Buy button");
        }
    }

    @Then("page 2 of the Plant Catalog should display the remaining plants")
    public void verifyPlantCatalogPageTwo() {
        PlantCatalogPage page = catalogPage();
        assertTrue(page.getCardCount() >= 1, "Expected remaining plants on page 2");
        String summary = page.getSummaryLineText().replace('\u2013', '-');
        /*assertTrue(summary.startsWith("Showing 13-"),
                "Expected page 2 summary starting with 'Showing 13-', got: '" + summary + "'");*/
        assertTrue(summary.startsWith("Showing 13-") || summary.startsWith("Showing 13 of "),
                "Expected page 2 summary starting with 'Showing 13-' or 'Showing 13 of ', got: '" + summary + "'");        
    }

    @Then("the Plant Catalog should display matching plants containing {string} including {string}")
    public void verifyCatalogSearchMatch(String substring, String expectedPlant) {
        List<String> names = catalogPage().getCardNames();
        assertFalse(names.isEmpty(), "Expected matching plant cards for '" + substring + "'");
        for (String name : names) {
            assertTrue(name.toLowerCase().contains(substring.toLowerCase()),
                    "Unexpected card '" + name + "' for search '" + substring + "'");
        }
        assertTrue(names.stream().anyMatch(n -> n.equalsIgnoreCase(expectedPlant)),
                "Expected '" + expectedPlant + "' in results: " + names);
    }

    @Then("the Plant Catalog should display {string} with zero cards and no summary line")
    public void verifyCatalogEmptyState(String emptyMessage) {
        PlantCatalogPage page = catalogPage();
        assertTrue(page.getBodyText().contains(emptyMessage),
                "Expected empty-state message '" + emptyMessage + "'");
        assertEquals(0, page.getCardCount(), "Expected zero plant cards for non-matching search");
        assertEquals("", page.getSummaryLineText(), "Expected summary line to be empty when no plants found");
    }

    @Then("only {string} plants should be shown on the Plant Catalog page")
    public void verifyCatalogShowsOnlyMainCategory(String mainCategoryName) {
        PlantCatalogPage page = catalogPage();
        List<String> paths = page.getCardCategoryPaths();
        assertFalse(paths.isEmpty(), "Expected filtered plants for category " + mainCategoryName);
        for (String path : paths) {
            assertTrue(path.startsWith(mainCategoryName + " > "),
                    "Expected category path starting with '" + mainCategoryName + " > ', got: " + path);
        }
    }

    @Then("the Plant Catalog cards should be ordered by price descending")
    public void verifyCatalogCardsPriceDescending() {
        List<Double> prices = catalogPage().getCardPrices();
        assertTrue(prices.size() >= 2, "Expected at least 2 cards to verify descending price sort");
        for (int i = 1; i < prices.size(); i++) {
            assertTrue(prices.get(i - 1) >= prices.get(i),
                    "Cards not sorted by price descending: " + prices);
        }
    }

    @And("the Plant Catalog should show accurate stock badges for {string}, {string}, {string}, and {string}")
    public void verifyCatalogStockBadges(String zeroPlant, String onePlant, String fourPlant, String fivePlusPlant) {
        PlantCatalogPage page = catalogPage();

        Locator oneCard = page.findCardAcrossPages(onePlant);
        assertEquals("Only 1 left", page.getCardStockBadgeText(oneCard));
        assertTrue(page.getCardStockBadgeClass(oneCard).contains("badge-orange"),
                "Expected orange badge for 1-stock plant");
        assertFalse(page.isCardBuyDisabled(oneCard), "Buy should be enabled for 1-stock plant");

        Locator fourCard = page.findCardAcrossPages(fourPlant);
        assertEquals("Only 4 left", page.getCardStockBadgeText(fourCard));
        assertTrue(page.getCardStockBadgeClass(fourCard).contains("badge-orange"),
                "Expected orange badge for 4-stock plant");
        assertFalse(page.isCardBuyDisabled(fourCard), "Buy should be enabled for 4-stock plant");

        Locator fivePlusCard = page.findCardAcrossPages(fivePlusPlant);
        assertEquals("In Stock", page.getCardStockBadgeText(fivePlusCard));
        assertTrue(page.getCardStockBadgeClass(fivePlusCard).contains("text-bg-success"),
                "Expected green badge for >=5-stock plant");
        assertFalse(page.isCardBuyDisabled(fivePlusCard), "Buy should be enabled for >=5-stock plant");

        Locator zeroCard = page.findCardAcrossPages(zeroPlant);
        assertEquals("Out of Stock", page.getCardStockBadgeText(zeroCard),
                "BUG-004: Zero-stock plant displayed '" + page.getCardStockBadgeText(zeroCard) + "' instead of 'Out of Stock'");
        assertTrue(page.getCardStockBadgeClass(zeroCard).contains("text-bg-danger"),
                "Expected red badge for 0-stock plant");
        assertTrue(page.isCardBuyDisabled(zeroCard), "Buy button should be disabled for 0-stock plant");
    }

    @Then("the Plant Details page should display {string} under {string}, price {string}, and availability")
    public void verifyPlantDetailsContent(String plantName, String categoryPrefix, String expectedPrice) {
        PlantDetailsPage page = detailsPage();
        assertTrue(page.currentUrl().matches(".*/client/plants/\\d+$"),
                "Expected Plant Details URL, got: " + page.currentUrl());
        assertTrue(page.getTitle().startsWith(plantName),
                "Expected page title starting with '" + plantName + "', got: " + page.getTitle());

        String body = page.getBodyText();
        assertTrue(body.contains(plantName), "Missing plant heading: " + plantName);
        assertTrue(body.contains(categoryPrefix), "Missing category prefix: " + categoryPrefix);
        assertTrue(body.contains("Price") && body.contains(expectedPrice),
                "Missing expected price '" + expectedPrice + "' on Plant Details");
        assertTrue(body.contains("Availability"), "Missing Availability label");
        assertEquals("In Stock", page.getStockBadgeText());
        assertTrue(page.isBuyButtonVisible(), "Buy button should be visible");
        assertTrue(page.isBackToCatalogVisible(), "Back to Catalog link should be visible");
    }

    @Then("the Plant Catalog should preserve search term {string} after returning from details")
    public void verifyCatalogPreservesSearchOnBack(String expectedSearch) {
        PlantCatalogPage page = catalogPage();
        assertTrue(page.currentUrl().contains("/client/plants"),
                "Expected /client/plants URL, got: " + page.currentUrl());
        assertEquals(expectedSearch, page.getSearchInputValue(),
                "Expected catalog search filter to be preserved after Back to Catalog");
    }

    @Then("the guest should be redirected to login with returnTo for Plant Details buy page")
    public void verifyGuestBuyRedirectToLogin() {
        String url = context.getPage().url();
        int plantId = context.get(SNAKE_PLANT_ID_KEY);
        assertTrue(url.contains("/client/login"), "Expected redirect to /client/login, got: " + url);
        assertTrue(url.contains("returnTo="), "Expected returnTo parameter in URL: " + url);
        assertTrue(url.contains("%2Fclient%2Fplants%2F" + plantId + "%2Fbuy")
                        || url.contains("/client/plants/" + plantId + "/buy"),
                "Expected returnTo for /client/plants/" + plantId + "/buy in URL: " + url);
    }

    @Then("the Plant Details page should display not found message {string} and {string}")
    public void verifyPlantDetailsNotFound(String heading, String detailMessage) {
        PlantDetailsPage page = detailsPage();
        String body = page.getBodyText();
        assertTrue(body.contains(heading), "Expected '" + heading + "' on not-found page");
        assertTrue(body.contains(detailMessage), "Expected '" + detailMessage + "' on not-found page");
        assertFalse(page.isPlantDetailsCardDisplayed(),
                "Unrelated plant details card / Buy button should not be displayed");
    }

    private String uniqueSuffix() {
        long millisTail = System.currentTimeMillis() % 10000;
        int seq = UNIQUE_SEQ.incrementAndGet() % 10;
        return String.format("%04d%d", millisTail, seq);
    }
}
