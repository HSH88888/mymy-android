#!/bin/bash
# 가상 폰(에뮬레이터) 시뮬레이션 — 실제 유튜브 곡을 틀고 회전·홈·화면 끔을 거치며 기록을 모은다.
APK="$1"
OUT=sim
mkdir -p "$OUT"
mark() { adb shell log -t MyTapeLog "=== $1 ==="; echo "=== $1 ==="; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }

adb wait-for-device
adb install -r -g "$APK" || { echo "설치 실패"; exit 1; }
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 0
adb shell svc power stayon true
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb logcat -c
adb logcat -v time MyTapeLog:I chromium:W cr_media:W *:S > "$OUT/logcat.txt" &
LC=$!

VID=${SIM_VIDEO:-dQw4w9WgXcQ}
mark "앱 열고 $VID 재생"
adb shell am start -n com.hsh.mytape/.MainActivity --es sim_play "$VID"
sleep 50; shot 1-portrait
adb shell dumpsys audio | grep -iE "AudioPlaybackConfiguration|state:" | head -20 > "$OUT/audio-1.txt"

mark "회전: 가로"
adb shell settings put system user_rotation 1
sleep 30; shot 2-landscape
adb shell dumpsys audio | grep -iE "AudioPlaybackConfiguration|state:" | head -20 > "$OUT/audio-2.txt"

mark "회전: 세로"
adb shell settings put system user_rotation 0
sleep 20; shot 3-portrait

mark "홈으로 (백그라운드)"
adb shell input keyevent KEYCODE_HOME
sleep 25
adb shell dumpsys audio | grep -iE "AudioPlaybackConfiguration|state:" | head -20 > "$OUT/audio-3-home.txt"

mark "화면 끔"
adb shell input keyevent KEYCODE_SLEEP
sleep 25
adb shell dumpsys audio | grep -iE "AudioPlaybackConfiguration|state:" | head -20 > "$OUT/audio-4-off.txt"
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
mark "다시 켜고 앱 열기"
adb shell am start -n com.hsh.mytape/.MainActivity
sleep 10; shot 4-back

kill $LC 2>/dev/null
sleep 1
# 요약: 멈춤·재생 횟수, 곡 위치가 실제로 흘렀는지
{
  echo "pause 횟수: $(grep -c '영상 pause' "$OUT/logcat.txt")"
  echo "play 횟수:  $(grep -c '영상 play' "$OUT/logcat.txt")"
  echo "다툼 감지:  $(grep -c '다툼' "$OUT/logcat.txt")"
  echo "--- SIM 상태 (10초마다) ---"
  grep 'SIM 상태' "$OUT/logcat.txt" | awk 'NR%10==1'
} > "$OUT/summary.txt"
cat "$OUT/summary.txt"
exit 0
