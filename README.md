# SLA Editor

🇮🇹 [Italiano](#italiano) · 🇬🇧 [English](#english)

![Benvenuto / Welcome](docs/img/d-welcome.png)

---
## Italiano

### Il progetto
Ricostruzione funzionante di **SLA Editor**, il tool descritto nella tesi magistrale *«Modellazione di Threats e Analisi del rischio in Applicazioni Cloud»* (Ing. Informatica, A.A. 2014/2015): una web app che guida il progettista di un servizio cloud dalla descrizione dei componenti alla generazione di uno **SLA di sicurezza in XML** per ogni componente (formato WS-Agreement, progetti SPECS/MUSA).

**Problema.** Nel cloud la sicurezza è condivisa fra cliente e provider, ma gli SLA raramente la rendono misurabile. Servono un modo sistematico per capire *quali minacce* riguardano il proprio sistema, *quanto rischio* comportano e *quali controlli e metriche* inserire nel contratto.

### Metodologia
- **STRIDE** – classificazione dei threat (Spoofing, Tampering, Repudiation, Information disclosure, Denial of service, Elevation of privilege).
- **OWASP Risk Rating** – rischio = likelihood × impact da 4 gruppi di fattori (16 fattori).
- **NIST SP 800-53 rev. 4** – catalogo dei controlli di sicurezza.
- **CSA CCM / CAIQ** – controlli specifici per il cloud, con riferimenti incrociati a NIST.

**Dati inclusi** (`backend/src/main/resources/data/`): **922 controlli** NIST, **28 threat**, **123 mappature** threat→controlli, **37 metriche** di sicurezza, più questionario sui componenti, fattori OWASP e dataset CSA CCM/CAIQ.

### Il wizard in 8 passi
| Passo | Desktop | Mobile |
|---|---|---|
| 1. Start (registrazione) | ![](docs/img/d-02-start.png) | ![](docs/img/m-03-start-steps.png) |
| 2. Insert System Detail (componenti + questionario) | ![](docs/img/d-07-system-filled.png) | ![](docs/img/m-04-system.png) |
| 3. Threat Modeling (selezione threat) | ![](docs/img/d-08-threats-top.png) | ![](docs/img/m-07-threats.png) |
| 4. Ranking (OWASP risk rating) | ![](docs/img/d-12-ranking-per-threat.png) | ![](docs/img/m-09-ranking-block.png) |
| 5. Select Security Controls | ![](docs/img/d-14-controls-suggested.png) | ![](docs/img/m-12-controls-suggested.png) |
| 6. Select Security Metrics (1) | ![](docs/img/d-16-metrics1.png) | ![](docs/img/m-14-metrics1.png) |
| 7. Select Security Metrics (2) | ![](docs/img/d-19-metrics2-open.png) | ![](docs/img/m-16-metrics2-open.png) |
| 8. SLA Overview (XML) | ![](docs/img/d-20-sla.png) | ![](docs/img/m-17-sla.png) |

Tutte le schermate sono in [`docs/img/`](#screenshot-disponibili).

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
File in [`deploy/`](deploy): `slaeditor.service` (systemd, loopback `127.0.0.1:9190`, `-Xmx128m -XX:+UseSerialGC`, `MemoryMax=320M`), `Caddyfile.snippet` (reverse proxy HTTPS `slaeditor.89.167.94.138.sslip.io` → `127.0.0.1:9190`), `deploy.sh` (passi da root: pacchetti, MariaDB low-mem, utente DB, build, systemd). `deploy.sh` è una bozza **non eseguita**: rileggerla prima dell'uso. Configurazione solo via variabili d'ambiente (`.env.example`); nessun segreto nel repo.

### Originale vs ricostruito
La tesi documenta l'applicazione solo in parte; ciò che manca è stato ricostruito:
- **XML SLA**: la tesi mostra solo l'inizio (fig. 40: header WS-Agreement + apertura `MUSA:Components`); il resto (controlli, metriche, rischio) è ricostruito dal modello di dominio.
- **Scala `minrisk`**: la tesi confronta rischio del threat e `minrisk` del controllo ma non fornisce la mappatura numerica LOW/MODERATE/HIGH; è un'ipotesi esplicita.
- **Mappatura domande→threat**: il questionario (15 domande sì/no, “No” esclude il threat) è nella tesi, ma non come venga persistito/applicato: ricostruito.
- **Estensioni** rispetto all'originale: login con password (BCrypt) e token Bearer, API JSON per rischio/metriche/SLA, avvio con DB embedded, `/health`.
Confronto schermata per schermata: [`docs/CONFRONTO.md`](docs/CONFRONTO.md); specifica pubblica: [`docs/SPEC.md`](docs/SPEC.md).

### Limiti
Non sono implementati (come nell'originale) il confronto fra provider e l'istanziazione automatica dello SLA. I valori numerici di mappatura e il formato XML completo sono ipotesi. Frontend AngularJS 1.5 è fuori supporto (EOL): usare solo in demo/didattica. Nessun test automatico di UI.

### Licenza e crediti
Codice sotto **licenza MIT** (vedi [`LICENSE`](LICENSE)). I dati NIST SP 800-53 r4 sono **di pubblico dominio** (US Gov). CSA CCM/CAIQ: soggetti ai termini CSA. Crediti: lavoro di tesi originale su cui si basa la ricostruzione; progetti SPECS/MUSA; NIST, OWASP, CSA. Dati personali e identificativi dell'autore sono stati rimossi dal repository.

## English

### The project
A working reconstruction of **SLA Editor**, the tool described in the master's thesis *"Threat Modeling and Risk Analysis in Cloud Applications"* (Computer Engineering, A.Y. 2014/2015): a web app that guides a cloud service designer from describing components to generating a **security SLA in XML** per component (WS-Agreement, SPECS/MUSA projects).

**Problem.** In the cloud, security is shared between customer and provider, yet SLAs rarely make it measurable. A systematic way is needed to find *which threats* apply, *how much risk* they carry and *which controls and metrics* belong in the contract.

### Methodology
STRIDE (threat classification) · OWASP Risk Rating (likelihood × impact from 16 factors) · NIST SP 800-53 rev. 4 (security controls) · CSA CCM/CAIQ (cloud controls cross-referenced to NIST).
**Bundled data**: **922 controls**, **28 threats**, **123 threat→control mappings**, **37 security metrics** (`backend/src/main/resources/data/`).

### 8-step wizard
Start → Insert System Detail → Threat Modeling → Ranking → Select Security Controls → Select Security Metrics (1) → Select Security Metrics (2) → SLA Overview. Screenshots are in the table above (Italian section).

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
See [`deploy/`](deploy): systemd unit (loopback `127.0.0.1:9190`, `-Xmx128m -XX:+UseSerialGC`, `MemoryMax=320M`), Caddy reverse-proxy snippet, and a draft root `deploy.sh` (not executed; review before use). Configuration via environment variables only.

### Original vs. reconstructed
- **SLA XML**: the thesis only shows the beginning (fig. 40); the rest is reconstructed.
- **`minrisk` scale**: no numeric LOW/MODERATE/HIGH mapping in the thesis; stated assumption.
- **Question→threat mapping**: the 15-question yes/no questionnaire is documented, its persistence/application is reconstructed.
- **Extensions**: password login (BCrypt) + Bearer tokens, JSON APIs for risk/metrics/SLA, embedded DB, `/health`.
See [`docs/CONFRONTO.md`](docs/CONFRONTO.md) and [`docs/SPEC.md`](docs/SPEC.md).

### Limitations
Provider comparison and automatic SLA instantiation are not implemented (as in the original). Numeric mappings and the full XML schema are assumptions. AngularJS 1.5 is end-of-life: demo/educational use only.

### License and credits
**MIT** ([`LICENSE`](LICENSE)). NIST SP 800-53 r4 data is **public domain**; CSA CCM/CAIQ under CSA terms. Credits: the original thesis work, SPECS/MUSA projects, NIST, OWASP, CSA. Personal data has been removed from this repository.

### Screenshot disponibili
- `docs/img/d-02-start.png`
- `docs/img/d-03-start-saved.png`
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
- `docs/img/m-01-welcome.png`
- `docs/img/m-02-navbar-open.png`
- `docs/img/m-03-start-steps.png`
- `docs/img/m-04-system.png`
- `docs/img/m-05-system-table.png`
- `docs/img/m-06-questionnaire.png`
- `docs/img/m-07-threats.png`
- `docs/img/m-08-ranking-intro.png`
- `docs/img/m-09-ranking-block.png`
- `docs/img/m-10-ranking-tip.png`
- `docs/img/m-11-controls-results.png`
- `docs/img/m-12-controls-suggested.png`
- `docs/img/m-13-controls-all.png`
- `docs/img/m-14-metrics1.png`
- `docs/img/m-15-metrics2-closed.png`
- `docs/img/m-16-metrics2-open.png`
- `docs/img/m-17-sla.png`
