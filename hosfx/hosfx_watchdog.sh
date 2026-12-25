#!/system/bin/sh
# Non-blocking Hosfx watchdog:
# 1) Reboots if sys.boot_completed != 1 within 10 minutes (600s).
# 2) Clears /metadata/hosfx/fail_count ONLY after 180s of stable boot with SystemUI running.

META_DIR="/metadata/hosfx"
FAIL_FILE="$META_DIR/fail_count"

# Wait up to 600s for boot completion (120 * 5s)
I=0
BOOTED=0
while [ "$I" -lt 120 ]; do
    BC=$(getprop sys.boot_completed)
    if [ "$BC" = "1" ]; then
        BOOTED=1
        break
    fi
    sleep 5
    I=$((I + 1))
done

if [ "$BOOTED" -ne 1 ]; then
    log -t Hosfx "Watchdog timeout (600s): rebooting to advance boot-loop counter"
    setprop sys.powerctl reboot,hosfx_watchdog
    exit 0
fi

# Wait 3 minutes of stable uptime and confirm SystemUI is running
sleep 180
SYSUI_PID=$(pidof com.android.systemui)
SAFE=$(getprop persist.sys.hosfx.safe_mode)
if [ -n "$SYSUI_PID" ] && [ "$SAFE" != "1" ]; then
    echo "0" > "$FAIL_FILE"
    log -t Hosfx "Stable boot confirmed (SystemUI PID=$SYSUI_PID): fail_count reset to 0"
elif [ "$SAFE" = "1" ]; then
    log -t Hosfx "Safe mode active (SystemUI PID=$SYSUI_PID); keeping fail_count until user clears safe mode"
else
    log -t Hosfx "SystemUI not running at +180s; keeping fail_count"
fi
