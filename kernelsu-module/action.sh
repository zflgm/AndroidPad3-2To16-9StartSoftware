#!/system/bin/sh
# action.sh <包名> <宽x高|3:2> [monitor 0/1] [lock 0/1]
# monitor=1 时启动会话采样；lock=1 时暂停 Uperf 并锁 performance
PKG="${1:-com.tencent.lolm}"
SIZE_ARG="$2"
MONITOR="${3:-0}"
LOCK="${4:-0}"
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
UPERF_INIT=/data/adb/modules/uperf/script/initsvc.sh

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
    $NOHUP $SH "$UPERF_INIT" >/dev/null 2>&1 &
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

# 锁最高频：记录原 governor，暂停 Uperf，切 performance
if [ "$LOCK" = "1" ]; then
  : > "$GOVSTATE"
  for p in policy0 policy3 policy7; do
    d=/sys/devices/system/cpu/cpufreq/$p
    g=$($CAT "$d/scaling_governor" 2>/dev/null)
    [ -n "$g" ] && echo "$p $g" >> "$GOVSTATE"
    echo performance > "$d/scaling_governor" 2>/dev/null
  done
  if pidof uperf >/dev/null 2>&1; then
    echo 1 > "$UPERFSTATE"
    killall uperf 2>/dev/null
  fi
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
    echo "lock=$LOCK"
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

echo "$($DATE) action: $PKG size=$SIZE monitor=$MONITOR lock=$LOCK" >> "$LOG"
echo "已启动 $PKG（尺寸 $SIZE，监控 $MONITOR，锁频 $LOCK）"
