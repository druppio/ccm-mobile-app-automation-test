Feature: Mobile App Installation
  As a QA engineer
  I want to install the mobile app on a simulator or emulator
  So that I can run automated tests against it

#  @ios
#  Scenario: Install iOS app on simulator
#    Given the apps directory contains an IPA package
#    When the iOS app is installed on the simulator
#    Then the app should be launched successfully on the simulator

  @android
  Scenario: Install Android app on connected device
    Given an Android device or emulator is connected via adb
    And the apps directory contains an APK package
    When the Android app is installed on the connected device
    Then "com.example.trustarcmobileapp" should be launched successfully on the device
    And the value of "com.example.trustarcmobileapp:id/etDomain" is replaced with "mulan_mobile.com"
    And "com.example.trustarcmobileapp:id/btnInitializeSdk" is tapped
    And I wait for 5 seconds
    And "com.example.trustarcmobileapp:id/btnShowConsentDialog" is enabled and tapped
    And the element with xpath "//android.widget.Button[@text='ACCEPT ALL']" is tapped
    And "com.example.trustarcmobileapp" should be uninstalled from the device

#  @package-check
#  Scenario: Verify app packages exist before installation
#    Given the apps directory exists
#    Then at least one APK or IPA package should be present
#
#  @device-check
#  Scenario: Verify an Android device is connected
#    Given an Android device or emulator is connected via adb
#    Then the device status should be online
