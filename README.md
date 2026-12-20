# SLA Editor

🇮🇹 [Italiano](#italiano) · 🇬🇧 [English](#english)

![Benvenuto / Welcome](docs/img/d-welcome.png)

---
## Italiano

### Il progetto
**SLA Editor** è l'applicazione sviluppata per la tesi magistrale *«Modellazione di Threats e Analisi del rischio in Applicazioni Cloud»* (Ing. Informatica, A.A. 2014/2015 — tesi magistrale 2014–2016): una web app che guida il progettista di un servizio cloud dalla descrizione dei componenti alla generazione di uno **SLA di sicurezza in XML** per ogni componente (formato WS-Agreement, progetti SPECS/MUSA).

**Problema.** Nel cloud la sicurezza è condivisa fra cliente e provider, ma gli SLA raramente la rendono misurabile. Servono un modo sistematico per capire *quali minacce* riguardano il proprio sistema, *quanto rischio* comportano e *quali controlli e metriche* inserire nel contratto.

### Metodologia
- **STRIDE** – classificazione dei threat (Spoofing, Tampering, Repudiation, Information disclosure, Denial of service, Elevation of privilege).
- **OWASP Risk Rating** – rischio = likelihood × impact da 4 gruppi di fattori (16 fattori).
- **NIST SP 800-53 rev. 4** – catalogo dei controlli di sicurezza.
- **CSA CCM / CAIQ** – controlli specifici per il cloud, con riferimenti incrociati a NIST.

**Dati inclusi** (`backend/src/main/resources/data/`): **922 controlli** NIST, **28 threat**, **123 mappature** threat→controlli, **37 metriche** di sicurezza, più questionario sui componenti, fattori OWASP e dataset CSA CCM/CAIQ.

### Il wizard in 8 passi
| Passo | Schermata (desktop) |
|---|---|
| 1. Start (registrazione) | ![](docs/img/d-02-start.png) |
| 2. Insert System Detail (componenti + questionario) | ![](docs/img/d-07-system-filled.png) |
| 3. Threat Modeling (selezione threat) | ![](docs/img/d-08-threats-top.png) |
| 4. Ranking (OWASP risk rating) | ![](docs/img/d-12-ranking-per-threat.png) |
| 5. Select Security Controls | ![](docs/img/d-14-controls-suggested.png) |
| 6. Select Security Metrics (1) | ![](docs/img/d-16-metrics1.png) |
| 7. Select Security Metrics (2) | ![](docs/img/d-19-metrics2-open.png) |
| 8. SLA Overview (XML) | ![](docs/img/d-20-sla.png) |

Tutte le schermate desktop sono in [`docs/img/`](#screenshot-disponibili).

**Responsive.** La web app è responsive (Bootstrap 3, layout adattivo): si può usare anche da cellulare e tablet.

### Architettura e stack
Frontend **AngularJS 1.5** + **Bootstrap 3** (SPA); backend **Spring MVC** (Spring Boot 2.7, Java 17) su **Tomcat 9**, API **REST**/JSON, **MySQL** (o MariaDB), build **Maven**.
```
 Browser (AngularJS 1.5 + Bootstrap 3)
        |  HTTP/HTTPS, JSON            (statico: /, /views, /js)
        v
 +-----------------------------+
 | Tomcat 9  (WAR)             |   /SLAEDITOR/rest/*  -> controller Spring MVC
 |  Spring MVC REST            |        |-> service (rischio OWASP, SLA XML)
 |  AuthInterceptor (Bearer)   |        '-> JDBC (pool Hikari)
 +-----------------------------+
        |  TCP/IP
        v
 MySQL / MariaDB  (schema.sql + seed da data/*.json all'avvio)
```
Dettaglio endpoint: [`backend/BACKEND.md`](backend/BACKEND.md).

### Quick start (servono solo JDK 17+ e Maven)
```bash
git clone <repo> && cd sla-editor/backend
mvn package cargo:run -DskipTests -Dcargo.servlet.port=9291
# apri http://127.0.0.1:9291/   (API: /SLAEDITOR/rest/health)
```
Verificato con questo comando da `backend/` (con `-o` se le dipendenze sono già in cache). La prima esecuzione scarica Tomcat 9 (via Cargo) in `~/.m2`. Senza `-Dcargo.servlet.port` la porta è 8080. Di default parte un **MariaDB embedded** (solo demo). Per un DB esterno:
```bash
export DB_URL='jdbc:mysql://127.0.0.1:3306/slaeditor?useSSL=false&allowPublicKeyRetrieval=true' DB_USER=slaeditor DB_PASSWORD=...
mvn '-Pmysql,!embedded-db' package cargo:run -DskipTests
```
Il `pom.xml` in root è un aggregatore (`mvn -q validate` funziona); `cargo:run` dalla root non è stato verificato. Dettagli sui profili in `backend/BACKEND.md`.

**Docker**: `cp .env.example .env` (cambia le password) → `docker compose up -d --build` → http://127.0.0.1:8080/ (compose e Dockerfile non testati qui).

### Deploy su server
File di esempio in [`deploy/`](deploy): `slaeditor.service` (systemd, loopback `127.0.0.1:9190`, `-Xmx128m -XX:+UseSerialGC`, `MemoryMax=320M`, utente `slaeditor`), `Caddyfile.snippet` (reverse proxy HTTPS `sla.example.com` → `127.0.0.1:9190`), `deploy.sh` (pacchetti, MariaDB low-mem, utente DB, build e systemd). Adattare dominio, percorsi e utente prima dell'uso. Configurazione solo via variabili d'ambiente (`.env.example`); nessun segreto nel repo.

### Limiti
Non sono implementati il confronto fra provider e l'istanziazione automatica dello SLA. La scala numerica di `minrisk` e il formato XML completo non sono definiti dalla tesi e seguono scelte del progetto (vedi [`docs/SPEC.md`](docs/SPEC.md)). Frontend AngularJS 1.5 è fuori supporto (EOL): usare solo in demo/didattica. Nessun test automatico di UI.

### Licenza e crediti
Codice sotto **licenza MIT** (vedi [`LICENSE`](LICENSE)). I dati NIST SP 800-53 r4 sono **di pubblico dominio** (US Gov). CSA CCM: sono inclusi solo nomi di dominio e ID dei controlli (riferimenti), soggetti ai termini CSA; i dati OWASP sono CC BY-SA 4.0. Elenco completo di componenti e licenze di terzi in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) (la MIT vale solo per il codice originale). Crediti: progetti SPECS/MUSA; NIST, OWASP, CSA. Dati personali di terze parti e segreti operativi sono esclusi dal repository.

## Update 2026 – AI Threat Modeling Assistant

**Obiettivo.** Affiancare al wizard classico un **threat modeling self-service con agente AI**: l'utente descrive il sistema nel wizard e l'assistente, leggendo i componenti dal database, propone threat STRIDE, controlli NIST SP 800-53 Rev. 5 e le categorie di rischio AI/LLM e cloud del 2026. Nulla viene applicato in automatico: i threat proposti entrano nel wizard solo con l'azione esplicita **«Apply to wizard»** e vanno poi rivisti e salvati nel passo *Threat Modeling*.

| | |
|---|---|
| ![Passo System](docs/img/ai-01-system.png) | ![Assistente](docs/img/ai-02-assistant.png) |
| ![Risposta](docs/img/ai-03-chat-answer.png) | ![Suggerimenti e catalogo 2026](docs/img/ai-04-suggestions.png) |
| ![Threat pre-compilati](docs/img/ai-05-threats-prefilled.png) | ![SLA finale](docs/img/ai-06-sla.png) |

### Architettura
```mermaid
flowchart LR
  U[Browser<br/>AngularJS + Bootstrap 3] -->|REST| API[Spring MVC<br/>/SLAEDITOR/rest]
  API --> DB[(MariaDB/MySQL<br/>componenti, threat, controlli)]
  API --> AS[AssistantService<br/>contesto + validazione]
  AS --> CAT[ai_cloud_threats_2026.json<br/>categorie + mapping NIST]
  AS --> P{AiProvider<br/>SLA_AI_PROVIDER}
  P -->|openai| O[API compatibile OpenAI]
  P -->|hermes| H[Endpoint locale compatibile OpenAI<br/>loopback + chiave]
  P -->|none| N[Assistente non configurato<br/>UI sempre funzionante]
```
Endpoint: `POST /rest/assistant/chat`, `GET /rest/assistant/status`, `GET /rest/assistant/catalog2026` (dettagli in `backend/BACKEND.md`). Il backend valida ogni suggerimento: id di componenti e threat non presenti nel database o non applicabili al tipo di componente vengono scartati, e gli id dei controlli devono avere il formato NIST.

### Configurazione del provider (variabili d'ambiente, nessun segreto nel repo)
| Variabile | Significato |
|---|---|
| `SLA_AI_PROVIDER` | `openai`, `hermes` oppure `none` (default) |
| `OPENAI_API_BASE`, `OPENAI_API_KEY`, `OPENAI_MODEL` | provider `openai`: qualsiasi endpoint compatibile OpenAI (`/chat/completions`) |
| `HERMES_API_BASE`, `HERMES_API_KEY`, `HERMES_MODEL` | provider `hermes`: endpoint OpenAI-compatible opzionale (es. gateway o agente locale in loopback con chiave) |
| `SLA_AI_MAX_TOKENS`, `SLA_AI_TIMEOUT_SEC` | limiti della risposta |

Senza provider l'interfaccia mostra «assistente non configurato» e il wizard classico funziona normalmente.

### Dati 2026
`backend/src/main/resources/data/ai_cloud_threats_2026.json`: 16 categorie sintetiche di minacce AI e cloud (scritte per il progetto, non copiate) con riferimenti ai framework e mapping suggerito verso controlli NIST SP 800-53 Rev. 5 e categorie NIST CSF 2.0. Fonti: OWASP Top 10 for LLM Applications 2025, OWASP Top 10 for Agentic Applications 2026, MITRE ATLAS, NIST AI RMF 1.0, NIST AI 600-1 (Generative AI Profile), NIST CSF 2.0, NIST SP 800-53 Rev. 5, CSA AI Controls Matrix (AICM). Il mapping è un punto di partenza da validare per ogni sistema.

## Autore e contributo
Ho sviluppato **l'intero codice** della tesi magistrale originale (2014–2016), lo **studio teorico** alla base (metodologia di threat modeling e SLA di sicurezza) e la **gestione infrastrutturale cloud** con la pipeline di deploy (all'epoca su Heroku, con repository e pipeline Bitbucket; la demo Heroku storica non è più attiva).

Questo repository pubblica una **versione modernizzata** (**Java 17 / Spring Boot 2.7**) insieme all'**estensione 2026 *AI Threat Modeling Assistant*** (default `SLA_AI_PROVIDER=none`, collegabile a un endpoint compatibile OpenAI o locale configurato dall'utente).

### Contatti
Per maggiori informazioni: luigidm91@gmail.com

## English

### The project
**SLA Editor** is the application developed for the master's thesis *"Threat Modeling and Risk Analysis in Cloud Applications"* (Computer Engineering, A.Y. 2014/2015 — 2014–2016 master's thesis): a web app that guides a cloud service designer from describing components to generating a **security SLA in XML** per component (WS-Agreement, SPECS/MUSA projects).

**Problem.** In the cloud, security is shared between customer and provider, yet SLAs rarely make it measurable. A systematic way is needed to find *which threats* apply, *how much risk* they carry and *which controls and metrics* belong in the contract.

### Methodology
STRIDE (threat classification) · OWASP Risk Rating (likelihood × impact from 16 factors) · NIST SP 800-53 rev. 4 (security controls) · CSA CCM/CAIQ (cloud controls cross-referenced to NIST).
**Bundled data**: **922 controls**, **28 threats**, **123 threat→control mappings**, **37 security metrics** (`backend/src/main/resources/data/`).

### 8-step wizard
Start → Insert System Detail → Threat Modeling → Ranking → Select Security Controls → Select Security Metrics (1) → Select Security Metrics (2) → SLA Overview. Screenshots are in the table above (Italian section). The web app is responsive (Bootstrap 3, adaptive layout) and can also be used on phones and tablets.

### Architecture and stack
AngularJS 1.5 + Bootstrap 3 SPA; Spring MVC (Spring Boot 2.7, Java 17) on Tomcat 9; REST/JSON; MySQL/MariaDB; Maven. See the diagram above and [`backend/BACKEND.md`](backend/BACKEND.md) for the endpoint table.

### Quick start (JDK 17+ and Maven only)
```bash
cd sla-editor/backend
mvn package cargo:run -DskipTests -Dcargo.servlet.port=9291
# open http://127.0.0.1:9291/
```
Verified from `backend/`. First run downloads Tomcat 9 (Cargo) into `~/.m2`; default port is 8080. An embedded MariaDB is started by default (demo only). External DB: set `DB_URL`, `DB_USER`, `DB_PASSWORD` and run `mvn '-Pmysql,!embedded-db' package cargo:run -DskipTests`. The root `pom.xml` is an aggregator; `cargo:run` from root is untested. Docker: `cp .env.example .env && docker compose up -d --build` (untested here).

### Server deployment
See [`deploy/`](deploy) for generic deployment examples: systemd unit (`slaeditor` user, loopback `127.0.0.1:9190`, `-Xmx128m -XX:+UseSerialGC`, `MemoryMax=320M`), Caddy reverse-proxy snippet (`sla.example.com` → `127.0.0.1:9190`), and `deploy.sh`. Adapt domain, paths, and user before use. Configuration via environment variables only.

### Limitations
Provider comparison and automatic SLA instantiation are not implemented. The numeric `minrisk` scale and the full XML schema are not defined by the thesis and follow project choices (see [`docs/SPEC.md`](docs/SPEC.md)). AngularJS 1.5 is end-of-life: demo/educational use only.

### License and credits
**MIT** ([`LICENSE`](LICENSE)). NIST SP 800-53 r4 data is **public domain**; CSA CCM: only domain names/control IDs (references), under CSA terms; OWASP data CC BY-SA 4.0. See [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) for every third-party component and license (MIT applies only to original code). Credits: SPECS/MUSA projects, NIST, OWASP, CSA. Third-party personal data and operational secrets are excluded from this repository.

## Update 2026 – AI Threat Modeling Assistant

**Goal.** Add a **self-service threat modeling workflow driven by an AI agent** next to the classic wizard: the user describes the system in the wizard and the assistant, reading the components from the database, proposes STRIDE threats, NIST SP 800-53 Rev. 5 controls and the 2026 AI/LLM and cloud risk categories. Nothing is applied automatically: proposed threats enter the wizard only through the explicit **"Apply to wizard"** action and must then be reviewed and saved in the *Threat Modeling* step.

Screenshots: see the table above (`docs/img/ai-01` … `ai-06`).

### Architecture
Same diagram as above. Endpoints: `POST /rest/assistant/chat`, `GET /rest/assistant/status`, `GET /rest/assistant/catalog2026` (see `backend/BACKEND.md`). The backend validates every suggestion: component and threat ids that are not in the database or not applicable to the component type are discarded, and control ids must match the NIST format.

### Provider configuration (environment variables, no secrets in the repo)
| Variable | Meaning |
|---|---|
| `SLA_AI_PROVIDER` | `openai`, `hermes` or `none` (default) |
| `OPENAI_API_BASE`, `OPENAI_API_KEY`, `OPENAI_MODEL` | `openai` provider: any OpenAI-compatible endpoint (`/chat/completions`) |
| `HERMES_API_BASE`, `HERMES_API_KEY`, `HERMES_MODEL` | `hermes` provider: optional OpenAI-compatible endpoint (e.g. a local gateway/agent on loopback with an API key) |
| `SLA_AI_MAX_TOKENS`, `SLA_AI_TIMEOUT_SEC` | response limits |

Without a provider the UI shows "assistant not configured" and the classic wizard works normally.

### 2026 data
`backend/src/main/resources/data/ai_cloud_threats_2026.json`: 16 synthetic AI and cloud threat categories (written for this project, not copied) with framework references and a suggested mapping to NIST SP 800-53 Rev. 5 controls and NIST CSF 2.0 categories. Sources: OWASP Top 10 for LLM Applications 2025, OWASP Top 10 for Agentic Applications 2026, MITRE ATLAS, NIST AI RMF 1.0, NIST AI 600-1 (Generative AI Profile), NIST CSF 2.0, NIST SP 800-53 Rev. 5, CSA AI Controls Matrix (AICM). The mapping is a starting point to validate for each system.

## Author and contribution
I developed the **entire codebase** of the original master's thesis (2014–2016), the **theoretical study** behind it (threat modeling methodology and security SLAs), and the **cloud infrastructure management** with its deployment pipeline (originally on Heroku with a Bitbucket repository and pipeline; the legacy Heroku demo is no longer active).

This repository publishes a **modernized version** (**Java 17 / Spring Boot 2.7**) together with the **2026 *AI Threat Modeling Assistant* extension** (defaults to `SLA_AI_PROVIDER=none`, configurable with any user-provided OpenAI-compatible or local endpoint).

### Contacts
For more information: luigidm91@gmail.com

### Screenshot disponibili
- `docs/img/d-02-start.png`
- `docs/img/d-04-system-empty.png`
- `docs/img/d-05-questionnaire.png`
- `docs/img/d-06-system-validation.png`
- `docs/img/d-07-system-filled.png`
- `docs/img/d-08-threats-top.png`
- `docs/img/d-09-threats-selection.png`
- `docs/img/d-10-ranking-intro.png`
- `docs/img/d-11-ranking-stride.png`
- `docs/img/d-12-ranking-per-threat.png`
- `docs/img/d-13-controls-top.png`
- `docs/img/d-14-controls-suggested.png`
- `docs/img/d-15-controls-all.png`
- `docs/img/d-16-metrics1.png`
- `docs/img/d-17-metrics1-table.png`
- `docs/img/d-18-metrics2.png`
- `docs/img/d-19-metrics2-open.png`
- `docs/img/d-20-sla.png`
- `docs/img/d-21-uml.png`
- `docs/img/d-welcome.png`
