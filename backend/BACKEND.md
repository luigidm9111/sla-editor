# SLA Editor – Backend REST

Java 17, Spring Boot 2.7 (Spring MVC, `javax.*`) impacchettato come **WAR** per Tomcat 9 (eseguibile anche con `java -jar`), JDBC su MySQL/MariaDB. Il WAR contiene anche il frontend AngularJS (`../frontend`).

Base URL: `/SLAEDITOR/rest` (`app.api-base`). Gli id (`{id}`, `{comp}`, `{component}`) sono id di componente, `{iduser}` id utente. Errori: JSON via `ApiExceptionHandler` con status HTTP appropriato (400/401/403/404/413).

## Autenticazione (`AuthInterceptor`, `Authz`)
- `Authorization: Bearer <token>` (token da `/auth/login` o `/auth/register`, TTL `TOKEN_TTL_HOURS`, default 24). Token non valido ⇒ 401.
- **Proprietario**: con token, l'utente deve coincidere col proprietario della risorsa (altrimenti 403).
- **Senza token**: ammesso solo se `AUTH_REQUIRED=false` e l'utente è "legacy" (senza password, come nella tesi). Account con password ⇒ sempre 401 senza token.
- `AUTH_REQUIRED=true`: token obbligatorio ovunque tranne le rotte pubbliche `categories, health, auth/register, auth/login, riskfactors, risk/calc`; le rotte legacy `/user/{name}/{surname}` sono disabilitate (403).
- Colonna *Auth*: **pub** = pubblico; **own** = verifica proprietario (vedi sopra).

## Endpoint (31 handler, 30 righe: la riga 28 ne riunisce due)
Origine: `[T]` = presente nell'API della tesi (App. C), `[E]` = estensione.

| # | Metodo | Path | Body / parametri | Risposta | Auth |
|---|---|---|---|---|---|
| 1 | POST | `/user/{name}/{surname}` [T] | – | `text/plain`: id utente (crea) | pub, 403 se AUTH_REQUIRED o account con password |
| 2 | GET | `/user/{name}/{surname}` [T] | – | `text/plain`: id utente esistente (404 se assente) | come sopra |
| 3 | POST | `/auth/register` [E] | JSON `{name,surname,password}` (name ≤25, surname ≤45, password 8..72) | 201, oggetto con token/utente | pub |
| 4 | POST | `/auth/login` [E] | JSON `{name,surname,password}` | oggetto con token/utente | pub |
| 5 | POST | `/auth/logout` [E] | – | 204 | token (401 senza) |
| 6 | GET | `/auth/me` [E] | – | `{id,name,surname}` | token |
| 7 | GET | `/categories` [T] | – | JSON `["custom web app", ...]` tipi componente | pub |
| 8 | GET | `/components/{iduser}` [T] | – | JSON lista componenti dell'utente | own(user) |
| 9 | POST | `/components/{name}/{desc}/{iduser}/{type}` [T] | solo path | 200 vuoto; id nel header `X-Component-Id` | own(user) |
| 10 | POST | `/components` [E] | JSON `{name,description,iduser,type}` | 201, componente creato | own(user) |
| 11 | POST | `/delete/{id}` [T] | – | 200 vuoto | own(component) |
| 12 | POST | `/upload/{idUser}` [T] | body binario (immagine schema), max 5 MiB (`app.max-upload-bytes`) | 200; 413 se troppo grande | own(user) |
| 13 | GET | `/upload/{idUser}` [T] | – | bytes immagine col suo Content-Type, `Cache-Control: no-cache` | own(user) |
| 14 | GET | `/threats` [T] | – | JSON tutti i threat (28) | pub (token se AUTH_REQUIRED) |
| 15 | GET | `/threats/{cat}` [T] | `cat` = tipo componente | JSON threat per tipo | idem |
| 16 | POST | `/assoc/{component}/{threat}` [T] | – | 200 vuoto | own(component) |
| 17 | POST | `/delassoc/{component}` [T] | – | 200; cancella tutte le associazioni threat | own(component) |
| 18 | GET | `/controllisuggeriti` [T] | `?component=ID` opz. [E]: solo threat scelti, con rischio e `required` | JSON lista controlli suggeriti | own(component) se `component` |
| 19 | GET | `/controls` [T] | – | JSON controlli raggruppati per STRIDE | idem pub* |
| 20 | POST | `/assocControl/{control}/{comp}` [T] | `control` = idControl NIST (es. `AC-2`) | 200 vuoto | own(component) |
| 21 | POST | `/delassocControl/{comp}` [T] | – | 200; cancella controlli associati | own(component) |
| 22 | GET | `/metrics/{id}` [T] | – | JSON metriche dei controlli scelti | own(component) |
| 23 | GET | `/metricsthreat/{id}` [E] | – | JSON metriche dei threat scelti (Metrics 2) | own(component) |
| 24 | GET | `/selectedmetrics/{id}` [E] | – | JSON metriche selezionate col valore | own(component) |
| 25 | PUT | `/selectedmetrics/{id}` [E] | JSON `[{"metricId":18,"value":"7"}]` (sostituisce la selezione) | JSON metriche salvate | own(component) |
| 26 | GET | `/riskfactors` [E] | – | JSON fattori OWASP Risk Rating | pub |
| 27 | POST | `/risk/calc` [E] | JSON `{fattore:int,...}` | JSON likelihood/impact/livello calcolati | pub |
| 28 | PUT, GET | `/risk/{comp}` [E] | PUT: JSON `{mode, items:[...]}` ; GET: – | JSON rischio salvato/calcolato per componente | own(component) |
| 29 | GET | `/sla/{comp}` [E] | `?download=true` ⇒ `Content-Disposition: attachment; filename=<nome>.xml` | `application/xml` SLA del componente | own(component) |
| 30 | GET | `/health` [E] | – | `{status:UP\|DEGRADED, db:UP\|EMPTY\|DOWN}` | pub |

*In `AUTH_REQUIRED=true` tutto ciò che non è nella lista pubblica richiede il token.

## AI Threat Modeling Assistant (update 2026) [E]
Base `/SLAEDITOR/rest/assistant`. Provider da `SLA_AI_PROVIDER` (`openai` | `hermes` | `none`, default `none`, dove `hermes` indica un endpoint locale compatibile OpenAI); vedi variabili sotto.

| Metodo | Path | Body | Risposta | Auth |
|---|---|---|---|---|
| GET | `/assistant/status` | – | `{provider, configured, model}` (mai chiavi o URL) | pub |
| GET | `/assistant/catalog2026` | – | JSON `ai_cloud_threats_2026.json` (categorie AI/cloud 2026 + mapping NIST 800-53 r5 / CSF 2.0) | pub |
| POST | `/assistant/chat` | `{iduser, message (≤2000), history:[{role:user\|assistant, content}]}` (max 8 messaggi di storia) | `{provider, configured, reply, suggestions:[{componentId, componentName, threats:[{id,name,stride}], controls:[\"AC-6\"], rationale}]}` | own(user) |

- Senza provider configurato `chat` risponde 200 con `configured:false` e un messaggio «assistente non configurato». Errori del provider: 200 con messaggio generico (nessun dettaglio interno).
- Il contesto (componenti dell'utente, threat applicabili, catalogo 2026) è costruito lato server dal DB; i dati utente sono marcati come dati e non istruzioni. I `suggestions` sono validati: componenti dell'utente, threat applicabili al tipo, id controllo in formato NIST. L'applicazione al wizard è un'azione esplicita del frontend (nessuna scrittura da questo endpoint).
- Variabili: `SLA_AI_PROVIDER`; `OPENAI_API_BASE` (default `https://api.openai.com/v1`), `OPENAI_API_KEY`, `OPENAI_MODEL`; `HERMES_API_BASE`, `HERMES_API_KEY`, `HERMES_MODEL`; `SLA_AI_MAX_TOKENS` (1500), `SLA_AI_TIMEOUT_SEC` (90). Al massimo 2 richieste AI concorrenti.
- Test: `AssistantServiceTest` (provider none, validazione suggerimenti, errore provider) e `ApiIntegrationTest.assistantNotConfiguredByDefault`.

## Configurazione (variabili d'ambiente, nessun segreto nel repo)
`PORT` (8080), `BIND_ADDRESS` (127.0.0.1), `STATIC_DIR`, `DB_URL`, `DB_USER` (default `slaeditor`), `DB_PASSWORD`, `DB_POOL_MAX` (3), `AUTH_REQUIRED` (false), `TOKEN_TTL_HOURS` (24). Esempio: `src/main/resources/application.properties.example`. Schema e dati (`schema.sql`, `data/*.json`) sono applicati/caricati da `SeedService` all'avvio (idempotente).

## Build ed esecuzione (solo JDK 17 + Maven)
Comando verificato, da `backend/`:
```bash
mvn -o package cargo:run -DskipTests -Dcargo.servlet.port=9291   # senza -o la prima volta (scarica Tomcat 9 via Cargo)
```
Senza `-Dcargo.servlet.port` la porta è 8080 (`cargo.servlet.port`), host 127.0.0.1. Default: MariaDB embedded (MariaDB4j, profilo `embedded-db`, attivo finché non si passa `-Ddb.url`). Il root `pom.xml` è un aggregatore (`<module>backend</module>`): `mvn -q validate` dalla root funziona; `cargo:run` dalla root non è stato verificato, usare `backend/`.

### Profili Maven
| Uso | Comando | Effetto |
|---|---|---|
| Demo, zero setup | `mvn package cargo:run` | `embedded-db` attivo (`!db.url`) |
| MySQL/MariaDB esterno (consigliato) | `export DB_URL=jdbc:mysql://host:3306/slaeditor?... DB_USER=... DB_PASSWORD=...` poi `mvn -Pmysql,\!embedded-db package cargo:run` | niente MariaDB4j; Tomcat forkato eredita l'ambiente. In zsh/bash escapa `!` (`'-P!embedded-db'` o `\!`) |
| Alternativa con proprietà | `mvn -Ddb.url=jdbc:mysql://... [-Ddb.user=...] package cargo:run` + `DB_PASSWORD` in env | attiva `mysql-props` (passa `-DDB_URL/-DDB_USER` a Tomcat) e disattiva `embedded-db`; la password **mai** con `-D` (finirebbe in `ps`) |
| Smoke test senza DB | `-Pwith-h2 -Dspring.profiles.active=test` | H2 in modalità MySQL, mai in produzione |

Nota: `-Pmysql` da solo **non** disattiva `embedded-db` (Maven non permette a un profilo di spegnerne un altro): aggiungere `!embedded-db`. `app.dbargs` è definita vuota di default, quindi non resta irrisolta senza `-Ddb.url`.
Smoke test end-to-end: `scripts/smoke.sh [BASE_URL]`.
