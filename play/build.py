#!/usr/bin/env python3
"""Puts the game into the Google Play app: python3 play/build.py
The app bundle itself is built on GitHub (see .github/workflows/play.yml), then signed with the private key."""
import base64, json, os, re
os.chdir(os.path.dirname(os.path.abspath(__file__)) + '/..')
v = json.load(open('play/version.json')); s = open('game/index.html').read()
def one(a, b):
    global s
    assert s.count(a) == 1, a; s = s.replace(a, b)
font = base64.b64encode(open('game/outfit.woff2', 'rb').read()).decode()
s, c = re.subn(r'<link rel="stylesheet" href="https://fonts[^>]*>', "<style>@font-face{font-family:Outfit;src:url(data:font/woff2;base64," + font + ") format('woff2');font-weight:100 900}</style>", s); assert c == 1
key = re.search(r"KEY='([^']+)'", s).group(1)
# a second copy of every save goes to the app, and comes back on a new phone
one('<title>', """<script>{const K='%s',D=window.Droid,set=Storage.prototype.setItem;try{const o=D?.kept();if(o&&!localStorage.getItem(K))localStorage.setItem(K,o)}catch(e){}Storage.prototype.setItem=function(k,v){set.call(this,k,v);if(k===K)try{D?.keep(String(v))}catch(e){}}}</script><title>""" % key)
s, c = re.subn(r'<meta name="claude:search"[^>]*>\n?', '', s); assert c == 1
one('</body>', open('play/play-only.html').read().replace('@VERSION@', v['name']) + '</body>')
os.makedirs('play/app/src/main/assets', exist_ok=True)
open('play/app/src/main/assets/index.html', 'w', newline='\n').write(s)
open('play/app/src/main/assets/font-license.txt', 'w').write(open('game/font-license.txt').read())
print('Play game ready:', v['name'], 'code', v['code'])
