package com.itqa.group48.pages.m6_purchasing;

import com.itqa.group48.pages.common.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;

/**
 * Page object for the Client Buy Plant screen (/client/plants/{id}/buy).
 */
public class BuyPlantPage extends BasePage {

    public BuyPlantPage(Page page) {
        super(page);
    }

    public void openDirect(String idOrValue) {
        navigateTo("/client/plants/" + idOrValue + "/buy");
        waitForReady();
    }

    public void openFromCatalog(String plantName) {
        navigateTo("/client/plants");
        Locator searchBox = page.locator("#search, input[name='search']");
        if (searchBox.count() > 0) {
            searchBox.first().fill(plantName);
            Locator searchButton = page.locator("#filter-form [type=submit], button:has-text('Search')");
            if (searchButton.count() > 0) {
                searchButton.first().click();
                page.waitForURL(url -> url.contains("search="));
                page.waitForLoadState(LoadState.DOMCONTENTLOADED);
                page.waitForLoadState(LoadState.NETWORKIDLE);
            }
        }
        Locator card = page.locator(".card", new Page.LocatorOptions().setHasText(plantName)).first();
        card.locator("a:has-text('Buy'), button:has-text('Buy')").first().click();
        page.waitForURL(url -> url.contains("/buy"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        waitForReady();
    }

    public void waitForReady() {
        page.waitForLoadState(LoadState.NETWORKIDLE);
        try {
            page.locator("#confirm-purchase:visible, a:has-text('Back to Catalog'):visible")
                    .first()
                    .waitFor(new Locator.WaitForOptions()
                            .setState(WaitForSelectorState.VISIBLE)
                            .setTimeout(5000));
        } catch (Exception ignored) {
            // Fall through to explicit page assertions
        }
    }

    public String getPageHeadingText() {
        return String.join(" ", page.locator("h1, h2, h3, .card-title").allInnerTexts()).trim();
    }

    public String getBodyText() {
        return page.locator("body").innerText();
    }

    public String getDisplayedValueAfterLabel(String label) {
        String idSelector = switch (label) {
            case "Unit Price" -> "#unit-price";
            case "Available Stock" -> "#available-stock";
            case "Total Price" -> "#total-price";
            default -> null;
        };
        if (idSelector != null) {
            Locator el = page.locator(idSelector);
            if (el.count() > 0 && el.first().isVisible()) {
                String val = el.first().innerText().trim();
                if (!val.isEmpty()) {
                    return val;
                }
            }
        }

        Object result = page.evaluate("""
                (targetLabel) => {
                    const all = Array.from(document.querySelectorAll('*'));
                    for (const el of all) {
                        if (el.children.length === 0 && el.innerText && el.innerText.trim() === targetLabel) {
                            if (el.nextElementSibling) {
                                return el.nextElementSibling.innerText.trim();
                            }
                        }
                    }
                    const lines = document.body.innerText.split(/\\r?\\n/).map(s => s.trim()).filter(Boolean);
                    const idx = lines.indexOf(targetLabel);
                    if (idx >= 0 && idx + 1 < lines.length) {
                        return lines[idx + 1];
                    }
                    return '';
                }
                """, label);
        return result == null ? "" : result.toString().trim();
    }

    public String getQuantityValue() {
        return page.locator("#quantity").inputValue();
    }

    public void enterQuantity(String qty) {
        page.locator("#quantity").fill(qty);
    }

    public void clickConfirmPurchase() {
        page.locator("#confirm-purchase").click();
    }

    public void clickConfirmPurchaseAndWaitForPurchases() {
        page.locator("#confirm-purchase").click();
        page.waitForURL(url -> url.contains("/client/purchases"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        try {
            page.locator("table tbody tr, a:has-text('Browse plants')")
                    .first()
                    .waitFor(new Locator.WaitForOptions()
                            .setState(WaitForSelectorState.VISIBLE)
                            .setTimeout(5000));
        } catch (Exception ignored) {
            // Proceed to explicit assertions
        }
    }

    public void clickCancel() {
        page.locator("#cancel-purchase").click();
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public boolean isConfirmPurchaseDisabled() {
        return page.locator("#confirm-purchase").isDisabled();
    }

    public boolean isConfirmPurchaseVisible() {
        return page.locator("#confirm-purchase").isVisible();
    }

    public boolean isCancelVisible() {
        return page.locator("#cancel-purchase").isVisible();
    }

    public String getOutOfStockAlertText() {
        Locator alert = page.locator("#out-of-stock");
        if (alert.count() > 0) {
            try {
                alert.first().waitFor(new Locator.WaitForOptions()
                        .setState(WaitForSelectorState.VISIBLE)
                        .setTimeout(4000));
                return alert.first().innerText().trim();
            } catch (Exception ignored) {
                if (alert.first().isVisible()) {
                    return alert.first().innerText().trim();
                }
            }
        }
        return "";
    }

    public String getQuantityErrorText() {
        Locator err = page.locator("#quantity-error");
        if (err.count() > 0) {
            try {
                err.first().waitFor(new Locator.WaitForOptions()
                        .setState(WaitForSelectorState.VISIBLE)
                        .setTimeout(3000));
                String txt = err.first().innerText().trim();
                if (!txt.isEmpty()) {
                    return txt;
                }
            } catch (Exception ignored) {
                // Fall back to visible invalid-feedback element
            }
        }
        Locator invalid = page.locator(".invalid-feedback:visible");
        if (invalid.count() > 0) {
            return invalid.first().innerText().trim();
        }
        return "";
    }

    public String getValidationOrAlertErrorText() {
        String qtyErr = getQuantityErrorText();
        if (!qtyErr.isEmpty()) {
            return qtyErr;
        }
        Locator alertDanger = page.locator(".alert-danger:visible");
        if (alertDanger.count() > 0) {
            return alertDanger.first().innerText().trim();
        }
        return "";
    }

    public String waitForErrorContaining(String expectedSubstring) {
        Locator combined = page.locator("#quantity-error, .invalid-feedback, .alert-danger")
                .filter(new Locator.FilterOptions().setHasText(expectedSubstring))
                .first();
        combined.waitFor();
        return combined.innerText().trim();
    }

    public boolean isQuantityErrorDisplayedInRed() {
        Locator err = page.locator("#quantity-error");
        Locator target = (err.count() > 0 && err.first().isVisible())
                ? err.first()
                : page.locator(".invalid-feedback:visible").first();
        Object colorObj = target.evaluate("el => window.getComputedStyle(el).color");
        String color = colorObj == null ? "" : colorObj.toString();
        return color.contains("220, 53, 69") || color.contains("255, 0, 0") || color.startsWith("rgb(220");
    }

    public boolean isPlantNotFoundDisplayed() {
        Locator backLink = page.locator("a:has-text('Back to Catalog')");
        try {
            backLink.first().waitFor(new Locator.WaitForOptions()
                    .setState(WaitForSelectorState.VISIBLE)
                    .setTimeout(4000));
        } catch (Exception ignored) {
            // Fall through to visibility check below
        }
        return page.locator("body").innerText().contains("Plant not found")
                && backLink.count() > 0
                && backLink.first().isVisible();
    }

    public void clickBackToCatalog() {
        page.locator("a:has-text('Back to Catalog')").click();
        page.waitForURL(url -> url.contains("/client/plants") && !url.contains("/buy"));
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }
}
