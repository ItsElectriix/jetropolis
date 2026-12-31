import re, subprocess, sys, time
sh = lambda *a: subprocess.run(['adb', *a], capture_output=True, text=True).stdout
for go in range(6):
    sh('shell', 'uiautomator', 'dump', '/sdcard/u.xml'); x = sh('shell', 'cat', '/sdcard/u.xml')
    for n in re.findall(r'<node [^>]*>', x):
        t = re.search(r' text="([^"]*)"', n)[1]; d = re.search(r'content-desc="([^"]*)"', n)[1]
        if sys.argv[1] in (t.strip(), d.strip()) or sys.argv[1] == '#box' and 'EditText' in n:
            a, b, c, e = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())
            sh('shell', 'input', 'tap', str((a + c) // 2), str((b + e) // 2)); print('tapped', sys.argv[1]); sys.exit()
    time.sleep(3)
print('NOT FOUND', sys.argv[1], re.findall(r' text="([^"]+)"', x)[-30:])
