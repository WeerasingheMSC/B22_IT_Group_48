package com.itqa.group48.pages.m5_users_dash;

import com.itqa.group48.pages.common.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;

/**
 * Page object for the Admin Dashboard screen (/admin/dashboard).
 */
public class AdminDashboardPage extends BasePage {

    public record DashboardSnapshot(
            int mainCategories,
            int subCategories,
            int totalPlants,
            int lowStockPlants,
            int totalSales,
            String totalRevenueText,
            double totalRevenueValue,
            int totalUsers,
            int activeUsers,
            int inactiveUsers
    ) {
    }

    public AdminDashboardPage(Page page) {
        super(page);
    }

    public void open() {
        navigateTo("/admin/dashboard");
        waitForDashboardReady();
    }

    public void waitForDashboardReady() {
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
        try {
            page.locator("#card-users, a:has-text('View categories')")
                    .first()
                    .waitFor(new Locator.WaitForOptions()
                            .setState(WaitForSelectorState.VISIBLE)
                            .setTimeout(5000));
        } catch (Exception ignored) {
            // Fall through to assertions
        }
    }

    public boolean isDashboardNavActive() {
        Locator link = page.locator("a.nav-link.active:has-text('Dashboard')");
        return link.count() > 0 && link.first().isVisible();
    }

    public boolean areAllFourCardLinksVisible() {
        String body = page.locator("body").innerText();
        return body.contains("View categories")
                && body.contains("View plants")
                && body.contains("View sales")
                && body.contains("View users");
    }

    public void clickViewUsersCardLink() {
        page.locator("#card-users a").first().click();
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public DashboardSnapshot readSnapshot() {
        String catCard = readCardText("Categories", "View categories");
        String plantCard = readCardText("Plants", "View plants");
        String salesCard = readCardText("Sales", "View sales");
        String usersCard = readCardText("Client Users", "View users");

        int mainCategories = parseIntAfterLabel(catCard, "Main categories");
        int subCategories = parseIntAfterLabel(catCard, "Sub-categories");
        int totalPlants = parseIntAfterLabel(plantCard, "Total plants");
        int lowStock = parseIntAfterLabel(plantCard, "Low stock");
        int totalSales = parseIntAfterLabel(salesCard, "Total sales");
        String revenueText = valueAfterLabel(salesCard, "Total revenue");
        double revenueVal = Double.parseDouble(revenueText.replace(",", ""));
        int totalUsers = parseIntAfterLabel(usersCard, "Total");
        int activeUsers = parseIntAfterLabel(usersCard, "Active");
        int inactiveUsers = parseIntAfterLabel(usersCard, "Inactive");

        return new DashboardSnapshot(
                mainCategories, subCategories,
                totalPlants, lowStock,
                totalSales, revenueText, revenueVal,
                totalUsers, activeUsers, inactiveUsers
        );
    }

    private String readCardText(String heading, String linkText) {
        Locator card = page.locator(".card")
                .filter(new Locator.FilterOptions().setHasText(heading))
                .filter(new Locator.FilterOptions().setHasText(linkText))
                .first();
        return card.innerText();
    }

    private static int parseIntAfterLabel(String cardText, String label) {
        String raw = valueAfterLabel(cardText, label);
        return Integer.parseInt(raw.replace(",", "").trim());
    }

    private static String valueAfterLabel(String cardText, String label) {
        String[] lines = cardText.split("\\r?\\n");
        for (int i = 0; i < lines.length - 1; i++) {
            if (lines[i].trim().equalsIgnoreCase(label)) {
                return lines[i + 1].trim();
            }
        }
        throw new IllegalStateException("Label '" + label + "' not found in card text: " + cardText);
    }
}
