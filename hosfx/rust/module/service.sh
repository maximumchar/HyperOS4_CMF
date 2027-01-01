#!/system/bin/sh
MODDIR=${0%/*}
BIN="$MODDIR/hosfx-rs"

# Wait for boot completion
until [ "$(getprop sys.boot_completed)" = "1" ]; do
    sleep 5
done

# Start the adaptive glass/FPS governor (zero forks while idle; logs to logcat tag HosfxGov)
if [ -x "$BIN" ]; then
    nohup "$BIN" governor --interval 15 >/dev/null 2>&1 &
fi
