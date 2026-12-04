#!/usr/bin/env python3
"""corso.md -> corso.json + controllo regola "solo caratteri già visti".

Uso: python3 scripts/build_course.py [--check]
  --check  non scrive il JSON, esce 1 se ci sono errori.
"""
import json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MD, SCENE = ROOT / "course/corso.md", ROOT / "course/scene.json"
OUTS = [ROOT / "course/corso.json", ROOT / "app/src/main/assets/corso.json"]
HAN = re.compile(r"[⺀-⿟㐀-鿿豈-﫿]")


def cells(line):
    return [c.strip() for c in line.strip().strip("|").split("|")]


def parse(text):
    lessons, cur, sec = [], None, None
    lines = text.splitlines()
    i = 0
    while i < len(lines):
        ln = lines[i]
        m = re.match(r"## Lezione (\d+) · (.+)", ln)
        if m:
            cur = {"n": int(m[1]), "titolo": m[2].strip(), "caratteri": [], "parole": [], "frasi": []}
            lessons.append(cur); sec = None
        elif ln.startswith("### "):
            sec = ln[4:].strip().lower()
        elif cur and ln.startswith("|") and not ln.startswith("|---") and not re.match(r"\| (Carattere|Parola) \|", ln):
            c = cells(ln)
            if sec == "caratteri":
                comp = re.match(r"^((?:\S\s*\+\s*)+\S)\s*→\s*(.*)$", c[3])
                cur["caratteri"].append({
                    "hanzi": c[0], "pinyin": c[1], "significato": c[2],
                    "componenti": [x.strip() for x in comp[1].split("+")] if comp else [],
                    "logica": comp[2] if comp else c[3],
                })
            elif sec == "parole":
                lett, _, nota = c[3].partition(" — ")
                cur["parole"].append({"hanzi": c[0], "pinyin": c[1], "significato": c[2],
                                      "alla_lettera": lett.strip(), "nota": nota.strip()})
        elif cur and sec == "frasi" and ln.startswith("- **"):
            m = re.match(r"- \*\*(.+?)\*\* · (.+?) — \*(.+?)\*", ln)
            nxt = lines[i + 1].strip() if i + 1 < len(lines) else ""
            m2 = re.match(r"Alla lettera: (.+?)\. (.*)$", nxt)
            cur["frasi"].append({"hanzi": m[1], "pinyin": m[2], "traduzione": m[3],
                                 "alla_lettera": m2[1] if m2 else "", "nota": m2[2] if m2 else nxt})
            i += 1
        i += 1
    return lessons


def check(lessons):
    errors, warnings, seen = [], [], set()
    for L in lessons:
        tag = f"L{L['n']}"
        for c in L["caratteri"]:
            for comp in c["componenti"]:
                if comp not in seen:
                    errors.append(f"{tag} {c['hanzi']}: componente {comp} non ancora visto")
            for h in HAN.findall(c["logica"]):
                if h not in seen and h != c["hanzi"]:
                    warnings.append(f"{tag} {c['hanzi']}: la spiegazione cita {h}, non ancora visto")
            seen.add(c["hanzi"])
        for kind in ("parole", "frasi"):
            for it in L[kind]:
                for h in HAN.findall(it["hanzi"]):
                    if h not in seen:
                        errors.append(f"{tag} {kind} {it['hanzi']}: {h} non ancora visto")
                for h in HAN.findall(it.get("nota", "")):
                    if h not in seen:
                        warnings.append(f"{tag} {kind} {it['hanzi']}: la nota cita {h}, non ancora visto")
    return errors, warnings


def attach_scenes(lessons, errors):
    data = json.loads(SCENE.read_text(encoding="utf-8"))
    seen, items = set(), []
    for L in lessons:
        for c in L["caratteri"]:
            seen.add(c["hanzi"])
        items += [(it["hanzi"], it["pinyin"], it.get("significato") or it["traduzione"])
                  for it in L["parole"] + L["frasi"]]
        for c in L["caratteri"]:
            ex = next((i for i in items if c["hanzi"] in i[0]), None)
            if ex is None and c["hanzi"] in data.get("esempi", {}):
                ex = tuple(data["esempi"][c["hanzi"]])
                bad = [h for h in HAN.findall(ex[0]) if h not in seen]
                if bad:
                    errors.append(f"L{L['n']} esempio {ex[0]} per {c['hanzi']}: {''.join(bad)} non ancora visti")
            c["esempio"] = {"hanzi": ex[0], "pinyin": ex[1], "significato": ex[2]} if ex else None
            c["icona"] = data["icone"].get(c["hanzi"], "")
            if not c["icona"]:
                errors.append(f"L{L['n']} {c['hanzi']}: manca l'icona in scene.json")
        for kind in ("parole", "frasi"):
            for it in L[kind]:
                sc = data["scene"].get(it["hanzi"])
                if not sc:
                    errors.append(f"L{L['n']} {it['hanzi']}: manca la scena in scene.json")
                it["scena"] = [{"emoji": e, "testo": t} for e, t in (sc or [])]


def main():
    lessons = parse(MD.read_text(encoding="utf-8"))
    errors, warnings = check(lessons)
    attach_scenes(lessons, errors)
    for w in warnings: print("AVVISO ", w)
    for e in errors: print("ERRORE ", e)
    nc = sum(len(L["caratteri"]) for L in lessons)
    print(f"{len(lessons)} lezioni, {nc} caratteri, {len(errors)} errori, {len(warnings)} avvisi")
    if "--check" not in sys.argv:
        for out in OUTS:
            out.parent.mkdir(parents=True, exist_ok=True)
            out.write_text(json.dumps({"titolo": "Cinese a mattoni", "lezioni": lessons},
                                      ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    sys.exit(1 if errors else 0)


if __name__ == "__main__":
    main()
