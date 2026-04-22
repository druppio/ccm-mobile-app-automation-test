package com.ccm.automation.config;

import java.io.File;

/**
 * Central configuration for the automation framework.
 * Reads from system properties with sensible defaults.
 */
public class AppConfig {

    private static final String PROJECT_ROOT = System.getProperty("user.dir");

    public static String getAppsDirectory() {
        return System.getProperty("apps.dir", PROJECT_ROOT + "/apps");
    }

    public static String getPlatform() {
        return System.getProperty("platform", "android");
    }

    public static String getAppiumServerUrl() {
        return System.getProperty("appium.url", "http://127.0.0.1:4723");
    }

    // --- Android defaults ---
    public static String getAndroidDeviceName() {
        return System.getProperty("android.device", "Pixel_7_API_34");
    }

    public static String getAndroidPlatformVersion() {
        return System.getProperty("android.version", "14");
    }

    public static String getAndroidAutomationName() {
        return "UiAutomator2";
    }

    // --- iOS defaults ---
    public static String getIosDeviceName() {
        return System.getProperty("ios.device", "iPhone 15");
    }

    public static String getIosPlatformVersion() {
        return System.getProperty("ios.version", "17.5");
    }

    public static String getIosAutomationName() {
        return "XCUITest";
    }
}
