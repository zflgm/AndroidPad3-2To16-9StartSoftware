#!/system/bin/sh
# 通用 Action：切指定分辨率 -> 启动指定包 -> 交给 waiter 等待退出后恢复
# 用法：action.sh <包名> [宽x高|3:2]
PKG="${1:-com.tencent.lolm}"
SIZE_ARG="$2"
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
SIZEFILE=/data/local/tmp/lolm_169_size
DEFAULT_SIZE=1715x3048

if [ -f "$PIDFILE" ]; then
  old=$($CAT "$PIDFILE")
  [ -n "$old" ] && kill "$old" 2>/dev/null
  rm -f "$PIDFILE"
fi

# 上次会话遗留的 governor 先恢复，避免把 performance 当成原始值保存
if [ -f "$GOVSTATE" ]; then
  while read p g; do
    [ -n "$p" ] && [ -n "$g" ] && echo "$g" > "/sys/devices/system/cpu/cpufreq/$p/scaling_governor" 2>/dev/null
  done < "$GOVSTATE"
  rm -f "$GOVSTATE"
fi

# 3:2 原生：不修改分辨率，直接启动
if [ "$SIZE_ARG" = "3:2" ]; then
  $WM size reset
  $SETTINGS put system accelerometer_rotation 1
  $SETTINGS put system user_rotation 0
  $MONKEY -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  echo "$($DATE) action: $PKG native 3:2" >> "$LOG"
  echo "已按 3:2 原生启动 $PKG"
  exit 0
fi

# 分辨率优先级：第二个参数 > /data/local/tmp/lolm_169_size > 默认值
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

acc=$($SETTINGS get system accelerometer_rotation)
rot=$($SETTINGS get system user_rotation)
echo "$acc $rot" > "$STATE"

$SETTINGS put system accelerometer_rotation 0
$SETTINGS put system user_rotation 1
$WM size "$SIZE"
$SETTINGS put system user_rotation 1

# 游戏会话内把三个 CPU 簇锁定为 performance 最高频，退出后由 waiter 恢复
: > "$GOVSTATE"
for p in policy0 policy3 policy7; do
  d=/sys/devices/system/cpu/cpufreq/$p
  g=$($CAT "$d/scaling_governor" 2>/dev/null)
  [ -n "$g" ] && echo "$p $g" >> "$GOVSTATE"
  echo performance > "$d/scaling_governor" 2>/dev/null
done

$MONKEY -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1

if [ -x "$NOHUP" ]; then
  $NOHUP $SH "$MODDIR/waiter.sh" "$PKG" >/dev/null 2>&1 &
else
  $SH "$MODDIR/waiter.sh" "$PKG" >/dev/null 2>&1 &
fi
echo $! > "$PIDFILE"

echo "$($DATE) action: $PKG size=$SIZE" >> "$LOG"
echo "已切换 $SIZE 并启动 $PKG；退出后自动恢复 3:2。"
