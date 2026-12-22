PKG=com.gluna05.stopalarm
mkdir -p shots
shot(){ adb exec-out screencap -p > shots/$1.png; }
dump(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | sed 's/<node/\n<node/g' > /tmp/u.xml; }
tapre(){ dump; B=$(grep -E "$1" /tmp/u.xml | head -1 | grep -o '\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]' | tr -c '0-9\n' ' '); set -- $B; echo "TAP $B"; [ -n "$1" ] && adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 3; }
texts(){ dump; echo "SCREEN $1: $(grep -o ' text="[^"]*"' /tmp/u.xml | grep -v 'text=""' | head -12 | tr '\n' ' ')"; }
adb shell settings put global hide_error_dialogs 1; sleep 45; adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null
adb install app/build/outputs/apk/debug/app-debug.apk
for p in ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION POST_NOTIFICATIONS; do adb shell pm grant $PKG android.permission.$p; done
adb shell settings put secure location_mode 3; adb logcat -c
adb emu geo fix 2.1686 41.4500
adb shell am start -W -n $PKG/.MainActivity >/dev/null; sleep 10; dump; grep -q responding /tmp/u.xml && tapre 'text="Wait"'
tapre 'id/button_favourites'; texts emptyfav; grep -q 'responding' /tmp/u.xml && tapre 'text="Wait"'; adb shell input keyevent 4; sleep 1
S=$(date +%s%N); tapre 'id/button_lines'; texts lines
tapre 'id/search'; adb shell input text L61; sleep 2; adb shell input keyevent 111; sleep 1; texts search; shot a_search
tapre 'text="L61 → c. St'
for i in 1 2 3 4 5 6 7 8 9 10; do dump; grep -q 'cula)"' /tmp/u.xml && break; adb shell input swipe 540 1700 540 900 600; sleep 1; done
texts stops; shot b_stops
tapre 'cula\)"'; sleep 12; texts chosen; shot c_route
# next stop on the map: av. Barcelona - c. Mariona (or any stop near the center)
W=$(adb shell wm density | grep -o '[0-9]*' | tail -1); echo "DENSITY $W"
python3 - > /tmp/xy <<'P'
import math,subprocess,re
d=int(re.findall(r'\d+',subprocess.check_output(['adb','shell','wm','density']).decode())[-1])
x=open('/tmp/u.xml').read(); b=[int(v) for v in re.search(r'id/map"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]',x).groups()]
size=256*2**15
def px(lat,lon):
    s=math.sin(math.radians(lat)); return ((lon+180)/360*size,(0.5-math.log((1+s)/(1-s))/(4*math.pi))*size)
a=px(41.408687,2.021051); c=px(41.404756,2.02551)
print(round((b[0]+b[2])/2+c[0]-a[0]),round((b[1]+b[3])/2+c[1]-a[1]))
P
echo "MAPTAP $(cat /tmp/xy)"; adb shell input tap $(cat /tmp/xy); sleep 3; texts maptap; shot d_maptap
tapre 'id/button_favourites'; texts favdialog; tapre 'text="(SAVE|Save) '
adb shell am force-stop $PKG; sleep 1; adb shell am start -W -n $PKG/.MainActivity >/dev/null; sleep 5
tapre 'id/button_favourites'; texts favreopened; shot e_fav
tapre 'id/text1|text="av\. Barcelona'; texts favchosen
tapre 'id/button"'; for i in 1 2 3 4 5; do adb emu geo fix 2.1686 41.4500; sleep 3; done; texts trip
adb shell input keyevent 26
for i in $(seq 1 40); do adb emu geo fix 2.0255 41.4050; sleep 2; done
echo "RESULT $(adb shell dumpsys notification --noredact | grep -o 'android.text=.*Wake.*')"
echo "RESULT $(adb shell dumpsys audio | grep -E 'USAGE_ALARM' | grep -c 'state:started') alarm sounds"
adb shell input keyevent 224; sleep 2; shot f_ringing; tapre 'id/button"'
echo "RESULT after stop: $(adb shell dumpsys audio | grep -E 'USAGE_ALARM' | grep -c 'state:started') alarm sounds"
echo "RESULT crashes: $(adb logcat -d | grep -c 'FATAL EXCEPTION')"; adb logcat -d | grep -A12 'FATAL EXCEPTION'
adb logcat -d | grep -E "Displayed $PKG|Skipped [0-9]+ frames" | sed 's/^/RESULT /' | head
for f in a_search b_stops c_route d_maptap e_fav f_ringing; do convert shots/$f.png -resize 540x -quality 88 /tmp/$f.jpg; echo "IMGSTART $f"; base64 -w 1000 /tmp/$f.jpg | sed 's/^/IMGDATA /'; echo "IMGEND"; done
exit 0
