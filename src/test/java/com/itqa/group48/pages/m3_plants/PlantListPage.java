package com.itqa.group48.pages.m3_plants;

import com.itqa.group48.pages.common.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.SelectOption;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.ArrayList;
import java.util.List;

/**
 * Page object for the Admin Plant List screen (/admin/plants).
 */
public class PlantListPage extends BasePage {

    public record PlantRow(
            String name,
            String subCategory,
            String parentCategory,
            String priceText,
            int quantity,
            boolean hasLowBadge
    ) {
        public double numericPrice() {
            return Double.parseDouble(priceText.replace(",", "").trim());
        }
    }

    public PlantListPage(Page page) {
        super(page);
    }

    public void open() {
        navigateTo("/admin/plants");
        waitForTableReady();
    }

    public void openViaSidebar() {
        page.locator("nav a:has-text('Plants'), .nav-link:has-text('Plants')").first().click();
        page.waitForURL(url -> url.contains("/admin/plants"));
        waitForNetworkIdle();
        waitForTableReady();
    }

    public void clickAddPlant() {
        page.locator("a:has-text('Add Plant')").first().click();
        page.waitForURL(url -> url.contains("/admin/plants/add"));
        waitForNetworkIdle();
    }

    public void search(String term) {
        page.locator("#search").fill(term);
        page.waitForResponse(
                res -> res.url().contains("search="),
                () -> page.locator("#filter-form [type=submit]").click()
        );
        waitForNetworkIdle();
        waitForTableReady();
    }

    public void selectCategoryByLabel(String label) {
        page.locator("#categoryId").selectOption(new SelectOption().setLabel(label));
        waitForNetworkIdle();
        waitForTableReady();
    }

    public void selectCategoryById(int categoryId) {
        page.locator("#categoryId").selectOption(String.valueOf(categoryId));
        waitForNetworkIdle();
        waitForTableReady();
    }

    public void clickSortBy(String sortField) {
        String beforeUrl = page.url();
        page.locator("th[data-sort='" + sortField + "'] button").click();
        page.waitForURL(url -> !url.equals(beforeUrl));
        waitForNetworkIdle();
        waitForTableReady();
    }

    public void clickEditForPlant(String plantName) {
        Locator row = page.locator("table tbody tr")
                .filter(new Locator.FilterOptions().setHasText(plantName))
                .first();
        row.locator(".btn-edit").click();
        page.waitForURL(url -> url.contains("/admin/plants/edit/"));
        waitForNetworkIdle();
    }

    public void clickDeleteForPlant(String plantName) {
        Locator row = page.locator("table tbody tr")
                .filter(new Locator.FilterOptions().setHasText(plantName))
                .first();
        row.locator(".btn-delete").click();
        page.locator("[data-testid='confirm-ok']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000)
        );
    }

    public String getConfirmModalText() {
        Locator modal = page.locator(".modal.show, .modal:visible").first();
        modal.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000));
        return modal.innerText().trim();
    }

    public boolean isConfirmModalCancelAndDeleteVisible() {
        return page.locator("[data-testid='confirm-cancel']").isVisible()
                && page.locator("[data-testid='confirm-ok']").isVisible();
    }

    public void cancelDeleteModal() {
        page.locator("[data-testid='confirm-cancel']").click();
        waitForNetworkIdle();
        page.waitForTimeout(200);
    }

    public void confirmDeleteModal() {
        page.locator("[data-testid='confirm-ok']").click();
        page.locator(".alert-success:visible, .alert-danger:visible").first().waitFor();
        waitForNetworkIdle();
        waitForTableReady();
    }

    public boolean isAddPlantVisible() {
        return page.locator("a:has-text('Add Plant')").first().isVisible();
    }

    public List<String> getHeaderTitles() {
        List<String> headers = new ArrayList<>();
        Locator ths = page.locator("table thead th");
        for (int i = 0; i < ths.count(); i++) {
            headers.add(ths.nth(i).innerText().trim());
        }
        return headers;
    }

    public List<PlantRow> getRows() {
        List<PlantRow> rows = new ArrayList<>();
        Locator trs = page.locator("table tbody tr");
        int count = trs.count();
        for (int i = 0; i < count; i++) {
            Locator cells = trs.nth(i).locator("td");
            if (cells.count() < 5) {
                continue;
            }
            String name = cells.nth(0).innerText().trim();
            String[] catLines = cells.nth(1).innerText().trim().split("\\r?\\n");
            String subCat = catLines.length > 0 ? catLines[0].trim() : "";
            String parentCat = catLines.length > 1 ? catLines[1].trim() : "";
            String priceText = cells.nth(2).innerText().trim();

            Locator qtyCell = cells.nth(3);
            boolean hasLow = qtyCell.locator(".badge-low").count() > 0;
            String rawQtyText = qtyCell.innerText().replace("Low", "").trim();
            int quantity = Integer.parseInt(rawQtyText.replaceAll("[^0-9]", ""));

            rows.add(new PlantRow(name, subCat, parentCat, priceText, quantity, hasLow));
        }
        return rows;
    }

    public boolean everyRowHasEditAndDeleteButtons() {
        Locator trs = page.locator("table tbody tr");
        int count = trs.count();
        if (count == 0) {
            return false;
        }
        for (int i = 0; i < count; i++) {
            Locator row = trs.nth(i);
            if (row.locator("td").count() < 5) {
                continue;
            }
            if (row.locator(".btn-edit").count() == 0 || row.locator(".btn-delete").count() == 0) {
                return false;
            }
        }
        return true;
    }

    public String getBodyText() {
        return page.locator("body").innerText();
    }

    public String getSuccessAlertText() {
        Locator alert = page.locator(".alert-success:visible");
        if (alert.count() > 0) {
            return alert.first().innerText().trim();
        }
        return "";
    }

    public String getErrorAlertText() {
        Locator alert = page.locator(".alert-danger:visible");
        if (alert.count() > 0) {
            return alert.first().innerText().trim();
        }
        return "";
    }

    private void waitForNetworkIdle() {
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    private void waitForTableReady() {
        try {
            page.locator("table tbody tr, #filter-form")
                    .first()
                    .waitFor(new Locator.WaitForOptions()
                            .setState(WaitForSelectorState.VISIBLE)
                            .setTimeout(5000));
        } catch (Exception ignored) {
            // Fall through to assertions
        }
    }
}
