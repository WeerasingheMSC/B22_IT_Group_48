package com.itqa.group48.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Central configuration loader that prefers JVM system properties over test-config.properties.
 */
public final class TestConfig {

    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream in = TestConfig.class.getClassLoader().getResourceAsStream("test-config.properties")) {
            if (in != null) {
                PROPERTIES.load(in);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load test-config.properties", e);
        }
    }

    private TestConfig() {
    }

    private static String get(String key, String defaultValue) {
        String sysVal = System.getProperty(key);
        if (sysVal != null && !sysVal.isBlank() && !sysVal.startsWith("${")) {
            return sysVal.trim();
        }
        String fileVal = PROPERTIES.getProperty(key);
        if (fileVal != null && !fileVal.isBlank()) {
            return fileVal.trim();
        }
        return defaultValue;
    }

    public static String baseUrl() {
        String url = get("base.url", "http://localhost:8080");
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public static boolean isHeadless() {
        return Boolean.parseBoolean(get("headless", "true"));
    }

    public static String browserChannel() {
        return get("browser.channel", "chrome");
    }

    public static String timezoneId() {
        return get("timezone.id", "Asia/Colombo");
    }

    public static String adminUser() {
        return get("admin.user", "admin");
    }

    public static String adminPass() {
        return get("admin.pass", "Admin@123");
    }

    public static String clientUser() {
        return get("client.user", "user");
    }

    public static String clientPass() {
        return get("client.pass", "User@123");
    }
}
