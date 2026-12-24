"""Bedient die App im Emulator wie ein Mensch, macht Bilder und bricht bei einem Absturz ab.
Aufruf: probelauf.py APK PAKET"""
import json, pathlib, re, subprocess, sys, time

APK, PAKET = sys.argv[1:3]
BILDER = pathlib.Path('bilder'); BILDER.mkdir(exist_ok=True)

def adb(*a, roh=False):
    r = subprocess.run(['adb', *a], capture_output=True, timeout=120)
    return r.stdout if roh else r.stdout.decode(errors='replace')

def bild(name):
    (BILDER / f'{name}.png').write_bytes(adb('exec-out', 'screencap', '-p', roh=True))
    if not adb('shell', 'pidof', PAKET).strip():
        print(adb('logcat', '-d', '-b', 'crash')); sys.exit(f'App läuft nicht mehr bei: {name}')

def finde(muster, versuche=6):
    for _ in range(versuche):
        adb('shell', 'uiautomator', 'dump', '/sdcard/ui.xml')
        x = adb('shell', 'cat', '/sdcard/ui.xml')
        for k in re.findall('<node [^>]*>', x):
            t = re.search(r' text="([^"]*)"', k)[1]; d = re.search(r'content-desc="([^"]*)"', k)[1]
            if re.fullmatch(muster, t) or re.fullmatch(muster, d):
                a, b, c, e = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', k).groups())
                return (a + c) // 2, (b + e) // 2
        time.sleep(1)
    bild('nicht-gefunden'); print(x); sys.exit(f'Nicht gefunden: {muster}')

def tippe(muster, warte=0.8):
    x, y = finde(muster); adb('shell', 'input', 'tap', str(x), str(y)); time.sleep(warte)

adb('install', '-r', APK)
adb('logcat', '-c')
adb('shell', 'am', 'start', '-W', '-n', f'{PAKET}/io.github.fabiannxt.kreuzwortraetsel.MainActivity')
finde('Rätsel 1, .*', 20); bild('01-uebersicht')
raetsel = {r['id']: r for r in json.load(open('app/src/main/assets/raetsel.json', encoding='utf8'))['raetsel']}

# Klassisches Rätsel ganz lösen: immer den Buchstaben des nächsten offenen Feldes tippen, wie es die App auch tut.
r = raetsel['k-klein-leicht-01']; g = r['gitter']; b = len(g[0])
felder = [[(w['z'] + (i if w['r'] == 's' else 0), w['s'] + (i if w['r'] == 'w' else 0)) for i in range(w['l'])] for w in r['woerter']]
tippe('Rätsel 1, .*', 1.5); bild('02-klassisch-neu')
tasten = {c: finde(c) for c in {x for z in g for x in z if x != '.'}}
voll = set(); wort = 0; n = 0; alle = {f for w in felder for f in w}
while voll != alle:
    f = next(f for f in felder[wort] if f not in voll)
    x, y = tasten[g[f[0]][f[1]]]; adb('shell', 'input', 'tap', str(x), str(y)); voll.add(f); n += 1
    if n == 12: time.sleep(0.8); bild('03-klassisch-mitten')
    if all(q in voll for q in felder[wort]):
        wort = next((k % len(felder) for k in range(wort + 1, wort + len(felder)) if any(q not in voll for q in felder[k % len(felder)])), wort)
finde('Geschafft!'); time.sleep(1.2); bild('04-geschafft')
tippe('Zur Übersicht'); bild('05-uebersicht-gelöst'.replace('ö', 'oe'))

tippe('Schwedenrätsel'); tippe('Rätsel 1, .*', 1.5)
for c in 'ABC': tippe(c, 0.1)
tippe('Menü'); bild('06-menue'); tippe('Fehler prüfen'); bild('07-schweden-klein')
tippe('Menü'); tippe('Alle Fragen'); bild('08-alle-fragen'); adb('shell', 'input', 'keyevent', 'BACK'); time.sleep(0.6)
tippe('Zurück'); tippe('Mittelgroß'); tippe('Rätsel 1, .*', 1.5); bild('09-schweden-mittel')
adb('shell', 'cmd', 'uimode', 'night', 'yes'); time.sleep(2.5); bild('10-dunkel')
adb('shell', 'settings', 'put', 'system', 'accelerometer_rotation', '0')
adb('shell', 'settings', 'put', 'system', 'user_rotation', '1'); time.sleep(2.5); bild('11-quer')
adb('shell', 'settings', 'put', 'system', 'user_rotation', '0'); time.sleep(2)
tippe('Zurück'); tippe('Klassisch'); tippe('Rätsel 1, .*', 1.5); bild('12-dunkel-klassisch-mittel')
tippe('Zurück'); tippe('Einstellungen'); bild('13-einstellungen')

# Beenden und neu starten: Der gelöste Stand muss noch da sein.
adb('shell', 'input', 'keyevent', 'HOME'); time.sleep(1.5); adb('shell', 'am', 'force-stop', PAKET)
adb('shell', 'cmd', 'uimode', 'night', 'no')
adb('shell', 'am', 'start', '-W', '-n', f'{PAKET}/io.github.fabiannxt.kreuzwortraetsel.MainActivity')
tippe('Klein'); finde('Rätsel 1, gelöst'); bild('14-nach-neustart')

# Neues Rätsel bauen und die Zeit messen, einmal klein und einmal die aufwendigste Sorte.
t = time.time(); tippe('Neues Rätsel|Nochmal versuchen', 0.2); bild('15-wird-gebaut')
finde('Klassisch 7', 90); print(f'Klassisch klein: {time.time() - t:.0f} s'); time.sleep(0.8); bild('16-neues-raetsel')
tippe('Menü'); tippe('Frage nicht mehr zeigen'); bild('17-ausgeblendet')
tippe('A', 0.1); tippe('Zurück'); finde('Rätsel 7, .*'); bild('18-uebersicht-neu')
tippe('Schwedenrätsel'); tippe('Mittelgroß')
t = time.time(); tippe('Neues Rätsel|Nochmal versuchen', 0.2)
finde('Schwedenrätsel 7', 200); print(f'Schwedenrätsel mittelgroß: {time.time() - t:.0f} s'); time.sleep(0.8); bild('19-neues-schweden')
tippe('Zurück'); tippe('Einstellungen'); adb('shell', 'input', 'swipe', '500', '1700', '500', '900'); time.sleep(1); bild('20-einstellungen')
adb('shell', 'input', 'keyevent', 'HOME'); time.sleep(1.5); adb('shell', 'am', 'force-stop', PAKET)
adb('shell', 'am', 'start', '-W', '-n', f'{PAKET}/io.github.fabiannxt.kreuzwortraetsel.MainActivity')
finde('Rätsel 7, .*'); bild('21-neu-nach-neustart')
if 'FATAL EXCEPTION' in adb('logcat', '-d'): print(adb('logcat', '-d', '-b', 'crash')); sys.exit('Absturz im Protokoll')
print('Probelauf ok')
