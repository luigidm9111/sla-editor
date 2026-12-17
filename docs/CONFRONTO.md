# Confronto frontend SLA Editor vs figure della tesi (2016)

Screenshot della replica: `docs/img/d-*.png` (desktop 1280px) e `docs/img/m-*.png` (mobile 390px, DPR 2).
Figure della tesi: `slaeditor-spec/screenshots/`. Dati di test: backend reale (vedi `backend/BACKEND.md`), utente "demo user".

## Differenze desktop (rispetto alle figure)
| Figura | Differenza osservata |
|---|---|
| Fig. 18 Benvenuto | Le figure della tesi sono riprese in una finestra stretta (~700px): il jumbotron è più compatto e il titolo "Threat Modeling & Security Controls Selection" va a capo. A 1280px la replica lo mostra su una riga. Footer: nome dell'autore sostituito da "© demo user 2015". Testo piccolo (12px) e `dl-horizontal` come nell'originale. |
| Fig. 21 Barra passi | Stessa struttura a frecce, step attivo `#428bca`, inattivi grigio chiaro. Nella tesi la finestra stretta manda a capo dopo "Ranking" (4+3+1); a 1280px la replica va a capo dopo "Metrics (1)" (6+2). Il passo attivo nella tesi è "Insert System Detail" (figura di esempio), nella replica quello della pagina corrente. |
| Fig. 22-24 Componenti | Layout e testi uguali. Tipi di componente: 3 categorie dal data set della tesi (la lista esatta del DB originale non è nota). Modale questionario: 15 domande sì/no, testi della tesi. |
| Fig. 28-30 Risk rating | Stessi 4 gruppi × 4 fattori, stessi colori, tooltip grigio sul click/hover. Con gli stessi valori (8,9,9,9,9,9,0,0) la replica calcola LIKELIHOOD 6.625 / MEDIUM come in tesi. Differenza: gli input sono `type=number` (frecce spinner del browser) invece di testo semplice. |
| Fig. 31-33 Controlli | Tasti "Suggested Controls / All controls / Only Required / Select All / Clear All" e lettere STRIDE verticali sono ricostruiti dalla descrizione; lo stile esatto dei pulsanti attivi (rosso/grassetto) è stimato. |
| Fig. 34-37 Metriche | Checkbox + nome + descrizione + INPUT VALUES come in tesi. Nomi degli input (T, N) e unità arrivano dai dati del backend; col backend reale cambieranno secondo i dati. |
| Fig. 38-40 SLA | Pannello con "Show/Hide" e "download" e textarea grigia scorrevole come in tesi. Il XML della replica non contiene `ExpirationTime` né i testi Lorem ipsum di esempio della tesi; le sezioni Controls/Metrics sono ricostruite (la tesi non le documenta). Font textarea: sans-serif come nell'originale. |
| Fig. 19 UML (easter egg) | Pagina ricostruita con miniature (ritagli dalle pagine della tesi) e ingrandimento al click; la tesi mostra solo una tabella di miniature. |

## Aggiunte non presenti nella tesi (solo responsive, < 768px)
- Navbar con toggle (hamburger).
- Barra a frecce sostituita da "Step n/8 – nome" + progress bar + elenco comprimibile.
- Tabelle (componenti, threat, metriche) → card; `.table-responsive` per la tabella dei risultati con prima colonna fissa.
- Modale questionario a tutto schermo con pulsante "Close" fisso in basso.
- Ranking: gruppi di fattori a fisarmonica, tooltip come bottom-sheet; metriche (2) a fisarmonica per categoria STRIDE.
- Barra azioni (Save / Reset / Next) fissa in basso; touch target ≥ 44px (verificato via JS: nessun bottone/input/select più piccolo di 43.5px); nessuno scroll orizzontale della pagina (`scrollWidth` = 390 in tutte le viste).

## Bug trovati e corretti in questo giro
- `textarea.sla-xml`: altezza collassata a 34px per specificità di Bootstrap → ora 330px (60vh su mobile).
- Mobile: celle delle card troncate (`white-space: nowrap` di `.table-responsive`) → `normal`.
- Mobile: elenco dei passi restava aperto cambiando pagina → si chiude a ogni cambio rotta.
- Mobile: testo del jumbotron 12px → 14px.
- Immagini UML: ritagli rifatti dalle pagine ad alta risoluzione (prima: activity tagliata, deployment con riga di didascalia, ER con frase introduttiva). Controllate a vista: complete e pulite.
- Fix `onload/onerror` sull'immagine dello schema: verificato (`naturalWidth` 762, `display` vuoto = visibile; nasconde l'immagine solo su 404).

## Limiti noti
- Nella vista Metrics (2) alcune metriche potevano essere assegnate alcune metriche alla categoria STRIDE sbagliata (nome threat→stride): da ricontrollare col backend reale.
- Rischio/metriche scelte/XML SLA sono calcolati lato client (nessun endpoint in SPEC.md).
- Mobile: verificato in emulazione Chromium 390×844, non su dispositivo reale.

## Note di verifica (backend reale)

- **Domanda duplicata**: «Are the inputs from users subject to evaluation?» compare due volte già nei dati della tesi (fig. 23, righe 1 e 3); è riprodotta così com'è.
- **Metriche (passo 1)**: il backend restituisce `input1`/`input2` come numeri e nessun nome dell'input, quindi la UI mostra l'etichetta generica «Input 1/2»; la descrizione è in `metricdescr`. Non è un difetto del frontend: il dato non è presente.
- **Mobile (390 px)**: barra «LISTS» dei controlli a capo regolare; pulsante × del tooltip 44×44 px; link del footer e pulsanti Show/Hide/Download della pagina SLA a 44 px; cella checkbox delle metriche a 44 px. `scrollWidth` = 390 su tutte le viste controllate.
- Le motivazioni dei threat non presenti nei dati sono mostrate come «n/a» (solo UI).
