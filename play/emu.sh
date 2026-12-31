#!/bin/bash
# starts the game on a virtual phone, plays a few taps and takes pictures
set -x; O=$1; mkdir -p $O
adb install -r play/app/build/outputs/apk/debug/app-debug.apk
adb logcat -c; adb shell wm size; adb shell settings put secure immersive_mode_confirmations confirmed
adb shell am start -W -n jetropolis.game/app.jetropolis.city.Main; sleep 25
shot(){ adb exec-out screencap -p > $O/$1.png; }
where(){ adb shell dumpsys activity activities | grep -m1 -E 'topResumedActivity|mResumedActivity'; }
shot 1-start; where
python3 play/tap.py "Done"; sleep 4; shot 2-name
python3 play/tap.py "Start building"; sleep 6; shot 3-city
python3 play/tap.py "Shop"; sleep 3; python3 play/tap.py "Coins"; sleep 3; shot 4-coins
adb shell input keyevent 4; sleep 2; where; python3 play/tap.py "Level 1"; sleep 3; python3 play/tap.py "Play"; sleep 5; shot 5-level; adb shell input keyevent 4; sleep 2; shot 6-paused; where
adb shell am force-stop jetropolis.game; adb shell am start -W -n jetropolis.game/app.jetropolis.city.Main; sleep 5; shot 7a; sleep 10; shot 7b; sleep 15; shot 7c; adb shell am force-stop jetropolis.game; adb shell am start -W -n jetropolis.game/app.jetropolis.city.Main; sleep 25; shot 7d; adb shell input keyevent 4; sleep 2; python3 play/tap.py 'Quit level'; sleep 3; adb shell wm size 1856x2160; adb shell wm density 420; sleep 8; shot 8-fold-city; python3 play/tap.py 'Level 1'; sleep 3; python3 play/tap.py 'Play'; sleep 6; shot 9-fold-level; adb shell wm size reset; adb shell wm density reset; adb shell input keyevent 4; sleep 2; python3 play/tap.py 'Quit level'; sleep 4
# a real gift card made for a player who does not exist: it proves the phone can check codes, and gives nothing
python3 play/tap.py 'Settings'; sleep 2; python3 play/tap.py 'Gift card'; sleep 2; python3 play/tap.py '#box'; sleep 2; for part in 'JET-AQkJ' 'CQkJAAAB' 'QUFBQUFB' 'QUEBAAGs' '2_0_hkDL' 'y-KYo-TQ' '_EyarvG9' 'EFXgQFBH' 'LQqtAQda' 'PGbbGB3c' 'Iwgmw_AV' 'YyKpsjpt' 'DJuIHMq5' 'l9msYuLc' 'Tqqi'; do adb shell input text "$part"; sleep 2; done; sleep 3; shot a-typed; python3 play/tap.py 'JET-AQkJCQkJAAABQUFBQUFBQUEBAAGs2_0_hkDLy-KYo-TQ_EyarvG9EFXgQFBHLQqtAQdaPGbbGB3cIwgmw_AVYyKpsjptDJuIHMq5l9msYuLcTqqi'; python3 play/tap.py 'Paste your code to get your power-ups. Each code works once.'; sleep 2; python3 play/tap.py 'Redeem'; sleep 3; shot a-gift; python3 play/tap.py 'This gift card is for a different player.'
adb shell input keyevent 4; sleep 3; where
adb logcat -d > $O/logcat.txt; grep -E 'FATAL|AndroidRuntime|chromium.*(Error|error)|BillingClient' $O/logcat.txt | head -40 > $O/problems.txt; grep -E 'chromium|Displayed|ANR|app.jetropolis' $O/logcat.txt | tail -60 > $O/last.txt; rm $O/logcat.txt; true
