package com.itqa.group48.pages.common;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;

/**
 * Page object for the Admin login screen (/admin/login).
 */
public class AdminLoginPage extends BasePage {

    public AdminLoginPage(Page page) {
        super(page);
    }

    public void open() {
        navigateTo("/admin/login");
    }

    public void loginAs(String username, String password) {
        page.locator("#username").fill(username);
        page.locator("#password").fill(password);
        page.locator("#login-submit").click();
        page.waitForURL(url -> !url.contains("/admin/login"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public boolean isOnLoginPage() {
        return page.url().contains("/admin/login");
    }
}
