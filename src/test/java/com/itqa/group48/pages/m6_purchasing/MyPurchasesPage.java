package com.itqa.group48.pages.m6_purchasing;

import com.itqa.group48.pages.common.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Page object for the Client My Purchases screen (/client/purchases).
 */
public class MyPurchasesPage extends BasePage {

    private static final Pattern SUMMARY_PATTERN =
            Pattern.compile("Showing\\s+\\d+[-\\u2013]\\d+\\s+of\\s+\\d+\\s+purchases");

    public record PurchaseRow(
            String plantName,
            String plantHref,
            int quantity,
            String unitPrice,
            String totalPrice,
            String purchaseDate
    ) {
    }

    public MyPurchasesPage(Page page) {
        super(page);
    }

    public void open() {
        navigateTo("/client/purchases");
        try {
            page.locator("table tbody tr, a:has-text('Browse plants')")
                    .first()
                    .waitFor(new Locator.WaitForOptions()
                            .setState(WaitForSelectorState.VISIBLE)
                            .setTimeout(5000));
        } catch (Exception ignored) {
            // Proceed to explicit assertions if neither rows nor empty state appear
        }
    }

    public String getSuccessAlertText() {
        Locator alert = page.locator(".alert-success");
        if (alert.count() > 0 && alert.first().isVisible()) {
            return alert.first().innerText().trim();
        }
        return "";
    }

    public String getNavbarText() {
        Locator nav = page.locator("header, nav.navbar, .navbar");
        if (nav.count() > 0) {
            return nav.first().innerText();
        }
        return page.locator("body").innerText();
    }

    public String getBodyText() {
        return page.locator("body").innerText();
    }

    public String getSummaryLineText() {
        Matcher m = SUMMARY_PATTERN.matcher(getBodyText());
        return m.find() ? m.group() : "";
    }

    public void clickColumnSort(String sortField) {
        String beforeUrl = page.url();
        page.locator("th[data-sort='" + sortField + "'] button").click();
        page.waitForURL(url -> !url.equals(beforeUrl));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(150);
    }

    public boolean isUnitPriceSortable() {
        return page.locator("th:has-text('Unit Price') button, th[data-sort='unitPrice'] button").count() > 0;
    }

    public List<PurchaseRow> getTableRows() {
        List<PurchaseRow> rows = new ArrayList<>();
        Locator trs = page.locator("table tbody tr");
        int count = trs.count();
        for (int i = 0; i < count; i++) {
            Locator cells = trs.nth(i).locator("td");
            if (cells.count() < 5) {
                continue;
            }
            Locator plantLink = cells.nth(0).locator("a.plant-link");
            String href = plantLink.count() > 0 ? plantLink.first().getAttribute("href") : "";
            String plantName = cells.nth(0).innerText().trim();
            int qty = Integer.parseInt(cells.nth(1).innerText().trim().replaceAll("[^0-9]", ""));
            String unitPrice = cells.nth(2).innerText().trim();
            String totalPrice = cells.nth(3).innerText().trim();
            String purchaseDate = cells.nth(4).innerText().trim();
            rows.add(new PurchaseRow(plantName, href == null ? "" : href, qty, unitPrice, totalPrice, purchaseDate));
        }
        return rows;
    }

    public boolean hasEditOrDeleteActions() {
        return page.locator("table tbody button, table tbody a:not(.plant-link)").count() > 0;
    }

    public boolean isEmptyStateVisible() {
        String body = getBodyText();
        Locator browseBtn = page.locator("a:has-text('Browse plants')");
        return body.contains("You have not made any purchases yet.")
                && browseBtn.count() > 0
                && browseBtn.first().isVisible();
    }

    public void clickBrowsePlants() {
        page.locator("a:has-text('Browse plants')").first().click();
        page.waitForURL(url -> url.contains("/client/plants"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
    }
}
