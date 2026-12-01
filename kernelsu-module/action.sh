#!/system/bin/sh
# 通用 Action：切 16:9 -> 启动指定包 -> 交给 waiter 等待退出后恢复
PKG="${1:-com.tencent.lolm}"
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
LOG=/data/local/tmp/lolm_169_launcher.log
STATE=/data/local/tmp/lolm_169_launcher.state
PIDFILE=/data/local/tmp/lolm_169_launcher.pid

if [ -f "$PIDFILE" ]; then
  old=$(cat "$PIDFILE")
  [ -n "$old" ] && kill "$old" 2>/dev/null
  rm -f "$PIDFILE"
fi

acc=$($SETTINGS get system accelerometer_rotation)
rot=$($SETTINGS get system user_rotation)
echo "$acc $rot" > "$STATE"

$SETTINGS put system accelerometer_rotation 0
$SETTINGS put system user_rotation 1
$WM size 1715x3048
$SETTINGS put system user_rotation 1

$MONKEY -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1

if [ -x "$NOHUP" ]; then
  $NOHUP $SH "$MODDIR/waiter.sh" "$PKG" >/dev/null 2>&1 &
else
  $SH "$MODDIR/waiter.sh" "$PKG" >/dev/null 2>&1 &
fi
echo $! > "$PIDFILE"

echo "$($DATE) action: $PKG" >> "$LOG"
echo "已切换 16:9 并启动 $PKG；退出后自动恢复 3:2。"
