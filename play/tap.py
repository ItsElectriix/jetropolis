import re, subprocess, sys
sh = lambda *a: subprocess.run(['adb', *a], capture_output=True, text=True).stdout
sh('shell', 'uiautomator', 'dump', '/sdcard/u.xml'); x = sh('shell', 'cat', '/sdcard/u.xml')
for n in re.findall(r'<node [^>]*>', x):
    t = re.search(r' text="([^"]*)"', n)[1]; d = re.search(r'content-desc="([^"]*)"', n)[1]
    if sys.argv[1] in (t.strip(), d.strip()):
        a, b, c, e = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())
        sh('shell', 'input', 'tap', str((a + c) // 2), str((b + e) // 2)); print('tapped', sys.argv[1]); break
else: print('NOT FOUND', sys.argv[1], re.findall(r' text="([^"]+)"', x)[:40])
