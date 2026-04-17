#!/bin/bash

# Script to measure cold start-up time for CarSettings using ADB.

ITERATIONS=10
PKG="com.android.car.settings"
ACTIVITY=".Settings_Launcher_Homepage"
COMPONENT="$PKG/$ACTIVITY"

# Parse arguments
while [[ "$#" -gt 0 ]]; do
    case $1 in
        --iterations|--iteration) ITERATIONS="$2"; shift ;;
        *) echo "Unknown parameter passed: $1"; exit 1 ;;
    esac
    shift
done

echo "--- Measuring Cold Start for $PKG ($ITERATIONS iterations) ---"

TOTAL_TIME_SUM=0
VALID_RUNS=0

for ((i=1; i<=ITERATIONS; i++)); do
    # 1. Force stop the app
    adb shell am force-stop $PKG
    sleep 1 # Ensure process is fully killed

    # 2. Drop system caches (requires root/system access)
    adb shell sync
    adb shell "echo 3 > /proc/sys/vm/drop_caches" 2>/dev/null

    # 3. Start activity and capture output
    OUTPUT=$(adb shell am start -W -n $COMPONENT)

    # 4. Parse TotalTime
    T_TIME=$(echo "$OUTPUT" | grep "TotalTime" | cut -d' ' -f2 | tr -d '\r')

    if [ -n "$T_TIME" ]; then
        echo "Run $i: ${T_TIME}ms"
        TOTAL_TIME_SUM=$((TOTAL_TIME_SUM + T_TIME))
        VALID_RUNS=$((VALID_RUNS + 1))
    else
        echo "Run $i: FAILED to capture time"
    fi
done

if [ "$VALID_RUNS" -gt 0 ]; then
    AVERAGE=$((TOTAL_TIME_SUM / VALID_RUNS))
    echo "-----------------------------------"
    echo "Average TotalTime: ${AVERAGE}ms"
    echo "-----------------------------------"
else
    echo "Error: No valid runs captured."
    exit 1
fi
