\echo '====================================='
\echo '📦 Starting locations schema DB setup'
\echo '====================================='

\set ON_ERROR_STOP on

BEGIN;


DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_type t
        JOIN pg_namespace n ON n.oid = t.typnamespace
        WHERE t.typname = 'resolution_type'
          AND n.nspname = 'locations'
    ) THEN
        CREATE TYPE locations.resolution_type AS ENUM ('APPROVED','PREFERRED','INFERRED','MANUAL','UNRESOLVED');
    END IF;
END$$;

-- -------------------------------
-- Tables
-- -------------------------------
\echo '🔹 Creating tables'

CREATE TABLE IF NOT EXISTS locations.locations (
    record_id   VARCHAR(2),
    tiploc     VARCHAR(7) PRIMARY KEY,
    caps_id     VARCHAR(2),
    nalco      VARCHAR(6),
    nlc_check   VARCHAR(1),
    tps_desc    VARCHAR(26),
    stanox     VARCHAR(5),
    pompcp     VARCHAR(4),
    crs        VARCHAR(3),
    capri_desc VARCHAR(16),
    new_tiploc VARCHAR(7)
);

--- This will supercede locations.locations
CREATE TABLE IF NOT EXISTS cif_import.stage_locations_update (
    record_id   VARCHAR(2)  not null,
    tiploc      VARCHAR(7)  not null,
    caps_id     VARCHAR(2),
    nalco       VARCHAR(6),
    nlc_check   VARCHAR(1),
    tps_desc    VARCHAR(26),
    stanox      VARCHAR(5),
    pompcp      VARCHAR(4),
    crs         VARCHAR(3),
    capri_desc  VARCHAR(16),
    new_tiploc  VARCHAR(7)
);

CREATE TABLE IF NOT EXISTS locations.tiplocs_master (
    tiploc VARCHAR(7) PRIMARY KEY,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS locations.tiplocs_versions (
    location_version_id BIGSERIAL PRIMARY KEY,
    tiploc VARCHAR(7) NOT NULL,
    valid_from DATE NOT NULL,
    valid_to DATE NULL,
    caps_id    VARCHAR(2),
    nalco      VARCHAR(6),
    nlc_check  VARCHAR(1),
    tps_desc   VARCHAR(26),
    stanox     VARCHAR(5),
    pompcp     VARCHAR(4),
    crs        VARCHAR(3),
    capri_desc VARCHAR(16),
    new_tiploc VARCHAR(7),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT fk_location_versions_tiploc
        FOREIGN KEY (tiploc)
        REFERENCES locations.tiplocs_master(tiploc),

    CONSTRAINT fk_location_versions_new_tiploc
       FOREIGN KEY (new_tiploc)
       REFERENCES locations.tiplocs_master(tiploc),

    CONSTRAINT chk_location_versions_valid_range
        CHECK (valid_to IS NULL OR valid_to > valid_from),

    CONSTRAINT ex_tiplocs_versions_no_overlap
    EXCLUDE USING gist (
        tiploc WITH =,
        daterange(valid_from, COALESCE(valid_to, 'infinity'::date), '[)') WITH &&
    )
);

CREATE TABLE IF NOT EXISTS locations.diagram_alias_mapping (
    toc VARCHAR(2) NOT NULL,
    alias_normalized TEXT NOT NULL,
    tiploc VARCHAR(7) NOT NULL,

    CONSTRAINT diagram_alias_mapping_pk
        PRIMARY KEY (toc, alias_normalized),

    CONSTRAINT diagram_alias_mapping_tiploc_fk
        FOREIGN KEY (tiploc)
        REFERENCES locations.tiplocs_master(tiploc)
        ON DELETE RESTRICT
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_tiplocs_versions_one_open
ON locations.tiplocs_versions (tiploc)
WHERE valid_to IS NULL;

COMMIT;
