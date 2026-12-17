> Versione pubblica anonimizzata: nessun dato personale, nessuna copia della tesi. Le citazioni (p.N) rimandano alla tesi originale.

# SPEC — SLA Editor (ricostruita dalla tesi magistrale)

Fonte unica: tesi «Modellazione di Threats e Analisi del rischio in Applicazioni Cloud» (Corso di Laurea Magistrale in Ing. Informatica, A.A. 2014/2015). Le citazioni `(p.N)` sono pagine della tesi (numero stampato = numero pagina PDF). Dove un dato non c'è: **NON TROVATO**. Sola lettura sulla tesi; nessuna invenzione. Dati strutturati in `backend/src/main/resources/data/`. Le figure della tesi NON sono incluse nel repository.

> **Attenzione a due assunzioni del brief**: (1) le Appendici B e C **non** contengono lo SLA XML: B1 = associazioni Threat→Controlli, B2 = metriche, C = API REST e data model JSON (pp. 108-149). (2) Lo **SLA XML per componente compare solo come screenshot parziale** (fig.40, p.100): header WS-Agreement + inizio sezione `MUSA:Components`; lo schema completo (controlli, metriche, rischi) è **NON TROVATO** — vedi §8. I sorgenti originali non sono disponibili in questo repository.

## 1. Scopo e processo (pp. 7, 18, 37-41)
Web app didattica/di progetto che guida l'utente (progettista di un servizio cloud) in: inserimento componenti → scelta threat → risk rating OWASP → scelta controlli NIST SP 800-53 r4 → scelta metriche → generazione di uno **SLA di sicurezza in XML per ogni componente** (p.40). Moduli del progetto SPECS/MUSA (p.18). Processo a 5 fasi (fig.10, p.37): Application Analysis, Threat Modeling, Control Selection, Security Metrics, SLA. Il confronto fra provider e l'istanziazione automatica sono **non implementati** (p.18).
Modello di dominio (fig.11, p.40): Component (tipo, Component Property) –subject to→ Threat –pose→ Risk ←mitigate– Security Control (1..*) –measure← Security Metric (0..*); SLA aggrega controlli e metriche; Security Controls/Metrics Framework definiscono controlli/metriche.

## 2. Architettura e stack
- **Deployment** (fig.14, p.66): Internet Client –HTTP/HTTPS– Server (Front End + Back End) –TCP/IP– Database MySQL (artifact `USER SLA`).
- **Stack** (pp. 66, 68, 72-79, 103-107): Java; **Spring Web MVC** (p.74) su **Apache Tomcat** (deploy `.war` in `/webapps` o Tomcat Manager, p.107); **REST** con payload **JSON**; client **AngularJS** (SPA, two-way binding, v1.0 del 2012, p.78-79); **MySQL**; build **Maven** (`pom.xml`, `mvn package` → war, p.104-106); IDE Eclipse (+Web Tools Platform). Versioni specifiche (Java, Spring, Angular, MySQL, Tomcat): **NON TROVATO**. Il pom reale è solo immagine (p.105, `screenshots/p105-pom-xml-esempio.png`).
- Nota terminologica della tesi (p.66): chiama "Front-End" il server REST (Spring+Tomcat) e "Back-End" il client AngularJS — è invertito rispetto all'uso comune; in questa spec: **server REST** vs **client Angular**.
- **Classi server** (fig.17, p.76; descritte p.77): `ServerREST` (controller REST, cattura le richieste HTTP) → `ComponentService` (accesso DB via SQL, campo `connection`); modelli: `Component`, `User`, `Threat`, `Controls`, `ControlliSuggeriti`, `Association`, `AssociationControl`, `Photo` (`fileData:byte[]`), `Metric`. Metodi di `ServerREST` visibili in figura: addUser/getUserID, addComponent, getComponents, getThreats, addAssociation/delAssociation, addAssociationControl/delAssociationControl, getControls, getControlliSuggeriti, getAllMetrics, deleteComponent, handleFileUpload(MultipartFile,int), getPhoto, getAllCat, getAllfoto (nomi esatti: leggere `raw/hi_p76.png`).
- **Use case** (fig.13, p.63-65): casi d'uso "Costruzione SLA" (include Inserimento dati, Threat Modeling, Selezione Controlli, Selezione Metriche) e "Visione SLA"; l'attore può essere anche un agente software che usa le API dell'Appendice C (p.65).
- Auth/sessioni/password: **NON TROVATO** — la "registrazione" è solo nome+cognome, nessuna credenziale (p.82, p.77).

## 3. Wizard — 8 passi (barra a frecce, fig.21, p.84)
Ordine esatto delle voci: **Start → Insert System Detail → Threat Modeling → Ranking → Select Security Controls → Select Security Metrics (1) → Select Security Metrics (2) → SLA Overview**. Navbar nera con "Home" (riavvia il wizard, p.83) e "Security SLA Wizard". Pagina di benvenuto (p.80-81) precede il wizard e elenca 6 fasi (Insert System Detail, Threat Modeling, Ranking, Security Controls Selection, Security Metrics, Build SLA). Ogni passo: **Save** (persiste su DB) poi compare/si abilita **Next**.
Corrispondenza manuale d'uso ↔ passo barra: 5.2→Start; 5.3→Insert System Detail; 5.4→Threat Modeling; 5.5→Ranking; 5.6→Select Security Controls; 5.7→Select Security Metrics (1) e (2); 5.8→SLA Overview.

### Passo 0 — Pagina di benvenuto (pp. 80-82, fig.18-19)
Titolo "SLA Editor", sottotitolo "Threat Modeling & Security Controls Selection", bottone **Start Application »** → registrazione. Easter egg: il link sul nome dello sviluppatore (footer in basso a sinistra) apre "Implementation Details" con miniature dei 6 diagrammi UML (Activity, Use Case, ER, Class, Deployment, Domain), cliccabili per ingrandire; immagini salvate nella tabella `immagini` (p.72).

### Passo 1 — Start (registrazione) (p.82-83, fig.20)
Titolo "Start SLA Negotiation". Testo: "This wizard allows you to follow all the steps required to perform risk analysis of your application and gives you a hand in choosing the correct security controls to include in the Service Level Agreement." Box "Insert your data". Campi: **Name**, **Surname** (text). Bottone **Save**.
Validazioni: la registrazione è "obbligatoria" (p.82); regole di formato/lunghezza lato UI: **NON TROVATO** (DB: `name VARCHAR(25)`, `surname VARCHAR(45)`, p.71 ER). API: `POST /SLAEDITOR/rest/user/{Name}/{Surname}` → id (text/plain); `GET` stesso URI → id esistente (quindi si può riprendere un utente già registrato).

### Passo 2 — Insert System Detail (pp. 83-87, fig.22-24)
Titolo "System Components". Testo "Add to list all the components that characterize your system."
- Campi: **Component Name** (testo, obbligatorio, univoco), **Component Type** (select: `custom web app`, `external software as service`, `storage as service` — dalla API `categories`; scritta rossa **Required!**), **Description** (textarea, opzionale: nella tabella appare "Nessuna descrizione disponibile" se vuota, fig.24).
- Validazioni (p.85): Name e Type obbligatori, nome **non duplicato** → "scritta in rosso". Testi esatti dei messaggi: solo "Required!" visibile; altri messaggi **NON TROVATO**.
- Bottone **Add Component** → popup (fig.23) con titolo "To better characterize your component, please answer the questionnaire below." e domande **Yes/No** (select, default Yes; obbligatorio rispondere, p.85) → bottone **Close**. Le domande (15 righe, verbatim) sono in `data/component_types_and_questionnaire.json`; una risposta **No** esclude automaticamente il threat collegato (p.42). Dopo Close il componente appare nella tabella (colonne **Id | Component Name | Type | Description**) con bottoni **Properties** (riapre/modifica il questionario) e **Delete**.
- Upload opzionale dello schema di sistema: testo "Insert a picture that represents the entire system."; file `.jpg`/`.png`; bottone **Upload**; l'immagine è mostrata subito. Footer con nome utente+id e bottone **Next**.
- API: `GET categories`; `POST components/{Name}/{Desc}/{iduser}/{type}`; `GET components/{iduser}`; `POST delete/{id}`; `POST upload/{id_user}` (image/jpeg); `GET upload/{id_user}`. Le risposte del questionario NON hanno un endpoint dedicato in App. C → **NON TROVATO** come vengono persistite (probabile filtro lato client).

### Passo 3 — Threat Modeling (selezione threat) (pp. 88-89, fig.25-26)
Pagina in 2 parti. (a) "Your System": "In this table you can see the scheme and all the components added in the previous step." — schema caricato + elenco "Components". (b) "Threat Selection": "Below there is a list of threats chosen according to the type of the component that you entered." / "For each components select the appropriate threats." + bottone **Select/Deselect All**. Per ogni componente ("Component 1 (custom web app)") tabella **Threat name | Threat Description | Reason** con checkbox; sotto il nome la fonte, es. "(OWASP TOP 10 2013)"; Reason = la condition del threat (testo EN). Bottone **Save** (inserimento su DB) → poi **Next**.
Logica: lista = threat associati al tipo componente (App. §3.4, pp. 49-53) filtrata dalle risposte Yes/No. Dati: `data/threats.json` (28 threat, tipo componente, STRIDE, condition IT).
API: `GET threats` (tutti), `GET threats/{cat}`, `POST assoc/{Component}/{Threat}` (una chiamata per coppia), `POST delassoc/{Component}` (cancella tutte le associazioni del componente prima di riscrivere). Validazione "almeno un threat": NON TROVATO.

### Passo 4 — Ranking (Risk Rating) (pp. 89-92, fig.27-29)
Titolo "Risk Rating"; testo introduttivo, link "(Reference: The OWASP Risk Rating Methodology)" e "STRIDE Methodology"; elenco 6 categorie; scala VERY LOW/LOW/MEDIUM/HIGH/CRITICAL; "TIPS: if you hover the mouse over each field, you can view additional information!"; domanda bold **"Do you want to evaluate the risks for every Threat instead of evaluating the STRIDE categories?"** con toggle **NO** (default) / **YES**.
- **NO (default)**: per componente, un blocco per ciascuna categoria STRIDE che ha ≥1 threat scelto (max 6); il punteggio di categoria diventa il punteggio di ogni threat della categoria (p.89).
- **YES**: un blocco per ogni threat scelto ("Injection (TAMPERING)").
- Campi per blocco (8+4+4 = 16 input): *Threat Agent Factors* Skill level, Motive, Opportunity, Size; *Vulnerability Factors* Ease of discovery, Ease of exploit, Awareness, Intrusion detection; *Technical Impact Factors* Loss of confidentiality, Loss of integrity, Loss of availability, Loss of accountability; *Business Impact Factors* Financial damage, Reputation damage, Non-compliance, Privacy violation. Input numerico **0–9** (default 0), tooltip con le opzioni/valori (tab. pp. 24-26). Calcolo **dinamico** mostrando "LIKELIHOOD = x", "IMPACT = y", "OVERALL RISK SEVERITY = LEVEL" colorato. Bottoni **Save** e **Reset** (p.92).
- Formule §6. Come viene persistito il risultato (tabella/endpoint): **NON TROVATO** (non esiste in App. C né nell'ER una tabella dei punteggi; `minrisk` è sui controlli).

### Passo 5 — Select Security Controls (pp. 93-96, fig.30-33)
- "Risk Rating Results": tabella componenti × 6 categorie STRIDE con livello colorato (celle vuote = nessun threat).
- "Security Controls Selection": testi intro + TIPS (verbatim in `SCREENSHOTS.md` §14).
- Due liste commutabili: **Suggested Controls** (controlli associati a ciascun threat, con "Stride: … | Risk: …" e "(Baseline Allocation: …)") e **All controls** (per categoria STRIDE, elenco §7). Solo per Suggested: **Only Required? NO/YES** (filtra `baseline <= rischio`), **Select All** (con filtro: seleziona solo i required), **Clear All** (p.94). **Save** → **Next**. Un "Reset" in fondo pagina cancella le selezioni (tip, p.94).
- Regola "required": confronto fra livello di rischio del threat e `minrisk` del controllo (p.39, 94) — la scala numerica di `minrisk` e la mappatura LOW/MODERATE/HIGH→valore: **NON TROVATO**.
- API: `GET controllisuggeriti`, `GET controls`, `POST assocControl/{Control}/{comp}`, `POST delassocControl/{comp}`.

### Passo 6 — Select Security Metrics (1) (pp. 96-97, fig.34-36)
Per componente: "Metrics for Component: <nome> (<tipo>)"; righe metrica con checkbox, nome, "Valid for Controls: <id>", descrizione, "INPUT VALUES:" e input (es. `T=` `N=`), "RESULT: ge (>=) %". Link "Click here to show/hide all the Security Controls that you have selected." (tabella ID/Name/Component, nascosta di default). Se nessuna metrica: messaggio rosso **"There aren't Metrics associated with the chosen controls."** API: `GET metrics/{id}` (metriche dei controlli associati al componente).

### Passo 7 — Select Security Metrics (2) (pp. 97-98, fig.37)
Titolo "Security Metrics Selection (2) - Metrics for Threats"; testo "If there are associated metrics with your chosen Threats, for each of them you must enter the appropriate parameters."; per componente, sezioni per categoria STRIDE con conteggio ("SPOOFING: 1", …) e righe metrica ("Valid for Threat: …"). Bottone finale **Save and build SLAs**. Endpoint per le metriche-threat e per salvare le metriche scelte: **NON TROVATO** in App. C.

### Passo 8 — SLA Overview (pp. 99-100, fig.38-40)
Titolo "Negotiated SLA"; testo "A Security SLA has been built according to your choices during the negotiation process. Check it and submit it in order to have it stored in your collection of negotiated SLAs. The next steps of the SPECS Application will enable you to sign and implement the SLA." Per componente: "SLA Component <nome>" con **Show/Hide** (box testo con l'XML) e **download** (file `<componente>.xml`, es. `Component_1.xml`). Endpoint di generazione/download XML: **NON TROVATO**.

## 4. Endpoint REST (App. C, pp. 140-147) — base `/SLAEDITOR/rest`
| Metodo | URI | Descrizione | Risposta |
|---|---|---|---|
| POST | `/user/{Name}/{Surname}` | registra utente, ritorna id | text/plain |
| GET | `/user/{Name}/{Surname}` | id utente esistente | text/plain |
| GET | `/categories` | tipi componente | application/json |
| POST | `/components/{Name}/{Desc}/{iduser}/{type}` | crea componente | vuoto |
| GET | `/components/{iduser}` | componenti dell'utente | json |
| POST | `/delete/{id}` | elimina componente | vuoto |
| POST | `/upload/{id_user}` | allega schema (image/jpeg) | vuoto |
| GET | `/upload/{id_user}` | restituisce schema | image/jpeg |
| GET | `/threats` | tutti i threat | json |
| GET | `/threats/{cat}` | threat per categoria | json |
| POST | `/assoc/{Component}/{Threat}` | associa componente–threat | vuoto |
| POST | `/delassoc/{Component}` | elimina tutte le associazioni threat del componente | vuoto |
| GET | `/controllisuggeriti` | controlli suggeriti (per threat) | json |
| GET | `/controls` | controlli per categoria STRIDE | json |
| POST | `/assocControl/{Control}/{comp}` | associa controllo–componente | vuoto |
| POST | `/delassocControl/{comp}` | elimina controlli del componente | vuoto |
| GET | `/metrics/{id}` | metriche dei controlli del componente | json |
Tutti i parametri sono nel path; i body sono vuoti (eccetto upload). Nota: la tabella risorse (p.140) elenca `categories`, `components`, `scheme`, `threats`, `Suggested controls`, `controls`, `metrics`, `iduser`. Codici HTTP/errore, auth: **NON TROVATO**.

**Data model JSON (App. C3, pp. 148-149)**: `categories` = `["custom web app","external software as service","storage as service"]`; `components` = `{name,description,type}`; `scheme` = oggetto File `{lastModified,lastModifiedDate,name,size:int,type}`; `threats` = `{descr,idThreat:int,name,Question,show:boolean,Source,stride:[6 valori]}`; `suggested controls`/`controls` = `{control,controldesc,controlname,hreatid:int [sic],id:int,minrisk:int,stride,threatdesc,threatname}`; `metrics` = `{componenteid:int,def:boolean,formula,id:int,input1:int,input2:int,max:int,metricdescr,metricname,min:int,nist,op,outputYES_NO:boolean,unit,value}`. Valori stride: SPOOFING, TAMPERING, REPUDIATION, INFORMATION DISCLOSURE, DENIAL OF SERVICE, ELEVATION OF PRIVILEGES.

## 5. Schema DB MySQL (fig.15 ER, p.71; testo pp. 71-72)
Tabelle e colonne (tipi letti dalla figura):
- `users`(**idusers** INT(11) PK, name VARCHAR(25), surname VARCHAR(45), image MEDIUMBLOB)
- `category`(**categoryname** VARCHAR(45) PK)
- `components`(**idcomponents** INT(11) PK, name VARCHAR(45), description TEXT, id_utente INT(11) FK→users, componentcat VARCHAR(45) FK→category)
- `threats`(**idthreats** INT(11) PK, threatname VARCHAR(45), threatdescription LONGTEXT, threatcat VARCHAR(45) FK→category, stride VARCHAR(45), question VARCHAR(150), source VARCHAR(45))
- `threats_per_component`(**idtpc** INT(11) PK, component INT(11) FK→components, threat INT(11) FK→threats)
- `controls`(**idControl** VARCHAR(15) PK, controlName TEXT, familyId TEXT, familyName TEXT, control INT(11), enhancement INT(11), controlDescription TEXT, minrisk INT(11))
- `control_suggested`(control VARCHAR(15) FK→controls, **id** INT(11) PK, threat INT(11) FK→threats) — controlli suggeriti per threat
- `controls_per_threat`(controlid VARCHAR(15) FK→controls, **id** INT(11) PK, StrideCat VARCHAR(45)) — controlli per categoria STRIDE
- `controls_selected_by_users`(controlloscelto_id VARCHAR(15) FK→controls, componente_id INT(11) FK→components, **id** INT(11) PK)
- `metrics`(**idmetrics** INT(11) PK, metricname LONGTEXT, metricdescr LONGTEXT, formula MEDIUMTEXT, input1 MEDIUMTEXT, input2 MEDIUMTEXT, value VARCHAR(45), unit VARCHAR(45), defaultt VARCHAR(45), min VARCHAR(3), max VARCHAR(3), operator VARCHAR(45), nistcontrol VARCHAR(15), threatname VARCHAR(45), STRIDE VARCHAR(45), threats_idthreats INT(11) FK→threats, controls_idControl VARCHAR(15) FK→controls)
- `immagini`(**idimmagini** INT(11) PK, immagine LONGBLOB) — diagrammi UML per l'easter egg.
Relazioni principali (testo p.71-72): users 1–N components (id_utente); category 1–N components e threats; threats N–M components via `threats_per_component`; controls N–M threats via `control_suggested`; controls ↔ STRIDE via `controls_per_threat`; components N–M controls via `controls_selected_by_users`; metrics → controls (`nistcontrol`) e → threats (`threatname`). Cardinalità precise e tipi non leggibili con certezza: verificare su `raw/hi_p71.png`. Nota: la tesi (p.72) dice "threats scelti in `threats_per_component`", "metriche scelte": una tabella delle metriche scelte e dei punteggi di rischio è **NON TROVATA** nell'ER.
Dati da precaricare: tipologie (3), threat (28) + `question`/`source`, controlli NIST (`data/nist_sp800-53r4_controls.json`), associazioni threat→controlli (`data/threat_control_mapping.json`, 123 coppie) e STRIDE→controlli (`data/stride_controls.json`), metriche (37, `data/metrics.json`).

## 6. OWASP Risk Rating (pp. 22-28; dati: `data/owasp_risk_rating.json`)
- `Rischio = Probabilità × Impatto` (p.22); 6 step (identificazione, fattori probabilità, fattori impatto, gravità, scelta fix, personalizzazione, pp. 23-29).
- 16 fattori, punteggio 0–9 (tab. pp. 24-26): Threat agent [Skill level, Motive, Opportunity, Size]; Vulnerability [Ease of discovery, Ease of exploit, Awareness, Intrusion detection]; Technical impact [Loss of confidentiality/integrity/availability/accountability]; Business impact [Financial damage, Reputation damage, Non-compliance, Privacy violation]. Opzioni e valori numerici completi nel JSON (nota: p.25 riporta "pochi dati critici (6)" e "numerosi dati non sensibili (6)" — riprodotto così com'è).
- **Likelihood** = media aritmetica degli 8 fattori (4 agent + 4 vulnerability); **Impact tecnico** = media dei 4 fattori tecnici; **Impact business** = media dei 4 fattori business; il business, se valutabile, è usato come impatto globale (p.27).
- Livelli (fig.6, p.28): `0 ≤ x < 3` LOW; `3 ≤ x < 6` MEDIUM; `6 ≤ x ≤ 9` HIGH.
- Matrice complessiva (fig.7): Impact HIGH: Medium/High/Critical (Likelihood LOW/MEDIUM/HIGH); Impact MEDIUM: Low/Medium/High; Impact LOW: Note/Low/Medium. L'UI usa anche "VERY LOW" (fig.27, 30): mappatura numerica Note→VERY LOW **NON TROVATO** (si ipotizza Note=VERY LOW, non scritto).
- Esempio fig.5 (p.27): likelihood 5,2,7,1,3,6,9,2 → 4.375 MEDIUM; tecnico 9,7,5,8 → 7.25 HIGH; business 1,2,1,5 → 2.25 LOW (verificato: 35/8=4.375). Nota UI fig.28: SPOOFING likelihood 6.625 con input 8,9,9,9,9,9,0,0 → 53/8=6.625 ✓; fig.29: 0,3,3,0,3,2,5,4 → 20/8=2.5 ✓.
- Aggregazione STRIDE (p.38, 89): approccio default = valutazione per categoria (max 6) il cui punteggio si applica a tutti i threat della categoria; approccio per-threat → rischio per threat; il livello di rischio per threat si confronta con la baseline del controllo (p.39).

## 7. Mappatura STRIDE e threat (pp. 29-33, 49-55; dati `data/threats.json`, `data/stride_controls.json`)
Categorie STRIDE (p.32-33): Spoofing, Tampering, Repudiation, Information Disclosure, Denial of Service, Elevation of Privilege.
| Threat (28) | STRIDE (tesi) | Tipi componente |
|---|---|---|
| Account Hijacking | SPOOFING | custom web app, external SaaS |
| Advanced Persistent Threats (APTs) | REPUDIATION | custom web app |
| Broken Authentication and Session Management | SPOOFING | custom web app, storage as service |
| Cross-Site Request Forgery (CSRF) | TAMPERING | tutti e 3 |
| Cross-Site Scripting (XSS) | TAMPERING | custom web app, external SaaS |
| Data Breaches | INFORMATION DISCLOSURE | tutti |
| Denial of Service | DENIAL OF SERVICE | tutti |
| Injection | TAMPERING | custom web app, storage |
| Insecure Direct Object References | INFORMATION DISCLOSURE | custom web app |
| Man in the Middle attack | SPOOFING | tutti |
| Missing Function Level Access Control | ELEVATION OF PRIVILEGES | tutti |
| Over-privileged application and accounts | ELEVATION OF PRIVILEGES | custom web app, storage |
| Sensitive Data Exposure | SPOOFING (sic) | tutti |
| Unauthorized access to admin interface | ELEVATION OF PRIVILEGES | tutti |
| Unvalidated Redirects and Forwards | TAMPERING | tutti |
| Weak Identity, Credential & Access Management | INFORMATION DISCLOSURE | tutti |
| Sniffing Storage Traffic | TAMPERING | storage |
| Snooping on Buffer Cache | TAMPERING | storage |
| Snooping on Deleted Storage Blocks | TAMPERING | storage |
| Snooping on Deallocated Memory | TAMPERING | tutti |
| File System Profiling | TAMPERING | custom web app, storage |
| Modifying Metadata | TAMPERING | storage |
| Subversion Attacks | TAMPERING | custom web app, storage |
| Exhausting Log, Data and Metadata Space | DENIAL OF SERVICE | storage |
| Creating Redundant Versions | DENIAL OF SERVICE | storage |
| Exhausting File Handles | DENIAL OF SERVICE | storage |
| Deletion of Data | DENIAL OF SERVICE | storage |
| Storage Device Masquerading | SPOOFING | storage |
Condition (domanda sì/no) per threat: `data/threats.json` campo `condition_it` (vuota in tesi per Over-privileged, Sniffing Storage Traffic, Snooping Deleted Blocks/Deallocated Memory, File System Profiling, Modifying Metadata, Subversion, Deletion of Data → NON TROVATO).
**Elenco OWASP Top 10 2013 usato** (fig.2, p.20; `data/owasp_top10_2013.json`): A1 Injection; A2 Broken Authentication and Session Management; A3 Cross-Site Scripting (XSS); A4 Insecure Direct Object References; A5 Security Misconfiguration; A6 Sensitive Data Exposure; A7 Missing Function Level Access Control; A8 Cross-Site Request Forgery (CSRF); A9 Using Components with Known Vulnerabilities; A10 Unvalidated Redirects and Forwards. Nei threat dell'editor compaiono 8 su 10: **A5 e A9 non sono presenti**; gli altri 20 threat vengono da "bollettini di sicurezza" non citati (p.43; es. storage threats) — fonti puntuali: **NON TROVATO**. La colonna "source" mostrata in UI per i threat OWASP è "OWASP TOP 10 2013" (p.89, fig.26, p.100).
**Controlli per STRIDE** (tab. p.55, "All controls"): SPOOFING 59 ID, TAMPERING 73, REPUDIATION 17, INFORMATION DISCLOSURE 24, DENIAL OF SERVICE 11, ELEVATION OF PRIVILEGES 16 (conteggio di voci come stampate, con ripetizioni).
**Threat→controlli** (App. B1, pp. 108-115): 28 threat, 123 coppie (es. Account Hijacking: SC-23, SC-23(1), SC-23(3), SC-23(5); p.54, 108). Anomalie rilevate: (a) `AC-6` è etichettato "SEPARATION OF DUTIES" ma in NIST rev.4 AC-6 = Least Privilege; (b) l'elenco p.109-110 di Broken Authentication continua sulla pagina successiva; (c) nomi controlli di tesi in MAIUSCOLO con formato `FAMIGLIA | ENHANCEMENT` (confronto con titoli ufficiali nel JSON).

## 8. Formato SLA XML per componente (fig.40, p.100) — PARZIALE
Visibile in tesi (ricostruito in `data/sla_component_sample_partial.xml`):
```xml
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<wsag:AgreementOffer xmlns:specs="http://specs-project.eu/schemas/SLAtemplate"
  xmlns:wsag="http://schemas.ggf.org/graap/2007/03/ws-agreement"
  xmlns:xs="http://www.w3.org/2001/XMLSchema"
  xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
  xmlns:nist="http://specs-project.eu/schemas/nist">
 <wsag:Name>MUSA_SLA_TEMPLATE</wsag:Name>
 <wsag:Context>
  <wsag:AgreementInitiator>$SPECS-CUSTOMER</wsag:AgreementInitiator>
  <wsag:AgreementResponder>$SPECS-APPLICATION</wsag:AgreementResponder>
  <wsag:ServiceProvider>AgreementResponder</wsag:ServiceProvider>
  <wsag:ExpirationTime>2014-02-02T07:00:00+01:00</wsag:ExpirationTime>
  <wsag:TemplateName></wsag:TemplateName>
 </wsag:Context>
 <wsag:Terms><wsag:All>
  <wsag:ServiceDescriptionTerm wsag:Name="Component 1" wsag:ServiceName="custom web app">
   <specs:serviceDescription>
    <MUSA:Components>
     <MUSA:Component name="Component 1" type="custom web app">
      <MUSA:ComponentProperty name="Component 1"/>
      <MUSA:Description>…testo del componente…</MUSA:Description>
      <MUSA:Threats>
       <MUSA:Threat name="Injection" source="OWASP TOP 10 2013"/>
       … (TRONCATO)
```
Formato WS-Agreement (SLA template SPECS) con estensione `MUSA:`; namespace `xmlns:MUSA` non visibile (NON TROVATO); tag di chiusura, elementi per Risk/Controls (`nist:` namespace presente)/Metrics, e valori di default: **NON TROVATO**. Un documento per componente; nome file = nome componente (p.100). Per ricostruire serve il sorgente originale o gli SLA template del progetto SPECS (rif.[4]).

## 9. Metriche (pp. 56-58, App. B2 pp. 116-139; `data/metrics.json`)
4 tipi: Percentuali, Intere (con unità), Yes/No, Livelli (p.56). Campi metrica (p.57): nome, descrizione, formula, valore di output, unità, default, min, max, operatore, sorgente, controlli CCM v3.0.1, controlli NIST 800-53 v4, threat associato. 37 metriche estratte (sorgenti: NIST SP800-55 v1, EU FP7 A4Cloud, EU FP7 SPECS, EU H2020 MUSA). Operatori: `ge (>=)`, `le (<=)`, `eq (=)`, `ge (≥)`. Esempio UI: "Vulnerability Measure" con input T,N e "RESULT: ge (>=) %".

## 10. CSA CCM / CAIQ (pp. 34-35; `data/csa_ccm_caiq.json`)
CCM v3.0.1: 16 domini (AIS, AAC, BCR, CCC, DSI, DSC, EKM, GRM, HRS, IAM, IVS, IPY, MOS, SEF, STA, TVM), 133 controlli (p.34). CAIQ: questionario sì/no basato su CCM con riferimenti a NIST SP800-53 r4 (p.35). **Domande CAIQ e mappatura CCM→NIST completa: NON TROVATE** (solo gli ID CCM citati nelle metriche).

## 11. NIST SP 800-53 rev.4 (p.35-36, 53-55; `data/nist_sp800-53r4_controls.json`)
La tesi usa i controlli rev.4 (17 famiglie "fondamentali" + PM nell'OSCAL = 18 gruppi). Dataset scaricato da **usnistgov/oscal-content** (`nist.gov/SP800-53/rev4/json`: catalog + baseline LOW/MODERATE/HIGH): 922 voci (256 controlli base + enhancement), con id, famiglia, titolo, testo (parametri risolti `[Assignment: …]`), supplemental guidance, baseline. Licenza: pubblico dominio USA / CC0 1.0 (LICENSE.md del repo). Il campo "priority" non è presente nell'OSCAL (null). Nella UI il blocco controllo mostra "ID TITOLO IN MAIUSCOLO", "(Baseline Allocation: NONE|…)", testo e "Supplemental Guidance:" (fig.32).

## 12. Cosa manca per ricostruire al 100%
Schema XML completo; endpoint di salvataggio punteggi/metriche e generazione SLA; scala numerica `minrisk`↔baseline; domande del questionario per threat storage; versioni librerie; sorgenti originali. Il look è Bootstrap 3.
