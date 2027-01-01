package com.itqa.group48.pages.m5_users_dash;

import com.itqa.group48.pages.common.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.ArrayList;
import java.util.List;

/**
 * Page object for the Admin User Management screen (/admin/users).
 */
public class UserManagementPage extends BasePage {

    public record UserRow(
            String username,
            String fullName,
            String email,
            String registeredDate,
            String statusText,
            String statusClass,
            String actionText
    ) {
    }

    public UserManagementPage(Page page) {
        super(page);
    }

    public void open() {
        navigateTo("/admin/users");
        waitForTableReady();
    }

    public void search(String term) {
        page.locator("#search").fill(term);
        waitForUsersUpdate(() -> page.locator("#filter-form [type=submit]").click());
    }

    public void selectStatus(String statusValue) {
        waitForUsersUpdate(() -> page.locator("#status").selectOption(statusValue));
    }

    public String getSelectedStatusValue() {
        return page.locator("#status").inputValue();
    }

    public void clickSortBy(String sortField) {
        waitForUsersUpdate(() -> page.locator("th[data-sort='" + sortField + "'] button").click());
    }

    public void clickDeactivateForUser(String username) {
        Locator row = page.locator("table tbody tr")
                .filter(new Locator.FilterOptions().setHasText(username))
                .first();
        row.locator(".btn-deactivate").click();
        page.locator("[data-testid='confirm-ok']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000)
        );
    }

    public void clickActivateForUser(String username) {
        Locator row = page.locator("table tbody tr")
                .filter(new Locator.FilterOptions().setHasText(username))
                .first();
        waitForUsersUpdate(() -> row.locator(".btn-activate").click());
    }

    public String getConfirmModalText() {
        Locator modal = page.locator(".modal.show, .modal:visible").first();
        modal.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000));
        return modal.innerText().trim();
    }

    public boolean isModalVisible() {
        return page.locator(".modal.show, .modal:visible").count() > 0;
    }

    public boolean isDeactivateModalCancelAndConfirmVisible() {
        return page.locator("[data-testid='confirm-cancel']").isVisible()
                && page.locator("[data-testid='confirm-ok']").isVisible();
    }

    public void cancelDeactivateModal() {
        page.locator("[data-testid='confirm-cancel']").click();
        page.waitForFunction("() => !document.querySelector('body.modal-open, .modal-backdrop, .modal.show')");
        // Bootstrap resolves the dialog after the backdrop disappears. Let pending
        // callbacks start, then re-query the same user to check persisted status.
        page.evaluate("() => new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(() => resolve())))");
        waitForNetworkIdle();
        search(page.locator("#search").inputValue());
    }

    public void confirmDeactivateModal() {
        waitForUsersUpdate(() -> page.locator("[data-testid='confirm-ok']").click());
    }

    public List<String> getHeaderTitles() {
        List<String> headers = new ArrayList<>();
        Locator ths = page.locator("table thead th");
        for (int i = 0; i < ths.count(); i++) {
            headers.add(ths.nth(i).innerText().trim());
        }
        return headers;
    }

    public List<UserRow> getRows() {
        List<UserRow> rows = new ArrayList<>();
        Locator trs = page.locator("table tbody tr");
        int count = trs.count();
        for (int i = 0; i < count; i++) {
            Locator cells = trs.nth(i).locator("td");
            if (cells.count() < 6) {
                continue;
            }
            String username = cells.nth(0).innerText().trim();
            String fullName = cells.nth(1).innerText().trim();
            String email = cells.nth(2).innerText().trim();
            String regDate = cells.nth(3).innerText().trim();

            Locator badge = cells.nth(4).locator(".badge");
            String statusText = badge.count() > 0 ? badge.first().innerText().trim() : cells.nth(4).innerText().trim();
            String statusClass = badge.count() > 0 ? badge.first().getAttribute("class") : "";

            String actionText = cells.nth(5).innerText().trim();
            rows.add(new UserRow(username, fullName, email, regDate, statusText,
                    statusClass == null ? "" : statusClass, actionText));
        }
        return rows;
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

    private void waitForUsersUpdate(Runnable action) {
        // The filter and the old rows stay visible while the next list request is pending.
        page.waitForResponse(response -> response.request().method().equals("GET")
                && response.url().contains("/api/admin/users?"), action);
        waitForNetworkIdle();
        waitForTableReady();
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
