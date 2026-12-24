"""Schreibt die Fragensammlung fuer die App: app/src/main/assets/woerter.txt
Je Zeile: WORT;stufe;Frage|Frage  (stufe l = leicht und mittelschwer, m = nur mittelschwer)
  pip install wordfreq && python3 woerterliste.py"""
import pathlib
from woerter import laden, eigene, haeufigkeit
ZIEL = pathlib.Path(__file__).parent.parent / 'app/src/main/assets/woerter.txt'
eig = eigene(); zeilen = []
for w, fragen in sorted(laden().items()):
    h = haeufigkeit(w)
    if w not in eig and h < 1.7: continue
    stufe = 'l' if h >= (2.9 if w in eig else 2.8) else 'm'
    texte = list(dict.fromkeys(f for f, _ in fragen))
    assert not any(c in f for f in texte for c in '|\n'), w
    zeilen.append(f"{w};{stufe};{'|'.join(texte)}")
ZIEL.write_text('\n'.join(zeilen) + '\n', encoding='utf8')
print(len(zeilen), 'Woerter,', sum(z.count('|') + 1 for z in zeilen), 'Fragen')
