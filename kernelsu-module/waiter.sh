#!/system/bin/sh
# waiter.sh <包名>：等待目标退出，恢复分辨率、停止采样、恢复 governor / Uperf
PKG="${1:-com.tencent.lolm}"
WM=/system/bin/wm
SETTINGS=/system/bin/settings
DUMPSYS=/system/bin/dumpsys
GREP=/system/bin/grep
SLEEP=/system/bin/sleep
DATE=/system/bin/date
CAT=/system/bin/cat
LOG=/data/local/tmp/lolm_169_launcher.log
MODE_GAME=/data/local/tmp/lolm_169_game_mode
DEFAULT_MODE=/data/local/tmp/lolm_169_default_mode
PENDING=/data/local/tmp/lolm_169_pending_restore
TR=/system/bin/tr
STATE=/data/local/tmp/lolm_169_launcher.state
PIDFILE=/data/local/tmp/lolm_169_launcher.pid
GOVSTATE=/data/local/tmp/lolm_169_gov.state
UPERFSTATE=/data/local/tmp/lolm_169_uperf.state
SESSION_CUR=/data/local/tmp/lolm_169_session.current
UPERF_MOD=/data/adb/modules/uperf
UPERF_INIT=$UPERF_MOD/script/initsvc.sh
NOHUP=/system/bin/nohup
SH=/system/bin/sh

uperf_enabled() {
  [ -f "$UPERF_MOD/module.prop" ] || return 1
  grep -q '^id=uperf$' "$UPERF_MOD/module.prop" 2>/dev/null || return 1
  [ -f "$UPERF_MOD/disable" ] && return 1
  [ -f "$UPERF_MOD/remove" ] && return 1
  [ -f /data/powercfg.sh ] || return 1
  return 0
}

stop_sampler() {
  if [ -f "$SESSION_CUR" ]; then
    SDIR=$($CAT "$SESSION_CUR")
    [ -n "$SDIR" ] && touch "$SDIR/stop"
    rm -f "$SESSION_CUR"
  fi
}

restore_governors() {
  if [ -f "$GOVSTATE" ]; then
    while read p g; do
      [ -n "$p" ] && [ -n "$g" ] && echo "$g" > "/sys/devices/system/cpu/cpufreq/$p/scaling_governor" 2>/dev/null
    done < "$GOVSTATE"
    rm -f "$GOVSTATE"
  fi
}

start_uperf_if_needed() {
  if [ -f "$UPERFSTATE" ]; then
    rm -f "$UPERFSTATE"
    if uperf_enabled; then
      $NOHUP $SH "$UPERF_INIT" >/dev/null 2>&1 &
    fi
  fi
}

PERAPP_FILE=/sdcard/Android/yc/uperf/perapp_powermode.txt

# Flare 托管模式下同步 perapp 的默认行，避免 Uperf 按旧规则把模式拉回去
sync_managed_perapp() {
  [ -f "$PERAPP_FILE" ] || return 0
  [ "$(head -n 1 "$PERAPP_FILE" 2>/dev/null)" = "# Managed by Flare" ] || return 0
  {
    echo "# Managed by Flare"
    echo "- powersave"
    echo "* $1"
  } > "$PERAPP_FILE"
}

restore_mode() {
  if ! uperf_enabled; then
    rm -f "$MODE_GAME" "$PENDING" "$UPERFSTATE"
    return 0
  fi
  # 不要求启动时指定了独立游戏模式：跟随全局启动同样执行退出恢复
  game_mode=global
  if [ -f "$MODE_GAME" ]; then
    game_mode=$($CAT "$MODE_GAME" | $TR -d ' \r\n')
  fi
  default_mode=performance
  if [ -f "$DEFAULT_MODE" ]; then
    default_mode=$($CAT "$DEFAULT_MODE" | $TR -d ' \r\n')
  fi
  case "$default_mode" in
    powersave|balance|performance|fast|crazy) ;;
    *) default_mode=performance ;;
  esac
  case "$default_mode" in
    crazy) mode_action=pedestal ;;
    *) mode_action=$default_mode ;;
  esac
  sync_managed_perapp "$default_mode"
  if [ -f /data/powercfg.sh ]; then
    $SH /data/powercfg.sh "$mode_action"
  fi
  case "$game_mode" in
    powersave|balance|performance|fast|crazy)
      if [ "$game_mode" != "$default_mode" ]; then
        {
          echo "game_mode=$game_mode"
          echo "restored_to=$default_mode"
        } > "$PENDING"
      fi
      ;;
  esac
  rm -f "$MODE_GAME"
  echo "$($DATE) waiter: mode $game_mode -> $default_mode" >> "$LOG"
}

restore_display() {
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
  restore_display
  stop_sampler
  restore_mode
  restore_governors
  start_uperf_if_needed
  rm -f "$PIDFILE"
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

restore_display
stop_sampler
restore_mode
restore_governors
start_uperf_if_needed
rm -f "$PIDFILE"
echo "$($DATE) waiter: exit $PKG, restored" >> "$LOG"
