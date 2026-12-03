# Cineasy · 汉字积木

App Android per imparare il cinese "a mattoni": pochi caratteri per volta, prima il perché, poi ascolto e parlato.

## Cosa fa

- **15 lezioni** dal corso "Cinese a mattoni" (`course/corso.md`).
- **Caratteri · 汉字**: pinyin, significato, componenti e logica, con audio.
- **Parole · 词语**: ogni parola e frase ha una **scena semplificata** (es. 🔔 "Suonano al campanello" → 🚪 "Apro la porta" → 开门).
- **Ascolto · 听力**: senti una parola e scegli cosa significa.
- **Parlato · 口语**: vedi la scena, dici la frase in cinese, il telefono ti corregge.
- Tasti in italiano e cinese, palette della Cina antica (carta di riso, cinabro, giada, ocra, indaco).

Audio e riconoscimento usano i servizi del telefono (sintesi vocale Google con voce cinese, riconoscimento vocale Google).

## Struttura

- `course/corso.md` — testo del corso (fonte).
- `course/scene.json` — scene e icone per parole, frasi e caratteri.
- `scripts/build_course.py` — genera `corso.json` e controlla la regola "solo caratteri già visti".
- `app/` — app Android (Kotlin + Jetpack Compose).

## Scaricare l'APK

Ogni push compila l'APK su GitHub Actions: tab **Actions** → ultima esecuzione → artifact `cineasy-debug-apk`.

## Modificare il corso

1. Modifica `course/corso.md` e/o `course/scene.json`.
2. `python3 scripts/build_course.py`
3. Commit di tutto, compresi i `corso.json` generati.
