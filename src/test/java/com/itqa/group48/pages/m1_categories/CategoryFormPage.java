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
 * Page object for the Admin Add/Edit Category form (/admin/categories/add and /admin/categories/edit/{id}).
 */
public class CategoryFormPage extends BasePage {

    public CategoryFormPage(Page page) {
        super(page);
    }

    public void openAdd() {
        navigateTo("/admin/categories/add");
        waitForFormReady();
    }

    public void openEdit(int categoryId) {
        navigateTo("/admin/categories/edit/" + categoryId);
        waitForFormReady();
    }

    public void enterName(String name) {
        page.locator("#name").fill(name);
    }

    public void selectParentByLabel(String label) {
        page.locator("#parentId").selectOption(new SelectOption().setLabel(label));
    }

    public void clearParentSelection() {
        page.locator("#parentId").selectOption("");
    }

    public void clickSaveExpectingRedirect() {
        page.locator("#save-button").click();
        page.waitForURL(url -> url.endsWith("/admin/categories") || url.contains("/admin/categories?"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public void clickSaveExpectingError() {
        page.locator("#save-button").click();
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        try {
            page.locator(".invalid-feedback:visible, .alert-danger:visible")
                    .first()
                    .waitFor(new Locator.WaitForOptions()
                            .setState(WaitForSelectorState.VISIBLE)
                            .setTimeout(5000));
        } catch (Exception ignored) {
            // Fall through to explicit assertions
        }
    }

    public String getNameErrorText() {
        Locator err = page.locator("#name-error");
        if (err.count() > 0 && err.first().isVisible()) {
            return err.first().innerText().trim();
        }
        return "";
    }

    public boolean isNameErrorInRed() {
        return isElementTextRed(page.locator("#name-error"));
    }

    public String getParentErrorText() {
        Locator err = page.locator("#parentId-error");
        if (err.count() > 0 && err.first().isVisible()) {
            return err.first().innerText().trim();
        }
        return "";
    }

    public boolean isParentErrorInRed() {
        return isElementTextRed(page.locator("#parentId-error"));
    }

    public List<String> getParentDropdownOptionLabels() {
        List<String> labels = new ArrayList<>();
        Locator options = page.locator("#parentId option");
        int count = options.count();
        for (int i = 0; i < count; i++) {
            labels.add(options.nth(i).innerText().trim());
        }
        return labels;
    }

    private boolean isElementTextRed(Locator locator) {
        if (locator.count() == 0 || !locator.first().isVisible()) {
            return false;
        }
        Object colorObj = locator.first().evaluate("el => window.getComputedStyle(el).color");
        String color = colorObj == null ? "" : colorObj.toString();
        return color.contains("220, 53, 69") || color.contains("255, 0, 0") || color.startsWith("rgb(220");
    }

    private void waitForFormReady() {
        page.locator("#name, #save-button").first().waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000)
        );
    }
}
