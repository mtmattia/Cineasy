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

## Scaricare e aggiornare l'APK

- Ogni push su `main` compila l'app e pubblica una **release** con `cineasy.apk`: apri [Releases](https://github.com/mtmattia/Cineasy/releases/latest) dal telefono e tocca il file.
- Dall'app: in home la scheda **Aggiornamenti · 更新** controlla la release più recente (all'avvio, al massimo ogni 6 ore, se l'opzione *Automatico* è attiva) e permette di scaricarla e installarla. Android non consente l'installazione silenziosa: l'ultimo passo è un tocco su *Installa*.
- Alla prima installazione Android chiede di consentire "installa app sconosciute" a Cinese a mattoni.

### Firma dell'APK

Gli aggiornamenti vengono accettati solo se l'APK è firmato sempre con la stessa chiave. `app/cineasy.keystore` è **volutamente nel repo** (password in `app/build.gradle.kts`): il repo è pubblico e l'app personale, quindi la firma serve a far riconoscere gli aggiornamenti, non a proteggere dall'abuso. Se un giorno l'app va su un negozio, genera una chiave privata e passala alla CI con `KEYSTORE_FILE` e `KEYSTORE_PASSWORD`.

## Modificare il corso

1. Modifica `course/corso.md` e/o `course/scene.json`.
2. `python3 scripts/build_course.py`
3. Commit di tutto, compresi i `corso.json` generati.
