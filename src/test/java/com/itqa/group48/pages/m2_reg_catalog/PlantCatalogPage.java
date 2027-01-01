package com.itqa.group48.pages.m2_reg_catalog;

import com.itqa.group48.pages.common.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.List;

/**
 * Page object for the Client Plant Catalog screen (/client and /client/plants).
 */
public class PlantCatalogPage extends BasePage {

    public PlantCatalogPage(Page page) {
        super(page);
    }

    public void openRoot() {
        navigateTo("/client");
    }

    public void openCatalog() {
        navigateTo("/client/plants");
    }

    public String getNavbarText() {
        return page.locator("header.client-navbar:visible").innerText().trim();
    }

    public String getBodyText() {
        return page.locator("body").innerText();
    }

    public String getSummaryLineText() {
        Object result = page.evaluate("""
                () => {
                    const lines = document.body.innerText.split(/\\r?\\n/).map(s => s.trim()).filter(Boolean);
                    for (const line of lines) {
                        if (/^Showing\\s+\\d+/.test(line) && line.includes('plant')) {
                            return line;
                        }
                    }
                    return '';
                }
                """);
        return result == null ? "" : result.toString().trim();
    }

    public int getCardCount() {
        return page.locator(".plant-card").count();
    }

    public List<String> getCardNames() {
        int count = page.locator(".plant-card").count();
        java.util.List<String> names = new java.util.ArrayList<>();
        for (int i = 0; i < count; i++) {
            Locator card = page.locator(".plant-card").nth(i);
            Locator titleLink = card.locator("a[href*='/client/plants/']:not([href*='/buy'])").first();
            names.add(titleLink.innerText().trim());
        }
        return names;
    }

    public List<String> getCardCategoryPaths() {
        int count = page.locator(".plant-card").count();
        java.util.List<String> paths = new java.util.ArrayList<>();
        for (int i = 0; i < count; i++) {
            String cardText = page.locator(".plant-card").nth(i).innerText();
            for (String line : cardText.split("\\r?\\n")) {
                String trimmed = line.trim();
                if (trimmed.contains(" > ")) {
                    paths.add(trimmed);
                    break;
                }
            }
        }
        return paths;
    }

    public List<Double> getCardPrices() {
        int count = page.locator(".plant-card").count();
        java.util.List<Double> prices = new java.util.ArrayList<>();
        for (int i = 0; i < count; i++) {
            String cardText = page.locator(".plant-card").nth(i).innerText();
            for (String line : cardText.split("\\r?\\n")) {
                String trimmed = line.trim();
                if (trimmed.matches("\\d[\\d,]*\\.\\d{2}")) {
                    prices.add(Double.parseDouble(trimmed.replace(",", "")));
                    break;
                }
            }
        }
        return prices;
    }

    public List<String> getCardRawLines(int index) {
        String cardText = page.locator(".plant-card").nth(index).innerText();
        return java.util.Arrays.stream(cardText.split("\\r?\\n"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public boolean cardHasStockBadgeAndBuyButton(int index) {
        Locator card = page.locator(".plant-card").nth(index);
        boolean hasBadge = card.locator(".stock-badge").count() > 0 && card.locator(".stock-badge").first().isVisible();
        boolean hasBuy = card.locator("a:has-text('Buy'), button:has-text('Buy')").count() > 0;
        return hasBadge && hasBuy;
    }

    private void waitForCatalogUpdate(Runnable action) {
        page.waitForResponse(response -> response.url().contains("/api/client/public/plants?"), action);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public void goToPage(int pageNumber) {
        Locator pageLink = page.locator(".pagination a, .pagination button")
                .filter(new Locator.FilterOptions().setHasText(String.valueOf(pageNumber)))
                .first();
        waitForCatalogUpdate(() -> pageLink.click());
        page.locator(".pagination .page-item.active")
                .filter(new Locator.FilterOptions().setHasText(String.valueOf(pageNumber)))
                .first()
                .waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000));
    }

    public void searchByName(String term) {
        page.locator("#search").fill(term);
        waitForCatalogUpdate(() -> page.locator("#filter-form [type=submit]").click());
    }

    public void resetFilters() {
        waitForCatalogUpdate(() -> page.locator("#reset-filters").click());
    }

    public List<String> getCategoryOptionTexts() {
        return page.locator("#categoryId option").allInnerTexts().stream()
                .map(String::trim)
                .toList();
    }

    public String getSelectedCategoryText() {
        Object res = page.locator("#categoryId").evaluate(
                "sel => sel.options[sel.selectedIndex] ? sel.options[sel.selectedIndex].text.trim() : ''");
        return res == null ? "" : res.toString();
    }

    public void selectCategoryById(int categoryId) {
        waitForCatalogUpdate(() -> page.selectOption("#categoryId", String.valueOf(categoryId)));
    }

    public void selectSort(String sortValue) {
        waitForCatalogUpdate(() -> page.selectOption("#sort", sortValue));
    }

    public void clickPlantName(String plantName) {
        Locator card = findCardAcrossPages(plantName);
        card.locator("a[href*='/client/plants/']:not([href*='/buy'])").first().click();
        page.waitForURL(url -> url.matches(".*/client/plants/\\d+$"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public Locator findCardAcrossPages(String plantName) {
        Locator card = page.locator(".plant-card", new Page.LocatorOptions().setHasText(plantName));
        if (card.count() > 0) {
            return card.first();
        }
        for (int p : new int[]{1, 2}) {
            Locator pageBtn = page.locator(".pagination a, .pagination button")
                    .filter(new Locator.FilterOptions().setHasText(String.valueOf(p)));
            if (pageBtn.count() > 0) {
                goToPage(p);
                card = page.locator(".plant-card", new Page.LocatorOptions().setHasText(plantName));
                if (card.count() > 0) {
                    return card.first();
                }
            }
        }
        throw new AssertionError("Plant card not found on catalog pages: " + plantName);
    }

    public String getCardStockBadgeText(Locator card) {
        return card.locator(".stock-badge").first().innerText().trim();
    }

    public String getCardStockBadgeClass(Locator card) {
        String cls = card.locator(".stock-badge").first().getAttribute("class");
        return cls == null ? "" : cls;
    }

    public boolean isCardBuyDisabled(Locator card) {
        Locator buyBtn = card.locator("button:has-text('Buy'), a:has-text('Buy')").first();
        if (buyBtn.isDisabled()) {
            return true;
        }
        String cls = buyBtn.getAttribute("class");
        return cls != null && cls.contains("disabled");
    }

    public String getSearchInputValue() {
        return page.locator("#search").inputValue();
    }
}
