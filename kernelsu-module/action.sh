#!/system/bin/sh
# action.sh <包名> <宽x高|3:2> [monitor 0/1] [游戏模式|global]
# monitor=1 时启动会话采样；游戏模式会临时切换 Uperf 全局模式，退出时由 waiter.sh 恢复
PKG="${1:-com.tencent.lolm}"
SIZE_ARG="$2"
MONITOR="${3:-0}"
GAMEMODE="${4:--}"
case "$PKG" in
  *[!A-Za-z0-9_.]*)
    echo "Invalid package name: $PKG"
    exit 1
    ;;
esac

MODDIR=${0%/*}
WM=/system/bin/wm
SETTINGS=/system/bin/settings
MONKEY=/system/bin/monkey
SH=/system/bin/sh
NOHUP=/system/bin/nohup
DATE=/system/bin/date
CAT=/system/bin/cat
LOG=/data/local/tmp/lolm_169_launcher.log
STATE=/data/local/tmp/lolm_169_launcher.state
PIDFILE=/data/local/tmp/lolm_169_launcher.pid
GOVSTATE=/data/local/tmp/lolm_169_gov.state
UPERFSTATE=/data/local/tmp/lolm_169_uperf.state
SESSION_CUR=/data/local/tmp/lolm_169_session.current
SESSION_ROOT=/data/local/tmp/lolm_sessions
SIZEFILE=/data/local/tmp/lolm_169_size
DEFAULT_SIZE=1715x3048
UPERF_MOD=/data/adb/modules/uperf
UPERF_INIT=$UPERF_MOD/script/initsvc.sh
MODE_FILE=/sdcard/Android/yc/uperf/cur_powermode.txt
PERAPP_FILE=/sdcard/Android/yc/uperf/perapp_powermode.txt

# Uperf 模块被禁用/移除后，自动退化为仅分辨率模式
uperf_enabled() {
  [ -f "$UPERF_MOD/module.prop" ] || return 1
  grep -q '^id=uperf$' "$UPERF_MOD/module.prop" 2>/dev/null || return 1
  [ -f "$UPERF_MOD/disable" ] && return 1
  [ -f "$UPERF_MOD/remove" ] && return 1
  [ -f /data/powercfg.sh ] || return 1
  return 0
}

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

if [ -f "$PIDFILE" ]; then
  old=$($CAT "$PIDFILE")
  [ -n "$old" ] && kill "$old" 2>/dev/null
  rm -f "$PIDFILE"
fi

# 兜底停止上一会话采样：旧 waiter 若在发现退出前被杀，sampler 不会收到 stop
if [ -f "$SESSION_CUR" ]; then
  old_sdir=$($CAT "$SESSION_CUR")
  [ -n "$old_sdir" ] && touch "$old_sdir/stop"
  rm -f "$SESSION_CUR"
fi

# 清理上次遗留状态，避免把 performance 当成原始值
restore_governors
start_uperf_if_needed

acc=$($SETTINGS get system accelerometer_rotation)
rot=$($SETTINGS get system user_rotation)
echo "$acc $rot" > "$STATE"

if [ "$SIZE_ARG" = "3:2" ]; then
  SIZE="3:2"
  $WM size reset
  $SETTINGS put system accelerometer_rotation 1
  $SETTINGS put system user_rotation 0
else
  SIZE="$DEFAULT_SIZE"
  case "$SIZE_ARG" in
    [0-9]*x[0-9]*) SIZE="$SIZE_ARG" ;;
    *)
      if [ -f "$SIZEFILE" ]; then
        s=$($CAT "$SIZEFILE" | tr -d ' \r\n')
        case "$s" in
          [0-9]*x[0-9]*) SIZE="$s" ;;
        esac
      fi
      ;;
  esac
  $SETTINGS put system accelerometer_rotation 0
  $SETTINGS put system user_rotation 1
  $WM size "$SIZE"
  $SETTINGS put system user_rotation 1
fi

# 临时切换到游戏模式：只调用 Uperf 原生入口，不改它的脚本
# 退出时 waiter.sh 会恢复到默认模式，并写提示标记供 Flare 显示“撤销”
MODE_GAME=/data/local/tmp/lolm_169_game_mode
PENDING=/data/local/tmp/lolm_169_pending_restore
rm -f "$PENDING"

if uperf_enabled; then
  prev_mode=$($CAT "$MODE_FILE" 2>/dev/null | tr -d ' \r\n')
  case "$prev_mode" in
    powersave|balance|performance|fast|crazy) ;;
    *) prev_mode=performance ;;
  esac

  if [ "$GAMEMODE" != "-" ] && [ "$GAMEMODE" != "global" ]; then
    case "$GAMEMODE" in
      powersave|balance|performance|fast) MODE_ACTION="$GAMEMODE" ;;
      crazy) MODE_ACTION="pedestal" ;;
      *) MODE_ACTION="" ;;
    esac
    if [ -n "$MODE_ACTION" ]; then
      echo "$GAMEMODE" > "$MODE_GAME"
      sync_managed_perapp "$GAMEMODE"
      $SH /data/powercfg.sh "$MODE_ACTION"
    fi
  fi

  # “跟随全局”启动也要记录启动前模式，退出时同样执行“游戏退出后恢复”
  [ -f "$MODE_GAME" ] || echo "$prev_mode" > "$MODE_GAME"
else
  rm -f "$MODE_GAME" "$PENDING"
fi

# 会话采样
if [ "$MONITOR" = "1" ]; then
  sid=$($DATE +%Y%m%d_%H%M%S)_$PKG
  SDIR="$SESSION_ROOT/$sid"
  mkdir -p "$SDIR"
  {
    echo "pkg=$PKG"
    echo "size=$SIZE"
    echo "monitor=$MONITOR"
    echo "mode=$GAMEMODE"
    echo "start=$($DATE +%s)"
  } > "$SDIR/meta.txt"
  echo "$SDIR" > "$SESSION_CUR"
  $NOHUP $SH "$MODDIR/sampler.sh" "$SDIR" "$PKG" >/dev/null 2>&1 &
fi

$MONKEY -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1

if [ -x "$NOHUP" ]; then
  $NOHUP $SH "$MODDIR/waiter.sh" "$PKG" >/dev/null 2>&1 &
else
  $SH "$MODDIR/waiter.sh" "$PKG" >/dev/null 2>&1 &
fi
echo $! > "$PIDFILE"

echo "$($DATE) action: $PKG size=$SIZE monitor=$MONITOR mode=$GAMEMODE" >> "$LOG"
echo "已启动 $PKG（尺寸 $SIZE，监控 $MONITOR，模式 $GAMEMODE）"
