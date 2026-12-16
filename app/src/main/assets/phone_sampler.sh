#!/system/bin/sh
# Flare 手机端会话采样器：phone_sampler.sh <会话目录> <包名>
# 只读取 sysfs 和 SurfaceFlinger，不修改任何系统设置，对 Uperf 模块零侵入

DIR="$1"
PKG="$2"
[ -z "$DIR" ] && exit 1
[ -z "$PKG" ] && PKG=unknown

OUT="$DIR/samples.csv"
STOP="$DIR/stop"
INTERVAL=2
MAX_SEC=14400

find_tz() {
  for z in /sys/class/thermal/thermal_zone*; do
    t=$(cat "$z/type" 2>/dev/null)
    case "$t" in
      "$1"|"$1"-*) echo "$z/temp"; return ;;
    esac
  done
}
T_CPU=$(find_tz cpu-0-0)
T_BIG=$(find_tz cpu-1-0)
T_GPU=$(find_tz gpuss-0)
T_BAT=$(find_tz battery)

find_layer() {
  list=$(dumpsys SurfaceFlinger --list 2>/dev/null | tr -d '\r')
  # 同时兼容 SurfaceView[pkg/...#0 与 SurfaceView - pkg/...#0 两种命名
  l=$(echo "$list" | grep -F "SurfaceView" | grep -F "$PKG" | grep -F "#0" | grep -v "Background for" | head -n 1)
  [ -z "$l" ] && l=$(echo "$list" | grep -F "SurfaceView" | grep -F "$PKG" | grep -v "Background for" | head -n 1)
  # Android 11 及更早的机型可能没有 SurfaceView 层，退回 ActivityRecord 层取帧
  [ -z "$l" ] && l=$(echo "$list" | grep -F "ActivityRecord" | grep -F "$PKG" | grep -F "#0" | head -n 1)
  [ -z "$l" ] && l=$(echo "$list" | grep -F "$PKG" | grep -F "#0" | head -n 1)
  echo "$l" | sed 's/^[[:space:]]*//; s/[[:space:]]*$//'
}

top_pkg() {
  dumpsys activity activities 2>/dev/null | grep -m1 -E 'topResumedActivity|mResumedActivity' \
    | sed -n 's/.* u[0-9]* \([^/ ]*\).*/\1/p'
}

echo "time fps framegap c0 c4 c7 c7max gpu gpu_busy tcpu tbig tgpu tbat memavail bat_ma bat_pct fg" > "$OUT"

start=$(date +%s)
last_fg=""
layer=""
lk=0
last_present=0
stale=0
seen=0
misses=0

while :; do
  now=$(date +%s)
  elapsed=$((now - start))
  [ $elapsed -ge "$MAX_SEC" ] && break
  [ -f "$STOP" ] && break

  fg=$(top_pkg)
  [ -z "$fg" ] && fg=unknown

  if [ "$seen" = "0" ]; then
    if [ "$fg" = "$PKG" ]; then
      seen=1
    elif [ $elapsed -ge 45 ]; then
      break
    fi
  else
    if [ "$fg" != "$PKG" ]; then
      misses=$((misses + 1))
      [ "$misses" -ge 3 ] && break
    else
      misses=0
    fi
  fi

  ts=$(date +%H:%M:%S)
  c0=$(cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq 2>/dev/null)
  c4=$(cat /sys/devices/system/cpu/cpu4/cpufreq/scaling_cur_freq 2>/dev/null)
  c7=$(cat /sys/devices/system/cpu/cpu7/cpufreq/scaling_cur_freq 2>/dev/null)
  c7m=$(cat /sys/devices/system/cpu/cpu7/cpufreq/scaling_max_freq 2>/dev/null)
  g=$(cat /sys/class/kgsl/kgsl-3d0/gpuclk 2>/dev/null)
  busy=$(cat /sys/class/kgsl/kgsl-3d0/gpu_busy_percentage 2>/dev/null | tr -d ' %')
  [ -z "$busy" ] && busy=0

  t_cpu=$([ -n "$T_CPU" ] && cat "$T_CPU" 2>/dev/null)
  t_big=$([ -n "$T_BIG" ] && cat "$T_BIG" 2>/dev/null)
  t_gpu=$([ -n "$T_GPU" ] && cat "$T_GPU" 2>/dev/null)
  t_bat=$([ -n "$T_BAT" ] && cat "$T_BAT" 2>/dev/null)

  mem=$(awk '/MemAvailable/{print $2}' /proc/meminfo 2>/dev/null)
  bma=$(cat /sys/class/power_supply/battery/current_now 2>/dev/null)
  [ -n "$bma" ] && bma=$((bma / 1000))
  bpct=$(cat /sys/class/power_supply/battery/capacity 2>/dev/null)

  [ -z "$c0" ] && c0=0
  [ -z "$c4" ] && c4=0
  [ -z "$c7" ] && c7=0
  [ -z "$c7m" ] && c7m=0
  [ -z "$g" ] && g=0
  [ -z "$t_cpu" ] && t_cpu=0
  [ -z "$t_big" ] && t_big=0
  [ -z "$t_gpu" ] && t_gpu=0
  [ -z "$t_bat" ] && t_bat=0
  [ -z "$mem" ] && mem=0
  [ -z "$bma" ] && bma=0
  [ -z "$bpct" ] && bpct=0

  if [ "$fg" != "$last_fg" ]; then
    last_fg="$fg"
    lk=0
    layer=$(find_layer)
    [ -n "$layer" ] && echo "layer: $layer" >> "$DIR/layer.log"
  else
    lk=$((lk + 1))
    [ $((lk % 5)) -eq 0 ] && layer=$(find_layer)
  fi

  fps=0
  gap=0
  present=0
  if [ -n "$layer" ]; then
    vals=$(dumpsys SurfaceFlinger --latency "$layer" 2>/dev/null | awk '
      NR==1{next}
      NF>=3 && $2>0 && $2<1000000000000000{
        t=$2
        if(n>0){ d=t-prev; if(d>0 && d<1000000000){ g=d/1000000; if(g>mg) mg=g } }
        if(min==""||t<min) min=t
        if(t>max) max=t
        prev=t; n++
      }
      END{
        f=0
        if(n>1 && max>min) f=(n-1)*1000000000/(max-min)
        printf "%d %d %d", int(f+0.5), int(mg+0.5), max/1000000
      }')
    set -- $vals
    fps=${1:-0}
    gap=${2:-0}
    present=${3:-0}
    if [ "$present" = "$last_present" ]; then
      stale=$((stale + 1))
      [ "$stale" -ge 2 ] && fps=0
    else
      stale=0
    fi
    last_present=$present
  fi

  echo "$ts $fps $gap $c0 $c4 $c7 $c7m $((g / 1000000)) $busy $t_cpu $t_big $t_gpu $t_bat $mem $bma $bpct $fg" >> "$OUT"
  sleep "$INTERVAL"
done
echo "END $(date +%s)" >> "$OUT"
