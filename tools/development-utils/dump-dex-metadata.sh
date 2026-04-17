#!/bin/bash

# Script to extract and display relevant DEX metadata for performance analysis.

PKG="com.android.car.settings"

# 1. Find APK path
APK_PATH=$(adb shell pm path $PKG | cut -d':' -f2 | tr -d '\r')

if [ -z "$APK_PATH" ]; then
    echo "Error: Could not find APK for $PKG"
    exit 1
fi

# 2. Pull APK
LOCAL_APK="/tmp/CarSettings_metadata.apk"
adb pull "$APK_PATH" "$LOCAL_APK" > /dev/null

echo "--- DEX Metadata for $PKG ---"

# 3. Analyze DEX files
DEX_FILES=$(unzip -l "$LOCAL_APK" | grep "classes.*\.dex")
DEX_COUNT=$(echo "$DEX_FILES" | wc -l)

echo "DEX File Count: $DEX_COUNT"

if [ "$DEX_COUNT" -gt 1 ]; then
    echo "Status: MULTI-DEX (Performance impact: High)"
else
    echo "Status: SINGLE-DEX (Performance impact: Low)"
fi

TOTAL_SIZE=0
while read -r size date time name; do
    TOTAL_SIZE=$((TOTAL_SIZE + size))
    echo "  - $name: $(numfmt --to=iec $size)"
done <<< "$DEX_FILES"

echo "Total DEX Size: $(numfmt --to=iec $TOTAL_SIZE)"

# Clean up
rm "$LOCAL_APK"
