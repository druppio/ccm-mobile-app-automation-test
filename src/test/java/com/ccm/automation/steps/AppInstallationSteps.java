package com.ccm.automation.steps;

import com.ccm.automation.config.AppConfig;
import com.ccm.automation.drivers.DriverFactory;
import com.ccm.automation.utils.AdbDeviceChecker;
import com.ccm.automation.utils.AdbDeviceChecker.Device;
import com.ccm.automation.utils.AppPackageChecker;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.File;
import java.time.Duration;

import static org.junit.Assert.*;

public class AppInstallationSteps {

    private static final Logger log = LoggerFactory.getLogger(AppInstallationSteps.class);

    private final AppPackageChecker packageChecker = new AppPackageChecker(AppConfig.getAppsDirectory());
    private File appFile;
    private AppiumDriver driver;
    private Device connectedDevice;

    // --- ADB device check steps ---

    @Given("an Android device or emulator is connected via adb")
    public void anAndroidDeviceOrEmulatorIsConnectedViaAdb() {
        log.info("Checking for connected Android devices...");
        log.info(AdbDeviceChecker.getSummary());

        assertTrue("No online Android device or emulator found. " +
                        "Connect a device via USB or start an emulator.",
                AdbDeviceChecker.hasOnlineDevice());

        // Prefer physical device over emulator
        connectedDevice = AdbDeviceChecker.getFirstPhysicalDevice()
                .orElseGet(() -> AdbDeviceChecker.getFirstEmulator()
                        .orElseThrow(() -> new AssertionError("No online device found")));

        String type = connectedDevice.isEmulator() ? "emulator" : "physical device";
        log.info("Using {} [{}] ({})", connectedDevice.id(), connectedDevice.status(), type);
    }

    @Then("the device status should be online")
    public void theDeviceStatusShouldBeOnline() {
        assertNotNull("No device was detected", connectedDevice);
        assertTrue("Device is not online: " + connectedDevice.id() + " [" + connectedDevice.status() + "]",
                connectedDevice.isOnline());
        log.info("Device {} is online", connectedDevice.id());
    }

    // --- Package check steps ---

    @Given("the apps directory exists")
    public void theAppsDirectoryExists() {
        assertTrue("Apps directory does not exist: " + AppConfig.getAppsDirectory(),
                packageChecker.hasAppsDirectory());
        log.info("Apps directory verified: {}", AppConfig.getAppsDirectory());
    }

    @Then("at least one APK or IPA package should be present")
    public void atLeastOnePackageShouldBePresent() {
        boolean hasPackages = !packageChecker.findApkFiles().isEmpty()
                || !packageChecker.findIpaFiles().isEmpty();
        log.info(packageChecker.getSummary());
        assertTrue("No APK or IPA packages found in apps directory", hasPackages);
    }

    // --- iOS steps ---

    @Given("the apps directory contains an IPA package")
    public void theAppsDirectoryContainsAnIpaPackage() {
        appFile = packageChecker.getFirstIpa()
                .orElseThrow(() -> new AssertionError(
                        "No IPA file found in " + AppConfig.getAppsDirectory()));
        log.info("Found IPA: {}", appFile.getName());
    }

    @When("the iOS app is installed on the simulator")
    public void theIosAppIsInstalledOnTheSimulator() {
        log.info("Installing {} on iOS simulator...", appFile.getName());
        driver = DriverFactory.createIOSDriver(appFile);
        log.info("iOS app installed and driver session created");
    }

    @Then("the app should be launched successfully on the simulator")
    public void theAppShouldBeLaunchedSuccessfullyOnTheSimulator() {
        assertNotNull("iOS driver session is null", driver);
        assertNotNull("Session ID is null — app did not start",
                driver.getSessionId());
        log.info("iOS app launched successfully. Session: {}", driver.getSessionId());
    }

    // --- Android steps ---

    @Given("the apps directory contains an APK package")
    public void theAppsDirectoryContainsAnApkPackage() {
        appFile = packageChecker.getFirstApk()
                .orElseThrow(() -> new AssertionError(
                        "No APK file found in " + AppConfig.getAppsDirectory()));
        log.info("Found APK: {}", appFile.getName());
    }

    @When("the Android app is installed on the connected device")
    public void theAndroidAppIsInstalledOnTheConnectedDevice() {
        assertNotNull("No connected device — run the adb check step first", connectedDevice);
        log.info("Installing {} on device {}...", appFile.getName(), connectedDevice.id());
        driver = DriverFactory.createAndroidDriver(appFile, connectedDevice.id());
        log.info("Android app installed and driver session created on {}", connectedDevice.id());
    }

    @Then("{string} should be launched successfully on the device")
    public void theAppShouldBeLaunchedSuccessfullyOnTheDevice(String appPackage) {
        assertNotNull("Android driver session is null", driver);
        assertNotNull("Session ID is null — app did not start",
                driver.getSessionId());
        assertTrue("Driver is not an Android driver session", driver instanceof AndroidDriver);

        AndroidDriver androidDriver = (AndroidDriver) driver;
        androidDriver.activateApp(appPackage);

        String currentPackage = androidDriver.getCurrentPackage();
        assertEquals("Unexpected package in foreground after launch", appPackage, currentPackage);
        log.info("Android app {} launched successfully on {}. Session: {}",
                appPackage, connectedDevice.id(), driver.getSessionId());
    }

    @Then("{string} should be uninstalled from the device")
    public void theAppShouldBeUninstalledFromTheDevice(String appPackage) {
        assertNotNull("Android driver session is null", driver);
        assertTrue("Driver is not an Android driver session", driver instanceof AndroidDriver);

        AndroidDriver androidDriver = (AndroidDriver) driver;
        androidDriver.removeApp(appPackage);

        assertFalse("App package is still installed: " + appPackage,
                androidDriver.isAppInstalled(appPackage));
        log.info("Android app {} uninstalled successfully from {}", appPackage, connectedDevice.id());
    }

    @Then("the value of {string} is replaced with {string}")
    public void theValueOfIsReplacedWith(String elementId, String value) {
        AndroidDriver androidDriver = requireAndroidDriver();
        WebElement element = waitForElement(androidDriver, elementId);
        element.clear();
        element.sendKeys(value);
        log.info("Replaced value of {} with {}", elementId, value);
    }

    @Then("{string} is tapped")
    public void isTapped(String elementId) {
        AndroidDriver androidDriver = requireAndroidDriver();
        WebElement element = waitForElement(androidDriver, elementId);
        element.click();
        log.info("Tapped {}", elementId);
    }

    @Then("{string} is enabled and tapped")
    public void isEnabledAndTapped(String elementId) {
        AndroidDriver androidDriver = requireAndroidDriver();
        WebElement element = waitForClickableElement(androidDriver, elementId);
        assertTrue("Element is not enabled: " + elementId, element.isEnabled());
        element.click();
        log.info("Verified {} is enabled and tapped it", elementId);
    }

    @Then("the element with xpath {string} is tapped")
    public void theElementWithXpathIsTapped(String xpath) {
        AndroidDriver androidDriver = requireAndroidDriver();
        WebElement element = waitForClickableXpath(androidDriver, xpath);
        element.click();
        log.info("Tapped element with xpath {}", xpath);
    }

    @Then("I wait for {int} seconds")
    public void iWaitForSeconds(int seconds) throws InterruptedException {
        Thread.sleep(Duration.ofSeconds(seconds).toMillis());
        log.info("Waited for {} seconds", seconds);
    }

    private AndroidDriver requireAndroidDriver() {
        assertNotNull("Android driver session is null", driver);
        assertTrue("Driver is not an Android driver session", driver instanceof AndroidDriver);
        return (AndroidDriver) driver;
    }

    private WebElement waitForElement(AndroidDriver androidDriver, String elementId) {
        WebDriverWait wait = new WebDriverWait(androidDriver, Duration.ofSeconds(10));
        return wait.until(ExpectedConditions.visibilityOfElementLocated(AppiumBy.id(elementId)));
    }

    private WebElement waitForClickableElement(AndroidDriver androidDriver, String elementId) {
        WebDriverWait wait = new WebDriverWait(androidDriver, Duration.ofSeconds(10));
        return wait.until(ExpectedConditions.elementToBeClickable(AppiumBy.id(elementId)));
    }

    private WebElement waitForClickableXpath(AndroidDriver androidDriver, String xpath) {
        WebDriverWait wait = new WebDriverWait(androidDriver, Duration.ofSeconds(10));
        return wait.until(ExpectedConditions.elementToBeClickable(AppiumBy.xpath(xpath)));
    }

    // --- Teardown ---

    @After
    public void tearDown() {
        DriverFactory.quitDriver();
    }
}
