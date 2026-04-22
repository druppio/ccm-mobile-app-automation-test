package com.ccm.automation.drivers;

import com.ccm.automation.config.AppConfig;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.ios.IOSDriver;
import org.openqa.selenium.remote.DesiredCapabilities;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;

/**
 * Creates and manages Appium driver instances for Android and iOS.
 */
public class DriverFactory {

    private static AppiumDriver driver;

    /**
     * Creates an Android driver targeting a specific device (by UDID from adb)
     * and installs the given APK.
     */
    public static AndroidDriver createAndroidDriver(File apkFile, String udid) {
        DesiredCapabilities caps = new DesiredCapabilities();
        caps.setCapability("platformName", "Android");
        caps.setCapability("appium:udid", udid);
        caps.setCapability("appium:automationName", AppConfig.getAndroidAutomationName());
        caps.setCapability("appium:app", apkFile.getAbsolutePath());
        caps.setCapability("appium:autoGrantPermissions", true);

        try {
            AndroidDriver androidDriver = new AndroidDriver(
                    new URL(AppConfig.getAppiumServerUrl()), caps
            );
            androidDriver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
            driver = androidDriver;
            return androidDriver;
        } catch (MalformedURLException e) {
            throw new RuntimeException("Invalid Appium server URL: " + AppConfig.getAppiumServerUrl(), e);
        }
    }

    /**
     * Creates an iOS driver that installs the given IPA on the simulator.
     */
    public static IOSDriver createIOSDriver(File ipaFile) {
        DesiredCapabilities caps = new DesiredCapabilities();
        caps.setCapability("platformName", "iOS");
        caps.setCapability("appium:deviceName", AppConfig.getIosDeviceName());
        caps.setCapability("appium:platformVersion", AppConfig.getIosPlatformVersion());
        caps.setCapability("appium:automationName", AppConfig.getIosAutomationName());
        caps.setCapability("appium:app", ipaFile.getAbsolutePath());
        caps.setCapability("appium:autoAcceptAlerts", true);

        try {
            IOSDriver iosDriver = new IOSDriver(
                    new URL(AppConfig.getAppiumServerUrl()), caps
            );
            iosDriver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
            driver = iosDriver;
            return iosDriver;
        } catch (MalformedURLException e) {
            throw new RuntimeException("Invalid Appium server URL: " + AppConfig.getAppiumServerUrl(), e);
        }
    }

    public static AppiumDriver getDriver() {
        return driver;
    }

    public static void quitDriver() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }
}
