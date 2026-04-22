package com.ccm.automation.utils;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Utility to detect and validate APK (Android) or IPA (iOS) app packages
 * in the configured apps directory.
 */
public class AppPackageChecker {

    public enum AppType {
        APK(".apk"),
        IPA(".ipa");

        private final String extension;

        AppType(String extension) {
            this.extension = extension;
        }

        public String getExtension() {
            return extension;
        }
    }

    private final File appsDirectory;

    public AppPackageChecker(String appsDirectoryPath) {
        this.appsDirectory = new File(appsDirectoryPath);
    }

    /**
     * Checks whether the apps directory exists and contains app packages.
     */
    public boolean hasAppsDirectory() {
        return appsDirectory.exists() && appsDirectory.isDirectory();
    }

    /**
     * Finds all APK files in the apps directory.
     */
    public List<File> findApkFiles() {
        return findFilesByType(AppType.APK);
    }

    /**
     * Finds all IPA files in the apps directory.
     */
    public List<File> findIpaFiles() {
        return findFilesByType(AppType.IPA);
    }

    /**
     * Finds files matching the given app type.
     */
    public List<File> findFilesByType(AppType appType) {
        if (!hasAppsDirectory()) {
            return List.of();
        }

        File[] files = appsDirectory.listFiles(
                (dir, name) -> name.toLowerCase().endsWith(appType.getExtension())
        );

        return files != null ? Arrays.asList(files) : List.of();
    }

    /**
     * Returns the first APK found, if any.
     */
    public Optional<File> getFirstApk() {
        List<File> apks = findApkFiles();
        return apks.isEmpty() ? Optional.empty() : Optional.of(apks.get(0));
    }

    /**
     * Returns the first IPA found, if any.
     */
    public Optional<File> getFirstIpa() {
        List<File> ipas = findIpaFiles();
        return ipas.isEmpty() ? Optional.empty() : Optional.of(ipas.get(0));
    }

    /**
     * Detects the platform based on available app packages.
     * Returns "android" if APK found, "ios" if IPA found, or empty if neither.
     */
    public Optional<String> detectPlatform() {
        if (!findApkFiles().isEmpty()) {
            return Optional.of("android");
        }
        if (!findIpaFiles().isEmpty()) {
            return Optional.of("ios");
        }
        return Optional.empty();
    }

    /**
     * Returns a summary of all packages found in the apps directory.
     */
    public String getSummary() {
        List<File> apks = findApkFiles();
        List<File> ipas = findIpaFiles();

        StringBuilder sb = new StringBuilder();
        sb.append("=== App Package Summary ===\n");
        sb.append("Apps directory: ").append(appsDirectory.getAbsolutePath()).append("\n");
        sb.append("Directory exists: ").append(hasAppsDirectory()).append("\n");
        sb.append("APK files found: ").append(apks.size()).append("\n");
        for (File apk : apks) {
            sb.append("  - ").append(apk.getName()).append("\n");
        }
        sb.append("IPA files found: ").append(ipas.size()).append("\n");
        for (File ipa : ipas) {
            sb.append("  - ").append(ipa.getName()).append("\n");
        }
        return sb.toString();
    }
}
