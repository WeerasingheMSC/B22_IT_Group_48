package com.itqa.group48.pages.m4_inv_sales;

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
 * Page object for the Admin Sales List screen (/admin/sales).
 */
public class SalesListPage extends BasePage {

    private static final Pattern SUMMARY_PATTERN =
            Pattern.compile("Showing\\s+\\d+(?:[-\\u2013]\\d+)?\\s+of\\s+\\d+\\s+sales?");

    public record SaleRow(
            String plantName,
            int quantity,
            String totalPrice,
            String soldDate,
            String customer,
            boolean hasAdminBadge,
            boolean hasDeleteButton
    ) {
    }

    public SalesListPage(Page page) {
        super(page);
    }

    public void open() {
        navigateTo("/admin/sales");
        waitForTableOrState();
    }

    public void waitForTableOrState() {
        try {
            page.locator("table tbody tr, .alert-danger")
                    .first()
                    .waitFor(new Locator.WaitForOptions()
                            .setState(WaitForSelectorState.VISIBLE)
                            .setTimeout(5000));
        } catch (Exception ignored) {
            // Proceed to explicit assertions
        }
    }

    public String getBodyText() {
        return page.locator("body").innerText();
    }

    public String getSummaryLineText() {
        Matcher m = SUMMARY_PATTERN.matcher(getBodyText());
        return m.find() ? m.group() : "";
    }

    public List<String> getColumnHeaders() {
        List<String> headers = new ArrayList<>();
        Locator ths = page.locator("table thead th");
        for (int i = 0; i < ths.count(); i++) {
            headers.add(ths.nth(i).innerText().trim());
        }
        return headers;
    }

    public boolean isSellPlantButtonVisible() {
        Locator btn = page.locator("a[href='/admin/sales/new'], a:has-text('Sell Plant')");
        return btn.count() > 0 && btn.first().isVisible();
    }

    public void clickSellPlant() {
        page.locator("a[href='/admin/sales/new'], a:has-text('Sell Plant')").first().click();
        page.waitForURL(url -> url.contains("/admin/sales/new"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public void search(String term) {
        page.locator("#search").fill(term);
        page.locator("#filter-form [type=submit]").click();
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(150);
    }

    public void clickReset() {
        page.locator("#reset-filters").click();
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(150);
    }

    public String getSelectedCustomerType() {
        return page.locator("#customerType").inputValue();
    }

    public void selectCustomerType(String value) {
        String beforeUrl = page.url();
        page.selectOption("#customerType", value);
        try {
            page.waitForURL(url -> !url.equals(beforeUrl),
                    new Page.WaitForURLOptions().setTimeout(4000));
        } catch (Exception ignored) {
            // Selecting the already-active option may keep the same URL
        }
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(150);
    }

    public void filterByDateRange(String soldFrom, String soldTo) {
        page.locator("#soldFrom").fill(soldFrom);
        page.locator("#soldTo").fill(soldTo);
        page.locator("#filter-form [type=submit]").click();
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(150);
    }

    public String getSoldToValidationError() {
        Locator feedback = page.locator("#soldTo-error:visible, #soldTo ~ .invalid-feedback:visible, .invalid-feedback:visible");
        if (feedback.count() > 0) {
            return feedback.first().innerText().trim();
        }
        return "";
    }

    public void clickSortTotalPrice() {
        String beforeUrl = page.url();
        page.locator("th[data-sort='totalPrice'] button").click();
        page.waitForURL(url -> !url.equals(beforeUrl));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(150);
    }

    public List<SaleRow> getSaleRows() {
        List<SaleRow> rows = new ArrayList<>();
        Locator trs = page.locator("table tbody tr");
        int count = trs.count();
        for (int i = 0; i < count; i++) {
            Locator cells = trs.nth(i).locator("td");
            if (cells.count() < 6) {
                continue;
            }
            String plantName = cells.nth(0).innerText().trim();
            int qty = Integer.parseInt(cells.nth(1).innerText().trim().replaceAll("[^0-9]", ""));
            String totalPrice = cells.nth(2).innerText().trim();
            String soldDate = cells.nth(3).innerText().trim();
            String customer = cells.nth(4).innerText().trim();
            boolean adminBadge = cells.nth(4).locator("span.badge.customer-admin, .badge.text-bg-secondary").count() > 0;
            boolean deleteBtn = cells.nth(5).locator("button.btn-delete").count() > 0;
            rows.add(new SaleRow(plantName, qty, totalPrice, soldDate, customer, adminBadge, deleteBtn));
        }
        return rows;
    }

    public boolean isEmptyStateVisible() {
        return page.locator("table tbody").innerText().contains("No sales found")
                && getSaleRows().isEmpty();
    }

    public String getSuccessAlertText() {
        Locator alert = page.locator(".alert-success:visible");
        if (alert.count() > 0) {
            return alert.first().innerText().trim();
        }
        return "";
    }

    public String getServerErrorAlertText() {
        Locator alert = page.locator(".alert-danger:visible");
        if (alert.count() > 0) {
            return alert.first().innerText().trim();
        }
        return "";
    }

    public boolean isCouldNotLoadTableVisible() {
        return getBodyText().contains("Sales could not be loaded.");
    }

    public void clickDeleteOnRow(String plantName, int quantity, String customer) {
        Locator trs = page.locator("table tbody tr");
        for (int i = 0; i < trs.count(); i++) {
            Locator row = trs.nth(i);
            Locator cells = row.locator("td");
            if (cells.count() < 6) {
                continue;
            }
            String rowPlant = cells.nth(0).innerText().trim();
            int rowQty = Integer.parseInt(cells.nth(1).innerText().trim().replaceAll("[^0-9]", ""));
            String rowCustomer = cells.nth(4).innerText().trim();
            if (plantName.equalsIgnoreCase(rowPlant)
                    && quantity == rowQty
                    && customer.equalsIgnoreCase(rowCustomer)) {
                row.locator("button.btn-delete").click();
                page.locator(".modal.show, [role='dialog']")
                        .first()
                        .waitFor(new Locator.WaitForOptions()
                                .setState(WaitForSelectorState.VISIBLE)
                                .setTimeout(4000));
                return;
            }
        }
        throw new AssertionError("Sale row not found for delete: " + plantName + " qty=" + quantity + " customer=" + customer);
    }

    public String getConfirmDialogText() {
        Locator dialog = page.locator(".modal.show, [role='dialog']").first();
        return dialog.innerText().trim();
    }

    public boolean areConfirmDialogButtonsVisible() {
        return page.locator("[data-testid='confirm-cancel']").isVisible()
                && page.locator("[data-testid='confirm-ok']").isVisible();
    }

    public void cancelDeleteDialog() {
        page.locator("[data-testid='confirm-cancel']").click();
        try {
            page.locator(".modal.show").waitFor(new Locator.WaitForOptions()
                    .setState(WaitForSelectorState.HIDDEN)
                    .setTimeout(4000));
        } catch (Exception ignored) {
            // Modal closed
        }
        page.waitForTimeout(200);
    }

    public void confirmDeleteDialog() {
        page.locator("[data-testid='confirm-ok']").click();
        page.locator(".alert-success:visible, .alert-danger:visible").first().waitFor();
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    /**
     * Navigates to /admin/plants, searches for plantName, and reads its displayed Quantity from the table.
     */
    public int readPlantStockFromAdminPlantsPage(String plantName) {
        navigateTo("/admin/plants");
        page.locator("#search").fill(plantName);
        page.locator("#filter-form [type=submit]").click();
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(150);

        Locator trs = page.locator("table tbody tr");
        for (int i = 0; i < trs.count(); i++) {
            Locator cells = trs.nth(i).locator("td");
            if (cells.count() < 4) {
                continue;
            }
            if (plantName.equalsIgnoreCase(cells.nth(0).innerText().trim())) {
                String qtyText = cells.nth(3).innerText().trim().replaceAll("[^0-9]", "");
                return Integer.parseInt(qtyText);
            }
        }
        throw new AssertionError("Plant '" + plantName + "' not found on /admin/plants");
    }
}
