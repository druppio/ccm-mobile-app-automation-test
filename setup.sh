#!/usr/bin/env bash

set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APPIUM_VERSION="${APPIUM_VERSION:-2}"
ANDROID_DRIVER_VERSION="${ANDROID_DRIVER_VERSION:-4.2.9}"
IOS_DRIVER_VERSION="${IOS_DRIVER_VERSION:-9.10.5}"
INSTALL_IOS_DRIVER="${INSTALL_IOS_DRIVER:-auto}"
INSTALL_APPIUM_INSPECTOR="${INSTALL_APPIUM_INSPECTOR:-auto}"
APPIUM_INSPECTOR_INSTALL_DIR="${APPIUM_INSPECTOR_INSTALL_DIR:-}"

bold() {
  printf '\033[1m%s\033[0m\n' "$1"
}

info() {
  printf '[INFO] %s\n' "$1"
}

warn() {
  printf '[WARN] %s\n' "$1"
}

fail() {
  printf '[ERROR] %s\n' "$1" >&2
  exit 1
}

command_exists() {
  command -v "$1" >/dev/null 2>&1
}

require_command() {
  local cmd="$1"
  local hint="$2"
  if ! command_exists "$cmd"; then
    fail "$cmd is required. $hint"
  fi
}

mac_arch() {
  case "$(uname -m)" in
    arm64|aarch64)
      printf 'arm64'
      ;;
    x86_64)
      printf 'x64'
      ;;
    *)
      fail "Unsupported macOS architecture: $(uname -m)"
      ;;
  esac
}

driver_installed() {
  local driver_name="$1"
  appium driver list --installed 2>&1 \
    | perl -pe 's/\e\[[0-9;]*m//g' \
    | grep -qE "^- ${driver_name}@"
}

installed_driver_version() {
  local driver_name="$1"
  appium driver list --json 2>/dev/null \
    | perl -0ne "if (/\"${driver_name}\"\\s*:\\s*\\{.*?\"version\"\\s*:\\s*\"([^\"]+)\"/s) { print \$1 }"
}

driver_package_name() {
  local driver_name="$1"
  case "$driver_name" in
    uiautomator2)
      printf 'appium-uiautomator2-driver'
      ;;
    xcuitest)
      printf 'appium-xcuitest-driver'
      ;;
    *)
      printf '%s' "$driver_name"
      ;;
  esac
}

install_driver() {
  local driver_name="$1"
  local driver_version="$2"
  local current_version=""
  local package_name=""

  if driver_installed "$driver_name"; then
    current_version="$(installed_driver_version "$driver_name")"
    if [[ "$driver_version" == "latest" || "$current_version" == "$driver_version" ]]; then
      info "Appium driver '$driver_name' is already installed${current_version:+ at version $current_version}."
      return
    fi

    info "Replacing Appium driver '$driver_name@$current_version' with '$driver_name@$driver_version'..."
    appium driver uninstall "$driver_name"
  fi

  package_name="$(driver_package_name "$driver_name")"
  info "Installing Appium driver '$driver_name@$driver_version'..."
  appium driver install --source=npm "${package_name}@${driver_version}"
}

should_install_ios_driver() {
  case "$INSTALL_IOS_DRIVER" in
    true|TRUE|1|yes|YES)
      return 0
      ;;
    false|FALSE|0|no|NO)
      return 1
      ;;
    auto|AUTO)
      [[ "$(uname -s)" == "Darwin" ]]
      return
      ;;
    *)
      fail "Unsupported INSTALL_IOS_DRIVER value: '$INSTALL_IOS_DRIVER'. Use auto, true, or false."
      ;;
  esac
}

should_install_appium_inspector() {
  case "$INSTALL_APPIUM_INSPECTOR" in
    true|TRUE|1|yes|YES)
      return 0
      ;;
    false|FALSE|0|no|NO)
      return 1
      ;;
    auto|AUTO)
      [[ "$(uname -s)" == "Darwin" ]]
      return
      ;;
    *)
      fail "Unsupported INSTALL_APPIUM_INSPECTOR value: '$INSTALL_APPIUM_INSPECTOR'. Use auto, true, or false."
      ;;
  esac
}

resolve_appium_inspector_install_dir() {
  if [[ -n "$APPIUM_INSPECTOR_INSTALL_DIR" ]]; then
    printf '%s' "$APPIUM_INSPECTOR_INSTALL_DIR"
    return
  fi

  if [[ -w "/Applications" ]]; then
    printf '/Applications'
  else
    printf '%s/Applications' "$HOME"
  fi
}

install_appium_inspector() {
  local release_json=""
  local download_url=""
  local install_dir=""
  local temp_dir=""
  local archive_path=""
  local app_path=""
  local platform_suffix=""

  [[ "$(uname -s)" == "Darwin" ]] || {
    warn "Skipping Appium Inspector installation because this machine is not macOS."
    return
  }

  require_command curl "Install curl first."
  require_command unzip "Install unzip first."
  require_command ditto "Install Xcode Command Line Tools first."

  platform_suffix="mac-$(mac_arch).zip"
  info "Resolving latest Appium Inspector release for $platform_suffix..."
  release_json="$(curl -fsSL https://api.github.com/repos/appium/appium-inspector/releases/latest)"
  download_url="$(
    printf '%s' "$release_json" \
      | perl -0ne 'if (/"browser_download_url"\s*:\s*"([^"]*Appium-Inspector-[^"]*-mac-(?:arm64|x64)\.zip)"/g) { print "$1\n" }' \
      | grep "${platform_suffix}$" \
      | head -n 1
  )"

  if [[ -z "$download_url" ]]; then
    fail "Could not find a matching Appium Inspector download URL for $platform_suffix"
  fi

  install_dir="$(resolve_appium_inspector_install_dir)"
  mkdir -p "$install_dir"

  temp_dir="$(mktemp -d /tmp/appium-inspector.XXXXXX)"
  archive_path="$temp_dir/Appium-Inspector.zip"
  trap 'rm -rf "$temp_dir"' RETURN

  info "Downloading Appium Inspector..."
  curl -fL "$download_url" -o "$archive_path"

  info "Extracting Appium Inspector..."
  unzip -q "$archive_path" -d "$temp_dir"
  app_path="$(find "$temp_dir" -maxdepth 2 -type d -name 'Appium Inspector.app' | head -n 1)"
  [[ -n "$app_path" ]] || fail "Could not find 'Appium Inspector.app' after extraction."

  info "Installing Appium Inspector into $install_dir..."
  rm -rf "$install_dir/Appium Inspector.app"
  ditto "$app_path" "$install_dir/Appium Inspector.app"
  info "Appium Inspector installed at $install_dir/Appium Inspector.app"

  trap - RETURN
  rm -rf "$temp_dir"
}

bold "Appium environment setup"
info "Project root: $PROJECT_ROOT"

require_command node "Install Node.js 20+ first."
require_command pnpm "Install pnpm first."
require_command java "Install JDK 17+ first."
require_command mvn "Install Maven 3.9+ first."

info "Node version: $(node --version)"
info "pnpm version: $(pnpm --version)"
info "Java version: $(java -version 2>&1 | head -n 1)"
info "Maven version: $(mvn -version 2>/dev/null | head -n 1)"

if ! command_exists adb; then
  warn "adb is not on PATH. Android test execution will fail until Android platform-tools are installed."
else
  info "adb version: $(adb version | head -n 1)"
fi

if ! command_exists appium; then
  info "Installing Appium v$APPIUM_VERSION globally via pnpm..."
  pnpm add -g "appium@${APPIUM_VERSION}"
else
  info "Appium version: $(appium --version)"
fi

install_driver "uiautomator2" "$ANDROID_DRIVER_VERSION"

if should_install_ios_driver; then
  if [[ "$(uname -s)" != "Darwin" ]]; then
    warn "Skipping XCUITest driver installation because this machine is not macOS."
  else
    install_driver "xcuitest" "$IOS_DRIVER_VERSION"
  fi
else
  info "Skipping XCUITest driver installation."
fi

if should_install_appium_inspector; then
  install_appium_inspector
else
  info "Skipping Appium Inspector installation."
fi

bold "Installed Appium drivers"
appium driver list --installed

cat <<'EOF'

Next steps:
  1. Start the Appium server with: appium
  2. Connect an Android device or start an emulator.
  3. Run the test suite with: mvn test

Optional environment overrides:
  APPIUM_VERSION=2
  ANDROID_DRIVER_VERSION=4.2.9
  IOS_DRIVER_VERSION=9.10.5
  INSTALL_IOS_DRIVER=auto
  INSTALL_APPIUM_INSPECTOR=auto
  APPIUM_INSPECTOR_INSTALL_DIR=/Applications
EOF
