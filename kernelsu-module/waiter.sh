#!/system/bin/sh
# 等待指定包退出，然后恢复 3:2
PKG="${1:-com.tencent.lolm}"
WM=/system/bin/wm
SETTINGS=/system/bin/settings
DUMPSYS=/system/bin/dumpsys
GREP=/system/bin/grep
SLEEP=/system/bin/sleep
DATE=/system/bin/date
LOG=/data/local/tmp/lolm_169_launcher.log
STATE=/data/local/tmp/lolm_169_launcher.state
PIDFILE=/data/local/tmp/lolm_169_launcher.pid
GOVSTATE=/data/local/tmp/lolm_169_gov.state

restore_governors() {
  if [ -f "$GOVSTATE" ]; then
    while read p g; do
      [ -n "$p" ] && [ -n "$g" ] && echo "$g" > "/sys/devices/system/cpu/cpufreq/$p/scaling_governor" 2>/dev/null
    done < "$GOVSTATE"
    rm -f "$GOVSTATE"
  fi
}

seen=0
i=0
while [ $i -lt 15 ]; do
  top=$($DUMPSYS activity activities 2>/dev/null | $GREP -m1 topResumedActivity)
  if echo "$top" | $GREP -q "$PKG"; then
    seen=1
    break
  fi
  $SLEEP 2
  i=$((i+1))
done

if [ "$seen" = "0" ]; then
  $WM size reset
  if [ -f "$STATE" ]; then
    read acc rot < "$STATE"
    $SETTINGS put system accelerometer_rotation "$acc"
    $SETTINGS put system user_rotation "$rot"
    rm -f "$STATE"
  else
    $SETTINGS put system accelerometer_rotation 1
    $SETTINGS put system user_rotation 0
  fi
  rm -f "$PIDFILE"
  restore_governors
  echo "$($DATE) waiter: $PKG not seen, restored" >> "$LOG"
  exit 0
fi

while true; do
  top=$($DUMPSYS activity activities 2>/dev/null | $GREP -m1 topResumedActivity)
  if ! echo "$top" | $GREP -q "$PKG"; then
    break
  fi
  $SLEEP 3
done

$WM size reset
if [ -f "$STATE" ]; then
  read acc rot < "$STATE"
  $SETTINGS put system accelerometer_rotation "$acc"
  $SETTINGS put system user_rotation "$rot"
  rm -f "$STATE"
else
  $SETTINGS put system accelerometer_rotation 1
  $SETTINGS put system user_rotation 0
fi
rm -f "$PIDFILE"
restore_governors
echo "$($DATE) waiter: exit $PKG, restored 3:2" >> "$LOG"
