package com.itqa.group48.pages.common;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;

/**
 * Page object for the Client login screen (/client/login).
 */
public class ClientLoginPage extends BasePage {

    public ClientLoginPage(Page page) {
        super(page);
    }

    public void open() {
        navigateTo("/client/login");
    }

    public void loginAs(String username, String password) {
        page.locator("#username").fill(username);
        page.locator("#password").fill(password);
        page.locator("#login-submit").click();
        page.waitForURL(url -> !url.contains("/client/login"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public boolean isOnLoginPage() {
        return page.url().contains("/client/login");
    }
}
