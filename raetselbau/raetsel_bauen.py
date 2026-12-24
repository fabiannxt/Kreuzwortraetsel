"""Baut alle Raetsel und schreibt app/src/main/assets/raetsel.json.

  pip install wordfreq && python3 raetsel_bauen.py [anzahl je Sorte] [sekunden je Versuch]

Bestehende Raetsel bleiben unveraendert, damit Spielstaende gueltig bleiben. Es kommen nur neue dazu.
"""
import json, subprocess, sys, pathlib, collections, tempfile
from concurrent.futures import ThreadPoolExecutor
from woerter import laden, haeufigkeit, eigene

ORT = pathlib.Path(__file__).parent
ZIEL = ORT.parent / 'app/src/main/assets/raetsel.json'
GROESSEN = {('klassisch', 'klein'): (9, 9), ('klassisch', 'mittel'): (11, 13),
            ('schweden', 'klein'): (8, 10), ('schweden', 'mittel'): (10, 13)}
ANZAHL = int(sys.argv[1]) if len(sys.argv) > 1 else 6
SEK = float(sys.argv[2]) if len(sys.argv) > 2 else 10
FRAGE_MAX_SCHWEDEN = 32

alle, eig = laden(), eigene()
benutzt = collections.Counter()
frage_benutzt = collections.Counter()

def erlaubt(w, stufe, art):
    h = haeufigkeit(w)
    grenze = (2.9 if w in eig else 2.8) if stufe == 'leicht' else (0 if w in eig else 1.7)
    return h >= grenze and fragen(w, art)

def fragen(w, art):
    return [f for f, _ in alle[w] if art == 'klassisch' or len(f) <= FRAGE_MAX_SCHWEDEN]

def folgen(g):
    h, b = len(g), len(g[0])
    for r in range(h):
        s = 0
        while s < b:
            e = s
            while e < b and g[r][e] != '.': e += 1
            if e - s > 1: yield (r, s, 'w', g[r][s:e])
            s = e + 1
    for s in range(b):
        r = 0
        while r < h:
            e = r
            while e < h and g[e][s] != '.': e += 1
            if e - r > 1: yield (r, s, 's', ''.join(g[x][s] for x in range(r, e)))
            r = e + 1

def fragefelder(g, woerter):
    """Ordnet jedem Wort ein leeres Nachbarfeld zu, hoechstens zwei Fragen je Feld."""
    leer = lambda r, s: r >= 0 and s >= 0 and g[r][s] == '.'
    kand = []
    for r, s, ri, _ in woerter:
        k = [(r, s - 1), (r - 1, s)] if ri == 'w' else [(r - 1, s), (r, s - 1)]
        kand.append([x for x in k if leer(*x)])
    belegt = collections.defaultdict(list)
    def setze(i, kap, gesehen):
        for f in kand[i]:
            if f in gesehen: continue
            gesehen.add(f)
            if len(belegt[f]) < kap: belegt[f].append(i); return True
            for j in list(belegt[f]):
                if setze(j, kap, gesehen): belegt[f].remove(j); belegt[f].append(i); return True
        return False
    offen = [i for i in range(len(woerter)) if not setze(i, 1, set())]
    for i in offen:
        if not setze(i, 2, set()): return None
    return {i: f for f, l in belegt.items() for i in l}

def versuch(art, b, h, saat, datei):
    p = subprocess.run(['/tmp/bauen', str(int(art == 'schweden')), str(b), str(h), str(saat), str(SEK)],
                       stdin=open(datei), capture_output=True, text=True)
    if p.returncode: return None
    g = p.stdout.split(); w = list(folgen(g)); wert = float(p.stderr.split()[0]); ff = None
    if art == 'schweden':
        ff = fragefelder(g, w)
        if ff is None: return None
        wert += 1.5 * (sum(z.count('.') for z in g) - len(set(ff.values())))
    return wert, g, w, ff

def baue(art, groesse, stufe, nr):
    b, h = GROESSEN[art, groesse]
    with tempfile.NamedTemporaryFile('w', suffix='.txt', delete=False) as f:
        for w in alle:
            if erlaubt(w, stufe, art): f.write(f'{w} {0.6 * benutzt[w]:.2f}\n')
    saat = hash_(art, groesse, stufe, nr); beste = None; runde = 0
    while (beste is None and runde < 12) or runde < 2:
        with ThreadPoolExecutor(2) as ex:
            for x in ex.map(lambda k: versuch(art, b, h, saat + k, f.name), (2 * runde, 2 * runde + 1)):
                if x and (beste is None or x[0] < beste[0]): beste = x
        runde += 1
    wert, g, w, ff = beste
    nummer = {}
    for r, s in sorted({(r, s) for r, s, _, _ in w}): nummer[r, s] = len(nummer) + 1
    ordnung = sorted(range(len(w)), key=lambda i: (w[i][2] == 's', w[i][0], w[i][1]))
    aus = []
    for i in ordnung:
        r, s, ri, wort = w[i]
        fr = min(fragen(wort, art), key=lambda x: (frage_benutzt[wort, x], len(x) if art == 'schweden' else 0))
        e = {'n': nummer[r, s], 'z': r, 's': s, 'r': ri, 'l': len(wort), 'f': fr}
        if ff: e['fz'], e['fs'] = ff[i]
        aus.append(e); merke(wort, fr)
    print(art, groesse, stufe, nr, round(wert, 1), len(w), 'Woerter', *g, sep=' ', flush=True)
    return {'id': f'{art[0]}-{groesse}-{stufe}-{nr:02d}', 'art': art, 'groesse': groesse, 'stufe': stufe, 'nr': nr, 'gitter': g, 'woerter': aus}

def merke(wort, frage):
    benutzt[wort] += 1; frage_benutzt[wort, frage] += 1

def hash_(*a):
    import zlib
    return zlib.crc32(repr(a).encode()) % 10**8

def main():
    subprocess.run(['g++', '-O3', '-march=native', '-std=c++20', '-o', '/tmp/bauen', str(ORT / 'bauen.cpp')], check=True)
    liste = json.loads(ZIEL.read_text(encoding='utf8'))['raetsel'] if ZIEL.exists() else []
    for p in liste:
        for w in p['woerter']:
            merke(''.join(p['gitter'][w['z'] + (i if w['r'] == 's' else 0)][w['s'] + (i if w['r'] == 'w' else 0)] for i in range(w['l'])), w['f'])
    da = {p['id'] for p in liste}
    for nr in range(1, ANZAHL + 1):
        for art, groesse in GROESSEN:
            for stufe in ('leicht', 'mittel'):
                if f'{art[0]}-{groesse}-{stufe}-{nr:02d}' in da: continue
                liste.append(baue(art, groesse, stufe, nr))
                ZIEL.parent.mkdir(parents=True, exist_ok=True)
                kopf = '{"fassung":1,"raetsel":[\n'
                ZIEL.write_text(kopf + ',\n'.join(json.dumps(p, ensure_ascii=False, separators=(',', ':')) for p in liste) + '\n]}\n', encoding='utf8')

if __name__ == '__main__': main()
