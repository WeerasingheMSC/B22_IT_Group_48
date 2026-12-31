package com.itqa.group48.pages.common;

import com.itqa.group48.config.TestConfig;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;

/**
 * Base Playwright page object providing common navigation and URL inspection helpers.
 */
public abstract class BasePage {

    protected final Page page;

    protected BasePage(Page page) {
        this.page = page;
    }

    public void navigateTo(String path) {
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        page.navigate(TestConfig.baseUrl() + normalizedPath);
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public String currentUrl() {
        return page.url();
    }
}
