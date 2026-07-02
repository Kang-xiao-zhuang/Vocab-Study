-- ============================================================================
-- ECDICT offline dictionary import (powers word auto-fill + preset wordbooks).
--
-- 1. Download ECDICT (the CSV edition) from:
--      https://github.com/skywind3000/ECDICT   ->  releases  ->  ecdict-csv.7z
--    Unzip to get `ecdict.csv` (~77万词条, ~40MB).
--
-- 2. Create the table (run this whole file in the `vocab` database).
--
-- 3. Import the CSV. MySQL 5.5 needs LOCAL INFILE; if you get
--    "The used command is not allowed", start the client with:  mysql --local-infile=1 -u root -p vocab
--    then run the LOAD DATA statement at the bottom (edit the path to your ecdict.csv).
-- ============================================================================

USE vocab;

CREATE TABLE IF NOT EXISTS dict (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  word        VARCHAR(64)  NOT NULL,
  phonetic    VARCHAR(64),
  definition  TEXT,                    -- English definition
  translation TEXT,                    -- Chinese translation
  pos         VARCHAR(24),             -- part-of-speech ratios, e.g. "n:80/v:20"
  collins     INT          DEFAULT 0,
  oxford      INT          DEFAULT 0,
  tag         VARCHAR(64),             -- "zk gk cet4 cet6 ky toefl ielts gre"
  bnc         INT          DEFAULT 0,
  frq         INT          DEFAULT 0,  -- frequency rank (smaller = more common)
  exchange    TEXT,
  detail      TEXT,
  audio       TEXT,
  PRIMARY KEY (id),
  KEY idx_dict_word (word),
  KEY idx_dict_tag (tag),
  KEY idx_dict_frq (frq)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Import (edit the path — use forward slashes; the CSV has a header row):
#  LOAD DATA LOCAL INFILE 'D:/Develop/idea_project/vocab-server/db/ecdict.csv'
--   INTO TABLE dict
--   CHARACTER SET utf8mb4
--   FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"'
--   LINES TERMINATED BY '\n'
--   IGNORE 1 LINES
--   (word, phonetic, definition, translation, pos, collins, oxford, tag, bnc, frq, exchange, detail, audio);
