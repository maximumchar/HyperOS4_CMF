#!/system/bin/sh
set_perm "$MODPATH/hosfx-rs" 0 0 0755
set_perm "$MODPATH/service.sh" 0 0 0755
ui_print "- Installed hosfx-rs (static arm64 binary)"
ui_print "- Governor starts on boot (override: persist.sys.hosfx.gov_mode)"
ui_print "- Status: su -c '$MODPATH/hosfx-rs status'"
