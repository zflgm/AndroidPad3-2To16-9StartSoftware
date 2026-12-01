#!/system/bin/sh
# 开机只做一次清理：防止上次会话异常退出后残留全局 16:9
while [ "$(/system/bin/getprop sys.boot_completed)" != "1" ]; do
  /system/bin/sleep 2
done
/system/bin/wm size reset
/system/bin/settings put system accelerometer_rotation 1
/system/bin/settings put system user_rotation 0
