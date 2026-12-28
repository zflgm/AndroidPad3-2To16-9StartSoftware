#!/system/bin/sh
# 开机一次性清理：防止上次会话异常退出后残留 16:9 / performance / Uperf 停止
while [ "$(/system/bin/getprop sys.boot_completed)" != "1" ]; do
  /system/bin/sleep 2
done

/system/bin/wm size reset
/system/bin/settings put system accelerometer_rotation 1
/system/bin/settings put system user_rotation 0

GOVSTATE=/data/local/tmp/lolm_169_gov.state
UPERFSTATE=/data/local/tmp/lolm_169_uperf.state

if [ -f "$GOVSTATE" ]; then
  while read p g; do
    [ -n "$p" ] && [ -n "$g" ] && echo "$g" > "/sys/devices/system/cpu/cpufreq/$p/scaling_governor" 2>/dev/null
  done < "$GOVSTATE"
  rm -f "$GOVSTATE"
fi

if [ -f "$UPERFSTATE" ]; then
  rm -f "$UPERFSTATE"
  if [ -f /data/adb/modules/uperf/module.prop ] && \
     grep -q '^id=uperf$' /data/adb/modules/uperf/module.prop 2>/dev/null && \
     [ ! -f /data/adb/modules/uperf/disable ] && \
     [ ! -f /data/adb/modules/uperf/remove ]; then
    /system/bin/nohup /system/bin/sh /data/adb/modules/uperf/script/initsvc.sh >/dev/null 2>&1 &
  fi
fi

rm -f /data/local/tmp/lolm_169_launcher.pid
rm -f /data/local/tmp/lolm_169_launcher.state
rm -f /data/local/tmp/lolm_169_session.current
rm -f /data/local/tmp/lolm_169_game_mode
rm -f /data/local/tmp/lolm_169_pending_restore
