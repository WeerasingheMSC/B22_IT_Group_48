package com.itqa.group48.pages.m2_reg_catalog;

import com.itqa.group48.pages.common.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;

/**
 * Page object for the Client Plant Details screen (/client/plants/{id}).
 */
public class PlantDetailsPage extends BasePage {

    public PlantDetailsPage(Page page) {
        super(page);
    }

    public void open(String plantIdOrValue) {
        navigateTo("/client/plants/" + plantIdOrValue);
    }

    public String getTitle() {
        return page.title();
    }

    public String getBodyText() {
        return page.locator("body").innerText();
    }

    public String getStockBadgeText() {
        Locator badge = page.locator("#stock-badge");
        badge.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000));
        return badge.first().innerText().trim();
    }

    public boolean isBuyButtonVisible() {
        Locator btn = page.locator("#buy-button");
        return btn.count() > 0 && btn.first().isVisible();
    }

    public boolean isBackToCatalogVisible() {
        Locator back = page.locator("#back-to-catalog");
        return back.count() > 0 && back.first().isVisible();
    }

    public void clickBackToCatalog() {
        page.locator("#back-to-catalog").click();
        page.waitForURL(url -> url.contains("/client/plants") && !url.matches(".*/client/plants/\\d+.*"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public void clickBuyAndWaitForLoginRedirect() {
        page.locator("#buy-button").click();
        page.waitForURL(url -> url.contains("/client/login"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public boolean isPlantDetailsCardDisplayed() {
        return page.locator("#buy-button").count() > 0 && page.locator("#buy-button").first().isVisible();
    }
}
