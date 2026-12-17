-- SLA Editor: schema MySQL/MariaDB (InnoDB, utf8mb4). Idempotente (IF NOT EXISTS).
-- Tabelle 1-11 = ER della tesi (fig.15, p.71; la SPEC dice "10 tabelle" ma ne elenca 11).
-- Tabelle 12-15 e colonne marcate (EXT) = ESTENSIONI di questo progetto (auth, rischio, metriche scelte, threat multi-tipo).

CREATE TABLE IF NOT EXISTS users (
  idusers INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(25) NOT NULL,
  surname VARCHAR(45) NOT NULL,
  image MEDIUMBLOB NULL,
  image_type VARCHAR(30) NULL,            -- (EXT) content-type dello schema caricato
  password_hash VARCHAR(100) NULL,        -- (EXT) BCrypt; NULL = utente "legacy" senza credenziali (come in tesi)
  created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_users_name UNIQUE (name, surname)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS category (
  categoryname VARCHAR(45) NOT NULL PRIMARY KEY,
  description TEXT NULL                   -- (EXT)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS components (
  idcomponents INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(45) NOT NULL,
  description TEXT NULL,
  id_utente INT NOT NULL,
  componentcat VARCHAR(45) NOT NULL,
  CONSTRAINT fk_comp_user FOREIGN KEY (id_utente) REFERENCES users (idusers) ON DELETE CASCADE,
  CONSTRAINT fk_comp_cat FOREIGN KEY (componentcat) REFERENCES category (categoryname),
  CONSTRAINT uq_comp_name UNIQUE (id_utente, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS threats (
  idthreats INT NOT NULL PRIMARY KEY,
  threatname VARCHAR(45) NOT NULL,
  threatdescription LONGTEXT NULL,
  threatcat VARCHAR(45) NOT NULL,         -- primo tipo componente; tutti i tipi in threat_component_types (EXT)
  stride VARCHAR(45) NOT NULL,
  question VARCHAR(150) NULL,
  source VARCHAR(45) NULL,
  CONSTRAINT fk_threat_cat FOREIGN KEY (threatcat) REFERENCES category (categoryname)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS threat_component_types (   -- (EXT) un threat vale per 1..3 tipi componente
  threat INT NOT NULL,
  category VARCHAR(45) NOT NULL,
  PRIMARY KEY (threat, category),
  CONSTRAINT fk_tct_threat FOREIGN KEY (threat) REFERENCES threats (idthreats) ON DELETE CASCADE,
  CONSTRAINT fk_tct_cat FOREIGN KEY (category) REFERENCES category (categoryname)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS threats_per_component (
  idtpc INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  component INT NOT NULL,
  threat INT NOT NULL,
  CONSTRAINT fk_tpc_comp FOREIGN KEY (component) REFERENCES components (idcomponents) ON DELETE CASCADE,
  CONSTRAINT fk_tpc_threat FOREIGN KEY (threat) REFERENCES threats (idthreats),
  CONSTRAINT uq_tpc UNIQUE (component, threat)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS controls (
  idControl VARCHAR(15) NOT NULL PRIMARY KEY,
  controlName TEXT NULL,
  familyId TEXT NULL,
  familyName TEXT NULL,
  control INT NULL,
  enhancement INT NULL,
  controlDescription TEXT NULL,
  minrisk INT NULL,                       -- RICOSTRUITO: 1=baseline LOW, 2=MODERATE, 3=HIGH, 4=in nessuna baseline
  supplemental_guidance MEDIUMTEXT NULL   -- (EXT)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS control_suggested (
  id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  control VARCHAR(15) NOT NULL,
  threat INT NOT NULL,
  CONSTRAINT fk_cs_control FOREIGN KEY (control) REFERENCES controls (idControl),
  CONSTRAINT fk_cs_threat FOREIGN KEY (threat) REFERENCES threats (idthreats)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS controls_per_threat (
  id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  controlid VARCHAR(15) NOT NULL,
  StrideCat VARCHAR(45) NOT NULL,
  CONSTRAINT fk_cpt_control FOREIGN KEY (controlid) REFERENCES controls (idControl)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS controls_selected_by_users (
  id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  controlloscelto_id VARCHAR(15) NOT NULL,
  componente_id INT NOT NULL,
  CONSTRAINT fk_csu_control FOREIGN KEY (controlloscelto_id) REFERENCES controls (idControl),
  CONSTRAINT fk_csu_comp FOREIGN KEY (componente_id) REFERENCES components (idcomponents) ON DELETE CASCADE,
  CONSTRAINT uq_csu UNIQUE (controlloscelto_id, componente_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- una riga per (metrica, controllo NIST): nistcontrol e' VARCHAR(15) singolo in tesi; seq = identita' della metrica (EXT)
CREATE TABLE IF NOT EXISTS metrics (
  idmetrics INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  seq INT NOT NULL,
  metricname LONGTEXT NULL,
  metricdescr LONGTEXT NULL,
  formula MEDIUMTEXT NULL,
  input1 MEDIUMTEXT NULL,
  input2 MEDIUMTEXT NULL,
  `value` VARCHAR(45) NULL,
  unit VARCHAR(45) NULL,
  defaultt VARCHAR(45) NULL,
  `min` VARCHAR(3) NULL,
  `max` VARCHAR(3) NULL,
  operator VARCHAR(45) NULL,
  nistcontrol VARCHAR(15) NULL,
  threatname VARCHAR(45) NULL,
  STRIDE VARCHAR(45) NULL,
  threats_idthreats INT NULL,
  controls_idControl VARCHAR(15) NULL,    -- NULL se il controllo (es. AP-1, IP-1 privacy) non e' nel catalogo NIST caricato
  source VARCHAR(100) NULL,               -- (EXT)
  ccm VARCHAR(200) NULL,                  -- (EXT)
  CONSTRAINT fk_m_threat FOREIGN KEY (threats_idthreats) REFERENCES threats (idthreats),
  INDEX ix_metrics_seq (seq),
  CONSTRAINT fk_m_control FOREIGN KEY (controls_idControl) REFERENCES controls (idControl)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS immagini (    -- diagrammi UML easter egg: contenuto NON TROVATO (tabella vuota)
  idimmagini INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  immagine LONGBLOB NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ===== ESTENSIONI =====
CREATE TABLE IF NOT EXISTS auth_tokens (   -- token di sessione: si memorizza solo SHA-256
  token_hash CHAR(64) NOT NULL PRIMARY KEY,
  user_id INT NOT NULL,
  created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  expires_at TIMESTAMP NOT NULL,
  CONSTRAINT fk_tok_user FOREIGN KEY (user_id) REFERENCES users (idusers) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS risk_scores (   -- punteggi OWASP per componente (persistenza NON TROVATA in tesi)
  id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  component_id INT NOT NULL,
  mode VARCHAR(10) NOT NULL,              -- STRIDE | THREAT
  scope_key VARCHAR(45) NOT NULL,         -- categoria STRIDE oppure id threat
  factors TEXT NOT NULL,                  -- JSON dei 16 fattori
  likelihood DOUBLE NOT NULL,
  impact DOUBLE NOT NULL,
  risk_level VARCHAR(12) NOT NULL,
  CONSTRAINT fk_rs_comp FOREIGN KEY (component_id) REFERENCES components (idcomponents) ON DELETE CASCADE,
  CONSTRAINT uq_rs UNIQUE (component_id, scope_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS metrics_selected (  -- metriche scelte + valore obiettivo (persistenza NON TROVATA in tesi)
  id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  component_id INT NOT NULL,
  metric_seq INT NOT NULL,
  target_value VARCHAR(45) NULL,
  CONSTRAINT fk_ms_comp FOREIGN KEY (component_id) REFERENCES components (idcomponents) ON DELETE CASCADE,
  CONSTRAINT uq_ms UNIQUE (component_id, metric_seq)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
