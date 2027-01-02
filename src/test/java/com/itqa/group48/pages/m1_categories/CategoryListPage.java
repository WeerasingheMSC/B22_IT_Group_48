package com.itqa.group48.pages.m1_categories;

import com.itqa.group48.pages.common.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.SelectOption;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.ArrayList;
import java.util.List;

/**
 * Page object for the Admin Category List screen (/admin/categories).
 */
public class CategoryListPage extends BasePage {

    public record CategoryRow(int id, String name, String parent) {
    }

    public CategoryListPage(Page page) {
        super(page);
    }

    public void open() {
        navigateTo("/admin/categories");
        waitForTableReady();
    }

    public void openViaSidebar() {
        page.locator("nav a:has-text('Categories'), .nav-link:has-text('Categories')").first().click();
        page.waitForURL(url -> url.contains("/admin/categories"));
        waitForNetworkIdle();
        waitForTableReady();
    }

    public void clickAddCategory() {
        page.locator("a:has-text('Add Category')").first().click();
        page.waitForURL(url -> url.contains("/admin/categories/add"));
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

    public void clickReset() {
        page.locator("#reset-filters").click();
        page.waitForURL(url -> url.endsWith("/admin/categories"));
        waitForNetworkIdle();
        waitForTableReady();
    }

    public void selectParentFilterByLabel(String parentLabel) {
        page.locator("#parentId").selectOption(new SelectOption().setLabel(parentLabel));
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

    public boolean goToLastPageIfPresent() {
        Locator pageItems = page.locator("#pagination .page-item a, #pagination .page-item button");
        int count = pageItems.count();
        Locator targetPage = null;
        int maxPage = 1;
        for (int i = 0; i < count; i++) {
            String text = pageItems.nth(i).innerText().trim();
            if (text.matches("\\d+")) {
                int num = Integer.parseInt(text);
                if (num > maxPage) {
                    maxPage = num;
                    targetPage = pageItems.nth(i);
                }
            }
        }
        if (targetPage != null && maxPage > 1) {
            targetPage.click();
            waitForNetworkIdle();
            waitForTableReady();
            return true;
        }
        return false;
    }

    public void clickDeleteForCategory(String categoryName) {
        Locator row = page.locator("table tbody tr")
                .filter(new Locator.FilterOptions().setHasText(categoryName))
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

    public String getNavbarBrandText() {
        return page.locator(".navbar-brand, header a").first().innerText().trim();
    }

    public boolean isCategoriesNavActive() {
        Locator link = page.locator("a.nav-link.active:has-text('Categories')");
        return link.count() > 0 && link.first().isVisible();
    }

    public boolean isAddCategoryVisible() {
        return page.locator("a:has-text('Add Category')").first().isVisible();
    }

    public boolean isPaginationVisible() {
        return page.locator("#pagination").count() > 0 && page.locator("#pagination").first().isVisible();
    }

    public String getSearchInputValue() {
        return page.locator("#search").inputValue();
    }

    public List<String> getHeaderTitles() {
        List<String> headers = new ArrayList<>();
        Locator ths = page.locator("table thead th");
        for (int i = 0; i < ths.count(); i++) {
            headers.add(ths.nth(i).innerText().trim());
        }
        return headers;
    }

    public List<CategoryRow> getRows() {
        List<CategoryRow> rows = new ArrayList<>();
        Locator trs = page.locator("table tbody tr");
        int count = trs.count();
        for (int i = 0; i < count; i++) {
            Locator cells = trs.nth(i).locator("td");
            if (cells.count() < 4) {
                continue;
            }
            int id = Integer.parseInt(cells.nth(0).innerText().trim().replaceAll("[^0-9]", ""));
            String name = cells.nth(1).innerText().trim();
            String parent = cells.nth(2).innerText().trim();
            rows.add(new CategoryRow(id, name, parent));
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
            if (row.locator("td").count() < 4) {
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
