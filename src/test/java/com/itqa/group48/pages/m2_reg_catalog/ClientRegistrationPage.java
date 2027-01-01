package com.itqa.group48.pages.m2_reg_catalog;

import com.itqa.group48.pages.common.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.List;

/**
 * Page object for the Client Registration screen new comment (/client/register).
 */
public class ClientRegistrationPage extends BasePage {

    public ClientRegistrationPage(Page page) {
        super(page);
    }

    public void open() {
        navigateTo("/client/register");
    }

    public void fillForm(String fullName, String email, String username, String password, String confirmPassword) {
        page.locator("#fullName").fill(fullName);
        page.locator("#email").fill(email);
        page.locator("#username").fill(username);
        page.locator("#password").fill(password);
        page.locator("#confirmPassword").fill(confirmPassword);
    }

    public void enterPasswordSamplesAndClear() {
        page.locator("#password").fill("Test1234");
        page.locator("#confirmPassword").fill("Test1234");
        page.locator("#fullName").fill("");
        page.locator("#email").fill("");
        page.locator("#username").fill("");
        page.locator("#password").fill("");
        page.locator("#confirmPassword").fill("");
    }

    public void submit() {
        page.locator("#register-submit").click();
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public void submitAndWaitForLoginRedirect() {
        page.locator("#register-submit").click();
        page.waitForURL(url -> url.contains("/client/login"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public String getHeadingText() {
        return page.locator("h1, h2, h3, .card-title").allInnerTexts().stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .reduce("", (a, b) -> a.isEmpty() ? b : a + " " + b);
    }

    public String getBodyText() {
        return page.locator("body").innerText();
    }

    public String getNavbarText() {
        return page.locator("header.client-navbar:visible").innerText().trim();
    }

    public String getLoginSuccessBannerText() {
        Locator alert = page.locator(".alert-success");
        alert.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000));
        return alert.first().innerText().trim();
    }

    public boolean arePasswordInputsMasked() {
        String passType = page.locator("#password").getAttribute("type");
        String confirmType = page.locator("#confirmPassword").getAttribute("type");
        return "password".equalsIgnoreCase(passType) && "password".equalsIgnoreCase(confirmType);
    }

    public boolean isLoginLinkVisible() {
        Locator link = page.locator("a[href*='/client/login']");
        return link.count() > 0 && link.first().isVisible();
    }

    public String getFieldError(String fieldId) {
        Locator errorEl = page.locator("#" + fieldId + "-error");
        errorEl.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000));
        return errorEl.first().innerText().trim();
    }

    public boolean isFieldErrorRed(String fieldId) {
        Locator errorEl = page.locator("#" + fieldId + "-error");
        Object colorObj = errorEl.first().evaluate("el => window.getComputedStyle(el).color");
        String color = colorObj == null ? "" : colorObj.toString();
        return color.contains("220, 53, 69") || color.contains("255, 0, 0") || color.startsWith("rgb(220");
    }

    public List<String> getAllVisibleValidationErrors() {
        page.locator(".invalid-feedback:visible").first()
                .waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000));
        return page.locator(".invalid-feedback:visible").allInnerTexts().stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public boolean isFormDisplayed() {
        return page.locator("#register-submit").count() > 0 && page.locator("#register-submit").first().isVisible();
    }
}
