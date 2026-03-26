# CarSettings Host Side Test Suite

This directory contains host-side tests for CarSettings. These tests run on the development host and use the Tradefed infrastructure to interact with the device via ADB.

## Test Structure

### 1. Build Integrity (`com.android.car.settings.build`)
Tests that verify the production APK's content and build configuration.
This helps to ensure unnecessary dependency is excluded, and help enforce best practices such as limiting DEX size and methods for performance, and reducing exported Activity count for security.

### 2. Development Tools (`com.android.car.settings.devtools`)
Tests that verify development-related scripts and ADB commands. Ensures that tool used by developers and AI coding tools such as shell scripts are not broken by changes in class names.

## How to Run

You can run the entire suite using `atest`:

```bash
atest CarSettingsHostSideTests
```
