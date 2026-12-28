#!/system/bin/sh
# 手动一键恢复：分辨率、采样、governor、Uperf
WM=/system/bin/wm
SETTINGS=/system/bin/settings
CAT=/system/bin/cat
NOHUP=/system/bin/nohup
SH=/system/bin/sh
PIDFILE=/data/local/tmp/lolm_169_launcher.pid
STATE=/data/local/tmp/lolm_169_launcher.state
GOVSTATE=/data/local/tmp/lolm_169_gov.state
UPERFSTATE=/data/local/tmp/lolm_169_uperf.state
SESSION_CUR=/data/local/tmp/lolm_169_session.current
UPERF_MOD=/data/adb/modules/uperf
UPERF_INIT=$UPERF_MOD/script/initsvc.sh

uperf_enabled() {
  [ -f "$UPERF_MOD/module.prop" ] || return 1
  grep -q '^id=uperf$' "$UPERF_MOD/module.prop" 2>/dev/null || return 1
  [ -f "$UPERF_MOD/disable" ] && return 1
  [ -f "$UPERF_MOD/remove" ] && return 1
  [ -f /data/powercfg.sh ] || return 1
  return 0
}

if [ -f "$PIDFILE" ]; then
  old=$($CAT "$PIDFILE")
  [ -n "$old" ] && kill "$old" 2>/dev/null
  rm -f "$PIDFILE"
fi

if [ -f "$SESSION_CUR" ]; then
  SDIR=$($CAT "$SESSION_CUR")
  [ -n "$SDIR" ] && touch "$SDIR/stop"
  rm -f "$SESSION_CUR"
fi

$WM size reset
$SETTINGS put system accelerometer_rotation 1
$SETTINGS put system user_rotation 0

if [ -f "$GOVSTATE" ]; then
  while read p g; do
    [ -n "$p" ] && [ -n "$g" ] && echo "$g" > "/sys/devices/system/cpu/cpufreq/$p/scaling_governor" 2>/dev/null
  done < "$GOVSTATE"
  rm -f "$GOVSTATE"
fi

if [ -f "$UPERFSTATE" ]; then
  rm -f "$UPERFSTATE"
  if uperf_enabled; then
    $NOHUP $SH "$UPERF_INIT" >/dev/null 2>&1 &
  fi
fi

rm -f "$STATE"
echo "已恢复：3:2、自动旋转、原 governor，Uperf 已重新拉起"
