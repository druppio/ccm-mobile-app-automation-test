# CCM Mobile App Automation Test

Java/Maven mobile automation test project using Appium, Cucumber, and JUnit.

## Prerequisites

- JDK 17+
- Maven 3.9+
- Node.js 20+
- `pnpm`
- Android SDK platform-tools with `adb` on `PATH`
- IntelliJ IDEA if you want to use the shared run configurations

For iOS setup on macOS:

- Xcode
- iOS Simulator

## Project Structure

- `src/test/resources/features/app_installation.feature`: Cucumber feature file
- `src/test/java/com/ccm/automation/runners/TestRunner.java`: JUnit/Cucumber runner
- `src/test/java/com/ccm/automation/steps/AppInstallationSteps.java`: step definitions
- `apps/`: APK or IPA packages used by the tests
- `setup.sh`: Appium and driver setup script
- `.run/`: shared IntelliJ run configurations

## Setup

Run:

```bash
./setup.sh
```

What it does:

- verifies `node`, `pnpm`, `java`, `mvn`, and `adb`
- installs `appium@2` globally with `pnpm` if needed
- installs an Appium 2 compatible Android driver: `uiautomator2@4.2.9`
- installs an Appium 2 compatible iOS driver on macOS: `xcuitest@9.10.5`
- installs Appium Inspector on macOS from the latest official GitHub release

Optional overrides:

```bash
APPIUM_VERSION=2 \
ANDROID_DRIVER_VERSION=4.2.9 \
IOS_DRIVER_VERSION=9.10.5 \
INSTALL_IOS_DRIVER=auto \
INSTALL_APPIUM_INSPECTOR=auto \
APPIUM_INSPECTOR_INSTALL_DIR=/Applications \
./setup.sh
```

`INSTALL_IOS_DRIVER` supports:

- `auto`: install only on macOS
- `true`: always try to install
- `false`: skip iOS driver installation

`INSTALL_APPIUM_INSPECTOR` supports:

- `auto`: install only on macOS
- `true`: always try to install
- `false`: skip Appium Inspector installation

`APPIUM_INSPECTOR_INSTALL_DIR` lets you choose where `Appium Inspector.app` is copied. If it is not set, the script uses `/Applications` when writable, otherwise `$HOME/Applications`.

If macOS blocks Appium Inspector from opening after installation, remove the quarantine attribute:

```bash
xattr -dr com.apple.quarantine /Applications/Appium\ Inspector.app
```

## Running From Terminal

Start Appium:

```bash
appium
```

In another terminal, run the tests:

```bash
mvn test
```

## Appium Inspector

### Start a New Inspector Session

1. Start the Appium server:

```bash
appium
```

2. Get the Android device or emulator `udid`:

```bash
adb devices
```

Example output:

```text
List of devices attached
emulator-5554   device
```

In this example, the `udid` is `emulator-5554`.

3. If needed, find the launchable activity for the installed app:

```bash
adb shell cmd package resolve-activity --brief com.example.trustarcmobileapp
```

4. Open Appium Inspector and create a new session using capabilities like:

```json
{
  "platformName": "Android",
  "appium:automationName": "UiAutomator2",
  "appium:udid": "emulator-5554",
  "appium:appPackage": "com.example.trustarcmobileapp",
  "appium:appActivity": ".MainActivity",
  "appium:noReset": true
}
```

Use:

- Server URL: `http://127.0.0.1:4723`
- Remote Path: leave default unless your Inspector version asks for one explicitly

### Attach Appium Inspector to an Existing Session

If your Java test already started the app and created a live Appium session, you can attach Inspector to it instead of creating a new one.

1. Start `appium`.
2. Run your Java/Appium test so it opens the app.
3. Copy the Appium session ID from the Appium server log.
4. Open Appium Inspector.
5. Use `Attach to Session`.
6. Enter:
   - Server URL: `http://127.0.0.1:4723`
   - Session ID: the live Appium session ID from the server log
7. Attach and inspect the page source, screenshot, and element attributes.

Important notes:

- You attach to the Appium session, not directly to the emulator.
- The Appium session must still be alive when you attach.
- If the app is uninstalled at the end of the test, Inspector will have nothing to inspect.
- If the session sits idle too long, Appium can close it due to `newCommandTimeout`.

### Useful Commands for Inspection

List connected devices:

```bash
adb devices
```

Find the current foreground activity:

```bash
adb shell dumpsys window | grep -E 'mCurrentFocus|mFocusedApp'
```

Find the launchable activity for a package:

```bash
adb shell cmd package resolve-activity --brief com.example.trustarcmobileapp
```

Dump the UI hierarchy directly from the device:

```bash
adb shell uiautomator dump
adb shell cat /sdcard/window_dump.xml
```

## Running From IntelliJ

Shared run configurations are already included in `.run/`:

- `Appium Server`: starts the Appium server in a terminal
- `Run Tests`: runs the Cucumber tests from `src/test/resources/features`

In IntelliJ:

1. Open the project as a Maven project.
2. Run `Appium Server`.
3. Connect an Android device or start an emulator.
4. Run `Run Tests`.

## App/Test Configuration

The code reads these Java system properties:

- `platform` default: `android`
- `apps.dir` default: `$PROJECT_DIR$/apps`
- `appium.url` default: `http://127.0.0.1:4723`
- `android.device` default: `Pixel_7_API_34`
- `android.version` default: `14`
- `ios.device` default: `iPhone 15`
- `ios.version` default: `17.5`

Example:

```bash
mvn test -Dappium.url=http://127.0.0.1:4723 -Dapps.dir=./apps
```

## Reports

After a test run, Cucumber reports are generated under:

- `target/cucumber-reports/cucumber.html`
- `target/cucumber-reports/cucumber.json`

## Troubleshooting

- If `adb` is not found, install Android platform-tools and add them to `PATH`.
- If no device is detected, connect a physical Android device or start an emulator first.
- If Appium is already installed with incompatible driver versions, rerun `./setup.sh` and it will replace the drivers with the pinned Appium 2 compatible versions.
- If IntelliJ does not show the shared run configs immediately, reopen the project or use the Run/Debug configuration menu to reload them.
