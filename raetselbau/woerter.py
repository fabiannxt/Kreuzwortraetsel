"""Laedt eigene Fragen und KWDB, filtert sie und schaetzt die Schwierigkeit ueber die Worthaeufigkeit."""
import csv, itertools, re, pathlib
from functools import lru_cache
from wordfreq import zipf_frequency
ORT = pathlib.Path(__file__).parent

def schreibweisen(w):
    w = w.lower()
    teile = re.split('(ae|oe|ue|ss)', w)
    um = {'ae': 'ä', 'oe': 'ö', 'ue': 'ü', 'ss': 'ß'}
    return {''.join(x) for x in itertools.product(*[(t, um[t]) if t in um else (t,) for t in teile])}

@lru_cache(None)
def haeufigkeit(w):
    return max(zipf_frequency(x, 'de') for x in schreibweisen(w))

def normal(s):
    s = s.lower()
    for a, b in (('ä', 'ae'), ('ö', 'oe'), ('ü', 'ue'), ('ß', 'ss')): s = s.replace(a, b)
    return s

def verraet(wort, frage):
    """Steckt ein grosses Stueck der Loesung schon in der Frage?"""
    w, f = normal(wort), normal(frage)
    k = 5 if len(w) >= 7 else len(w)
    if len(w) <= 4: return w in re.findall('[a-z]+', f)
    return any(w[i:i + k] in f for i in range(len(w) - k + 1))

SCHWEIZ = [('Süss', 'Süß'), ('süss', 'süß'), ('müssig', 'müßig'), ('Spass', 'Spaß'), ('spass', 'spaß'), ('gross', 'groß'), ('Gross', 'Groß'),
           ('Grösse', 'Größe'), ('weiss', 'weiß'), ('Weiss', 'Weiß'), ('Strasse', 'Straße'), ('strasse', 'straße'), ('heiss', 'heiß'),
           ('Fuss', 'Fuß'), ('fuss', 'fuß'), ('ausser', 'außer'), ('Ausser', 'Außer'), ('mässig', 'mäßig'), ('stoss', 'stoß'), ('Gefäss', 'Gefäß'), ('gemäss', 'gemäß')]

def deutsch(f):
    for a, b in SCHWEIZ: f = f.replace(a, b)
    return re.sub(' +', ' ', f).strip()

gesperrt = {z.strip() for z in (ORT / 'gesperrt.txt').read_text(encoding='utf8').splitlines() if z.strip() and z[0] != '#'}

# Fragen nach Marken und nach Nachnamen einzelner Personen sind reines Spezialwissen
UNBELIEBT = re.compile(r'marke$|CH-|Eidgenoss|bürgerl\. Name|Vorname (der|des|von)|\([A-Z][a-zé]+\)$')

def laden():
    """-> {WORT: [(frage, quelle)]}"""
    d = {}
    for z in csv.DictReader(open(ORT / 'eigene_fragen.csv', encoding='utf8'), delimiter=';'):
        d.setdefault(z['antwort'], []).append((z['frage'], 'eigen'))
    zeilen = (l for l in open(ORT / 'kwdb/kwdb_opendataset.csv', encoding='utf-8-sig') if l[0] != '#')
    for z in csv.DictReader(zeilen):
        d.setdefault(z['answer'].upper(), []).append((deutsch(z['question']), 'kwdb'))
    out = {}
    for w, fs in d.items():
        if w in gesperrt or not 3 <= len(w) <= 12: continue
        fs = [f for f in fs if not (f[1] == 'kwdb' and UNBELIEBT.search(f[0])) and not verraet(w, f[0]) and len(f[0]) >= 3]
        if fs: out[w] = fs
    return out

def eigene():
    return {z['antwort'] for z in csv.DictReader(open(ORT / 'eigene_fragen.csv', encoding='utf8'), delimiter=';')}
