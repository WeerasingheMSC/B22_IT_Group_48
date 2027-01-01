package com.itqa.group48.pages.m3_plants;

import com.itqa.group48.pages.common.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.ArrayList;
import java.util.List;

/**
 * Page object for the Admin Add/Edit Plant form (/admin/plants/add and /admin/plants/edit/{id}).
 */
public class PlantFormPage extends BasePage {

    public PlantFormPage(Page page) {
        super(page);
    }

    public void openAdd() {
        navigateTo("/admin/plants/add");
        waitForFormReady();
    }

    public void openEdit(int plantId) {
        navigateTo("/admin/plants/edit/" + plantId);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public void enterName(String name) {
        page.locator("#name").fill(name);
    }

    public void selectCategoryById(int categoryId) {
        page.locator("#categoryId").selectOption(String.valueOf(categoryId));
    }

    public void enterPrice(String price) {
        page.locator("#price").fill(price);
    }

    public void enterQuantity(String quantity) {
        page.locator("#quantity").fill(quantity);
    }

    public void clickSaveExpectingRedirect() {
        page.locator("#save-button").click();
        page.waitForURL(url -> url.endsWith("/admin/plants") || url.contains("/admin/plants?"));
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
            // Fall through to assertions
        }
    }

    public void clickCancel() {
        page.locator("a:text-is('Cancel')").first().click();
        page.waitForURL(url -> url.contains("/admin/plants") && !url.contains("/edit") && !url.contains("/add"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public String getFieldErrorText(String fieldId) {
        Locator err = page.locator("#" + fieldId + "-error");
        if (err.count() > 0 && err.first().isVisible()) {
            return err.first().innerText().trim();
        }
        return "";
    }

    public boolean isFieldErrorInRed(String fieldId) {
        Locator err = page.locator("#" + fieldId + "-error");
        if (err.count() == 0 || !err.first().isVisible()) {
            return false;
        }
        Object colorObj = err.first().evaluate("el => window.getComputedStyle(el).color");
        String color = colorObj == null ? "" : colorObj.toString();
        return color.contains("220, 53, 69") || color.contains("255, 0, 0") || color.startsWith("rgb(220");
    }

    public List<String> getCategoryDropdownOptionLabels() {
        List<String> labels = new ArrayList<>();
        Locator options = page.locator("#categoryId option");
        int count = options.count();
        for (int i = 0; i < count; i++) {
            labels.add(options.nth(i).innerText().trim());
        }
        return labels;
    }

    public boolean isPlantNotFoundDisplayed() {
        Locator backBtn = page.locator("a:has-text('Back to Plants')");
        return page.locator("body").innerText().contains("Plant not found")
                && backBtn.count() > 0
                && backBtn.first().isVisible();
    }

    private void waitForFormReady() {
        page.locator("#name, #save-button").first().waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000)
        );
    }
}
