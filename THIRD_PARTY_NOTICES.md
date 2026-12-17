# Third-party notices

Il codice originale di questo repository è sotto licenza MIT (vedi `LICENSE`). I contenuti di terzi elencati qui restano sotto le loro licenze; la MIT **non** si applica a essi.

| Componente | Dove | Licenza | Fonte (URL) | Attribuzione / condizioni |
|---|---|---|---|---|
| NIST SP 800-53 Rev. 4 (922 controlli, da OSCAL) | `backend/.../data/nist_sp800-53r4_controls.json` | Pubblico dominio (opera del governo USA); OSCAL content CC0 1.0 | https://nist.gov/itl/publications/nist-special-publication-800-series-general-information · https://github.com/usnistgov/oscal-content | Nessun obbligo; citazione NIST gradita |
| NIST SP 800-55 v1 (6 metriche) | `data/metrics.json` | Pubblico dominio (USA) | https://nvlpubs.nist.gov/nistpubs/SpecialPublications/NIST.SP.800-55v1.pdf · https://nist.gov/nist-research-library/library-faqs | Citazione gradita. Testo in italiano tradotto/adattato |
| Metriche A4Cloud (9) | `data/metrics.json` | Deliverable pubblici (PU) del progetto EU FP7 A4Cloud; **nessuna licenza aperta esplicita trovata** (diritti del consorzio) | https://cloudaccountability.eu/deliverables | Solo nome/formula/descrizione sintetica adattata, con attribuzione. Rischio residuo basso |
| Metriche SPECS (15) | `data/metrics.json` | Deliverable pubblici EU FP7 SPECS; **nessuna licenza aperta esplicita trovata** | https://cordis.europa.eu/project/id/610795 | Idem |
| Metriche MUSA (7) | `data/metrics.json` | Deliverable pubblici EU H2020 MUSA; **nessuna licenza aperta esplicita trovata** | https://musa-project.eu/documents2 | Idem |
| OWASP Risk Rating Methodology (fattori/scale) | `data/owasp_risk_rating.json` | CC BY-SA 4.0 (OWASP) | https://owasp.org/www-community/OWASP_Risk_Rating_Methodology | Attribuzione a OWASP; il file derivato resta CC BY-SA 4.0 (https://creativecommons.org/licenses/by-sa/4.0/) |
| STRIDE (classificazione Microsoft) | `data/stride_controls.json`, `threats.json` | Concetto/metodologia (non coperti da copyright); elenchi e testi redatti dall'autore | https://learn.microsoft.com/en-us/azure/security/develop/threat-modeling-tool-threats | Nome "STRIDE" citato a scopo descrittivo |
| CSA CCM v3.0.1 (solo nomi di 16 domini e ID dei controlli citati) | `data/csa_ccm_caiq.json`, campo `ccm_v301` in `metrics.json` | © Cloud Security Alliance, licenza propria: uso personale non commerciale, **no modifica, no ridistribuzione**; citazioni ammesse come fair use | https://cloudsecurityalliance.org/ccm-intellectual-property-rights-agreement · https://cloudsecurityalliance.org/download/artifacts/ccm-aicm-licensing-faq | Contiene solo identificatori e nomi di dominio (riferimenti), **non** il testo del CCM né le domande CAIQ. Attribuzione: "Cloud Controls Matrix © Cloud Security Alliance". Per usi commerciali contattare CSA |
| Mappature threat→controllo, questionario componenti | `data/threat_control_mapping.json`, `component_types_and_questionnaire.json` | Opera originale dell'autore (da tesi magistrale), MIT | — | — |
| AngularJS 1.5.11 + angular-route | `frontend/vendor/angular/` | MIT © Google | https://github.com/angular/angular.js/blob/master/LICENSE | Mantenere avviso (`LICENSE.md`) |
| Bootstrap 3.3.7 | `frontend/vendor/bootstrap/` | MIT © Twitter, Inc. | https://getbootstrap.com/docs/3.3/getting-started/#license-faqs | Mantenere avviso (`LICENSE`) |
| Glyphicons Halflings (font in Bootstrap) | `frontend/vendor/bootstrap/fonts/` | Distribuito con Bootstrap 3 sotto licenza MIT (concessione dell'autore Jan Kovařík a Bootstrap) | https://getbootstrap.com/docs/3.3/components/#glyphicons · https://glyphicons.com | Uso come parte di Bootstrap. Fuori da Bootstrap serve licenza GLYPHICONS |
| jQuery 1.12.4 | `frontend/vendor/jquery/` | MIT © jQuery Foundation | https://jquery.org/license/ | Mantenere avviso (`LICENSE.txt`) |
| Dipendenze Maven (non incluse nel repo, scaricate in build): Spring Boot/MVC/JDBC/Security Crypto | `pom.xml` | Apache 2.0 | https://spring.io/projects/spring-boot | — |
| mysql-connector-j | `backend/pom.xml` | GPL 2.0 con FOSS License Exception | https://github.com/mysql/mysql-connector-j/blob/release/9.x/LICENSE | Non ridistribuito nel repo; attenzione se si distribuiscono binari |
| H2 Database | `backend/pom.xml` (test/runtime) | MPL 2.0 / EPL 1.0 | https://h2database.com/html/license.html | — |
| MariaDB4j | `backend/pom.xml` (profilo) | Apache 2.0 (binari MariaDB: GPL 2.0) | https://github.com/MariaDB4j/MariaDB4j | Non ridistribuito nel repo |
| Screenshot e diagrammi UML (`docs/img`, `frontend/img/uml`) | — | Opera dell'autore (screenshot dell'app, diagrammi UML), MIT | — | I diagrammi UML derivano dal lavoro di tesi dell'autore (SUN 2014/2015): diritti dell'autore, eventuali diritti dell'università da verificare |

Ultima verifica licenze: 2026-12-17.
