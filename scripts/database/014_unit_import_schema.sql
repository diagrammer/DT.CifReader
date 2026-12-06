
-- ============================================================
-- 0. UNIT IMPORT STATUS
-- An enum showing how far through the process we are
-- ============================================================

DO $$
BEGIN
    IF to_regtype('unit_import.import_status') IS NULL THEN
        CREATE TYPE unit_import.import_status AS ENUM (
            'PARSED',
            'TIPLOC_RESOLVED',
            'SCHEDULE_RESOLVED',
            'COMPLETED',
            'FAILED',
            'DELETED'
        );
    END IF;
END
$$;

-- ============================================================
-- 1. DIAGRAM SETS
-- Named, independent collections of unit diagrams.
-- ============================================================

CREATE TABLE IF NOT EXISTS unit_import.diagram_sets (
    set_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    name TEXT NOT NULL,
    description TEXT,

    toc CHAR(2) NOT NULL,

    created_by VARCHAR(100) NOT NULL
        REFERENCES auth.users(username),

    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT diagram_sets_name_not_blank
        CHECK (length(trim(name)) > 0)
);


-- ============================================================
-- 2. DIAGRAM SET ASSOCIATIONS
-- Optional relationships between independently stored sets.
-- For example, an STP set associated with an LTP set.
-- ============================================================

CREATE TABLE IF NOT EXISTS unit_import.diagram_set_links (
    parent_set_id BIGINT NOT NULL
        REFERENCES unit_import.diagram_sets(set_id)
        ON DELETE CASCADE,

    child_set_id BIGINT NOT NULL
        REFERENCES unit_import.diagram_sets(set_id)
        ON DELETE CASCADE,

    PRIMARY KEY (parent_set_id, child_set_id),

    CONSTRAINT diagram_set_no_self_link
        CHECK (parent_set_id <> child_set_id)
);

CREATE INDEX IF NOT EXISTS idx_diagram_set_links_child
    ON unit_import.diagram_set_links(child_set_id);


-- ============================================================
-- 3. UNIT DIAGRAMS
-- One row per diagram within a named set.
-- ============================================================

CREATE TABLE IF NOT EXISTS unit_import.unit_diagrams (
    unit_diagram_id BIGINT GENERATED ALWAYS AS IDENTITY
        PRIMARY KEY,

    set_id BIGINT NOT NULL
        REFERENCES unit_import.diagram_sets(set_id)
        ON DELETE CASCADE,

    source_diagram_id BIGINT NOT NULL,

    depot CHAR(2) NOT NULL,
    diag_number INTEGER NOT NULL,

    plan_type schedules.stp_type NOT NULL,

    start_date DATE NOT NULL,
    end_date DATE NOT NULL,

    daysrun SMALLINT NOT NULL
        CHECK (daysrun BETWEEN 0 AND 127),

    sod_fuel REAL DEFAULT 0.00,

    stock VARCHAR(5) NOT NULL,
    toc CHAR(2) NOT NULL,

    CONSTRAINT unit_diagrams_valid_dates
        CHECK (end_date >= start_date),

    CONSTRAINT unit_diagrams_source_unique
        UNIQUE (set_id, source_diagram_id)
);

CREATE INDEX IF NOT EXISTS idx_unit_diagrams_set
    ON unit_import.unit_diagrams(set_id);

CREATE INDEX IF NOT EXISTS idx_unit_diagrams_validity
    ON unit_import.unit_diagrams(start_date, end_date);


-- ============================================================
-- 4. UNIT DIAGRAM EVENTS
-- Individual events in their original diagram sequence.
-- Presentation-level legs are not persisted.
-- ============================================================

CREATE TABLE IF NOT EXISTS unit_import.unit_diagram_events (
    event_id BIGINT GENERATED ALWAYS AS IDENTITY
        PRIMARY KEY,

    unit_diagram_id BIGINT NOT NULL
        REFERENCES unit_import.unit_diagrams(unit_diagram_id)
        ON DELETE CASCADE,

    event_no INTEGER NOT NULL,
    segment_no INTEGER,

    -- Original source information
    alias VARCHAR(100),
    alias_normalized VARCHAR(100),

    noteline TEXT,
    activity VARCHAR(20),

    route VARCHAR(20),
    event_times TIME[],

    day_offset INTEGER NOT NULL DEFAULT 0,

    leg_mileage REAL,
    wttid VARCHAR(10),
    coupled TEXT,

    -- Resolved information
    resolved_tiploc VARCHAR(7)
        REFERENCES locations.tiplocs_master(tiploc),

    resolved_schedule_id BIGINT
        REFERENCES schedules.schedules(schedule_id),

    resolved_schedule_leg INTEGER,

    CONSTRAINT unit_diagram_events_unique
        UNIQUE (unit_diagram_id, event_no)
);

CREATE INDEX IF NOT EXISTS idx_unit_diagram_events_schedule
    ON unit_import.unit_diagram_events(resolved_schedule_id)
    WHERE resolved_schedule_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_unit_diagram_events_tiploc
    ON unit_import.unit_diagram_events(resolved_tiploc)
    WHERE resolved_tiploc IS NOT NULL;


-- ============================================================
-- 5. IMPORT AUDIT
-- Records processing history independently of stored sets.
-- ============================================================

CREATE TABLE IF NOT EXISTS unit_import.audit (
    audit_id BIGINT GENERATED ALWAYS AS IDENTITY
        PRIMARY KEY,

    filename TEXT NOT NULL,
    file_hash TEXT NOT NULL UNIQUE,

    imported_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    diagram_count INTEGER,

    ltp_or_stp CHAR(1),
    start_date DATE,
    end_date DATE,

    status unit_import.import_status NOT NULL
        DEFAULT 'PARSED',

    imported_by VARCHAR(100) NOT NULL
        REFERENCES auth.users(username),

    report_json JSONB,

    -- Populated when successfully persisted
    set_id BIGINT
        REFERENCES unit_import.diagram_sets(set_id)
        ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_unit_import_audit_set
    ON unit_import.audit(set_id);

