package com.ccm.automation.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Checks for connected Android devices or emulators via {@code adb devices}.
 */
public class AdbDeviceChecker {

    private static final Logger log = LoggerFactory.getLogger(AdbDeviceChecker.class);

    public record Device(String id, String status) {

        public boolean isOnline() {
            return "device".equals(status);
        }

        public boolean isEmulator() {
            return id.startsWith("emulator-");
        }

        public boolean isPhysicalDevice() {
            return !isEmulator();
        }
    }

    /**
     * Runs {@code adb devices} and parses the output.
     */
    public static List<Device> getConnectedDevices() {
        List<Device> devices = new ArrayList<>();

        try {
            Process process = new ProcessBuilder("adb", "devices")
                    .redirectErrorStream(true)
                    .start();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {

                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    // Skip header and empty lines
                    if (line.isEmpty() || line.startsWith("List of")) {
                        continue;
                    }
                    String[] parts = line.split("\\s+");
                    if (parts.length >= 2) {
                        devices.add(new Device(parts[0], parts[1]));
                    }
                }
            }

            process.waitFor();
        } catch (Exception e) {
            log.error("Failed to run 'adb devices'. Is adb installed and on PATH?", e);
        }

        return devices;
    }

    /**
     * Returns only devices that are online (status = "device").
     */
    public static List<Device> getOnlineDevices() {
        return getConnectedDevices().stream()
                .filter(Device::isOnline)
                .toList();
    }

    /**
     * Returns the first online physical device, if any.
     */
    public static java.util.Optional<Device> getFirstPhysicalDevice() {
        return getOnlineDevices().stream()
                .filter(Device::isPhysicalDevice)
                .findFirst();
    }

    /**
     * Returns the first online emulator, if any.
     */
    public static java.util.Optional<Device> getFirstEmulator() {
        return getOnlineDevices().stream()
                .filter(Device::isEmulator)
                .findFirst();
    }

    /**
     * Returns true if at least one device or emulator is connected and online.
     */
    public static boolean hasOnlineDevice() {
        return !getOnlineDevices().isEmpty();
    }

    /**
     * Returns a summary of all connected devices.
     */
    public static String getSummary() {
        List<Device> devices = getConnectedDevices();
        StringBuilder sb = new StringBuilder();
        sb.append("=== ADB Device Summary ===\n");
        if (devices.isEmpty()) {
            sb.append("No devices found. Is an emulator running or a device connected via USB?\n");
        } else {
            for (Device d : devices) {
                String type = d.isEmulator() ? "emulator" : "physical";
                sb.append(String.format("  %s [%s] (%s)%n", d.id(), d.status(), type));
            }
        }
        return sb.toString();
    }
}
