# SLA Editor

🇮🇹 [Italiano](#italiano) · 🇬🇧 [English](#english)

![Benvenuto / Welcome](docs/img/d-welcome.png)

---
## Italiano

### Il progetto
**SLA Editor** è l'applicazione sviluppata per la tesi magistrale *«Modellazione di Threats e Analisi del rischio in Applicazioni Cloud»* (Ing. Informatica, A.A. 2014/2015): una web app che guida il progettista di un servizio cloud dalla descrizione dei componenti alla generazione di uno **SLA di sicurezza in XML** per ogni componente (formato WS-Agreement, progetti SPECS/MUSA).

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
File in [`deploy/`](deploy): `slaeditor.service` (systemd, loopback `127.0.0.1:9190`, `-Xmx128m -XX:+UseSerialGC`, `MemoryMax=320M`), `Caddyfile.snippet` (reverse proxy HTTPS `slaeditor.89.167.94.138.sslip.io` → `127.0.0.1:9190`), `deploy.sh` (passi da root: pacchetti, MariaDB low-mem, utente DB, build, systemd). `deploy.sh` è una bozza **non eseguita**: rileggerla prima dell'uso. Configurazione solo via variabili d'ambiente (`.env.example`); nessun segreto nel repo.

### Limiti
Non sono implementati il confronto fra provider e l'istanziazione automatica dello SLA. La scala numerica di `minrisk` e il formato XML completo non sono definiti dalla tesi e seguono scelte del progetto (vedi [`docs/SPEC.md`](docs/SPEC.md)). Frontend AngularJS 1.5 è fuori supporto (EOL): usare solo in demo/didattica. Nessun test automatico di UI.

### Licenza e crediti
Codice sotto **licenza MIT** (vedi [`LICENSE`](LICENSE)). I dati NIST SP 800-53 r4 sono **di pubblico dominio** (US Gov). CSA CCM: sono inclusi solo nomi di dominio e ID dei controlli (riferimenti), soggetti ai termini CSA; i dati OWASP sono CC BY-SA 4.0. Elenco completo di componenti e licenze di terzi in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) (la MIT vale solo per il codice originale). Crediti: progetti SPECS/MUSA; NIST, OWASP, CSA. Dati personali e identificativi dell'autore sono stati rimossi dal repository.

## English

### The project
**SLA Editor** is the application developed for the master's thesis *"Threat Modeling and Risk Analysis in Cloud Applications"* (Computer Engineering, A.Y. 2014/2015): a web app that guides a cloud service designer from describing components to generating a **security SLA in XML** per component (WS-Agreement, SPECS/MUSA projects).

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
See [`deploy/`](deploy): systemd unit (loopback `127.0.0.1:9190`, `-Xmx128m -XX:+UseSerialGC`, `MemoryMax=320M`), Caddy reverse-proxy snippet, and a draft root `deploy.sh` (not executed; review before use). Configuration via environment variables only.

### Limitations
Provider comparison and automatic SLA instantiation are not implemented. The numeric `minrisk` scale and the full XML schema are not defined by the thesis and follow project choices (see [`docs/SPEC.md`](docs/SPEC.md)). AngularJS 1.5 is end-of-life: demo/educational use only.

### License and credits
**MIT** ([`LICENSE`](LICENSE)). NIST SP 800-53 r4 data is **public domain**; CSA CCM: only domain names/control IDs (references), under CSA terms; OWASP data CC BY-SA 4.0. See [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) for every third-party component and license (MIT applies only to original code). Credits: SPECS/MUSA projects, NIST, OWASP, CSA. Personal data has been removed from this repository.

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
