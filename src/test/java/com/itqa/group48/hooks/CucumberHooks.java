package com.itqa.group48.hooks;

import com.itqa.group48.config.TestConfig;
import com.itqa.group48.context.ScenarioContext;
import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.PlaywrightException;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

/**
 * Cucumber lifecycle hooks managing Playwright API and browser contexts, cleanup callbacks, and screenshots.
 */
public class CucumberHooks {

    private final ScenarioContext context;

    public CucumberHooks(ScenarioContext context) {
        this.context = context;
    }

    @Before(order = 0)
    public void setupPlaywrightAndApi() {
        Playwright playwright = Playwright.create();
        APIRequestContext apiRequest = playwright.request().newContext(
                new APIRequest.NewContextOptions().setBaseURL(TestConfig.baseUrl())
        );
        context.setPlaywright(playwright);
        context.setApiRequest(apiRequest);
    }

    @Before(value = "@ui", order = 1)
    public void setupBrowser() {
        Browser browser;
        String channel = TestConfig.browserChannel();
        try {
            BrowserType.LaunchOptions options = new BrowserType.LaunchOptions()
                    .setHeadless(TestConfig.isHeadless());
            if (channel != null && !channel.isBlank()) {
                options.setChannel(channel);
            }
            browser = context.getPlaywright().chromium().launch(options);
        } catch (PlaywrightException ex) {
            browser = context.getPlaywright().chromium().launch(
                    new BrowserType.LaunchOptions().setHeadless(TestConfig.isHeadless())
            );
        }

        BrowserContext browserContext = browser.newContext(
                new Browser.NewContextOptions()
                        .setViewportSize(1360, 900)
                        .setTimezoneId(TestConfig.timezoneId())
        );
        Page page = browserContext.newPage();
        page.setDefaultTimeout(10000);

        context.setBrowser(browser);
        context.setBrowserContext(browserContext);
        context.setPage(page);
    }

    @After
    public void tearDown(Scenario scenario) {
        context.runCleanups();

        if (scenario.isFailed() && context.getPage() != null) {
            try {
                byte[] screenshot = context.getPage().screenshot(
                        new Page.ScreenshotOptions().setFullPage(true)
                );
                scenario.attach(screenshot, "image/png", "failure-screenshot");
            } catch (Exception ignored) {
                // Page may already be closed
            }
        }

        closeQuietly(() -> {
            if (context.getPage() != null) {
                context.getPage().close();
            }
        });
        closeQuietly(() -> {
            if (context.getBrowserContext() != null) {
                context.getBrowserContext().close();
            }
        });
        closeQuietly(() -> {
            if (context.getBrowser() != null) {
                context.getBrowser().close();
            }
        });
        closeQuietly(() -> {
            if (context.getApiRequest() != null) {
                context.getApiRequest().dispose();
            }
        });
        closeQuietly(() -> {
            if (context.getPlaywright() != null) {
                context.getPlaywright().close();
            }
        });
    }

    private static void closeQuietly(Runnable action) {
        try {
            action.run();
        } catch (Exception ignored) {
            // Ignore shutdown errors
        }
    }
}
