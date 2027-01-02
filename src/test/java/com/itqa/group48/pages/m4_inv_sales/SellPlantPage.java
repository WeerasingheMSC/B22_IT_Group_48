package com.itqa.group48.pages.m4_inv_sales;

import com.itqa.group48.pages.common.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.ArrayList;
import java.util.List;

/**
 * Page object for the Admin Sell Plant screen (/admin/sales/new).
 */
public class SellPlantPage extends BasePage {

    public SellPlantPage(Page page) {
        super(page);
    }

    public void open() {
        navigateTo("/admin/sales/new");
        waitForReady();
    }

    public void waitForReady() {
        try {
            page.locator("#plantId, #sell-button")
                    .first()
                    .waitFor(new Locator.WaitForOptions()
                            .setState(WaitForSelectorState.VISIBLE)
                            .setTimeout(5000));
        } catch (Exception ignored) {
            // Proceed to explicit assertions
        }
    }

    public List<String> getSelectablePlantOptions() {
        List<String> options = new ArrayList<>();
        Locator opts = page.locator("#plantId option");
        int count = opts.count();
        for (int i = 0; i < count; i++) {
            String value = opts.nth(i).getAttribute("value");
            String text = opts.nth(i).innerText().trim();
            if (value != null && !value.isBlank()) {
                options.add(text);
            }
        }
        return options;
    }

    public void selectPlantByName(String plantName) {
        Locator opts = page.locator("#plantId option");
        int count = opts.count();
        for (int i = 0; i < count; i++) {
            String text = opts.nth(i).innerText().trim();
            String value = opts.nth(i).getAttribute("value");
            if (value != null && !value.isBlank()
                    && (text.equalsIgnoreCase(plantName) || text.startsWith(plantName + " ("))) {
                page.selectOption("#plantId", value);
                page.waitForTimeout(150);
                return;
            }
        }
        throw new AssertionError("Plant option not found in dropdown for: " + plantName);
    }

    public void enterQuantity(String quantity) {
        page.locator("#quantity").fill(quantity);
        page.waitForTimeout(150);
    }

    public void clickSell() {
        page.locator("#sell-button").click();
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(200);
    }

    public void clickSellAndWaitForSalesList() {
        page.locator("#sell-button").click();
        page.waitForURL(url -> url.contains("/admin/sales") && !url.contains("/new"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(150);
    }

    public void clickCancel() {
        page.locator("a:has-text('Cancel')").first().click();
        page.waitForURL(url -> url.contains("/admin/sales") && !url.contains("/new"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public String getPriceSummaryText() {
        Object result = page.evaluate("""
                () => {
                    const form = document.querySelector('form') || document.body;
                    const lines = form.innerText.split(/\\r?\\n/).map(s => s.trim()).filter(Boolean);
                    return lines.find(l => l.includes('Unit price')) || '';
                }
                """);
        return result == null ? "" : result.toString().trim();
    }

    public String getPlantErrorText() {
        Locator err = page.locator("#plantId-error:visible, #plantId ~ .invalid-feedback:visible");
        if (err.count() > 0) {
            return err.first().innerText().trim();
        }
        return "";
    }

    public String getQuantityErrorText() {
        Locator err = page.locator("#quantity-error:visible, #quantity ~ .invalid-feedback:visible");
        if (err.count() > 0) {
            return err.first().innerText().trim();
        }
        return "";
    }

    public boolean isPlantErrorDisplayedInRed() {
        return isElementRed(page.locator("#plantId-error:visible, #plantId ~ .invalid-feedback:visible").first());
    }

    public boolean isQuantityErrorDisplayedInRed() {
        return isElementRed(page.locator("#quantity-error:visible, #quantity ~ .invalid-feedback:visible").first());
    }

    public boolean isQuantityMarkedInvalid() {
        String cls = page.locator("#quantity").getAttribute("class");
        return cls != null && cls.contains("is-invalid");
    }

    public String getPageAlertErrorText() {
        Locator alert = page.locator(".alert-danger:visible");
        if (alert.count() > 0) {
            return alert.first().innerText().trim();
        }
        return "";
    }

    private static boolean isElementRed(Locator target) {
        if (target.count() == 0 || !target.isVisible()) {
            return false;
        }
        Object colorObj = target.evaluate("el => window.getComputedStyle(el).color");
        String color = colorObj == null ? "" : colorObj.toString();
        return color.contains("220, 53, 69") || color.contains("255, 0, 0") || color.startsWith("rgb(220");
    }
}
