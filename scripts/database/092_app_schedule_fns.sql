\echo '🔹 Creating app.locations_create_tt_definition()'
CREATE OR REPLACE FUNCTION app.schedules_create_tt_definition(p_tt_name varchar(20), p_start_date date, p_end_date date)
 RETURNS VOID
 LANGUAGE sql
 VOLATILE 
 SECURITY DEFINER
 SET search_path TO pg_catalog, pg_temp
AS $function$
	INSERT INTO 
	schedules.timetables(timetable_name, start_date, end_date) 
	VALUES (p_tt_name, p_start_date, p_end_date);
$function$;

\echo '🔹 Creating app.schedules_fetch_tt_details()'
CREATE OR REPLACE FUNCTION app.schedules_fetch_tt_details()
 RETURNS TABLE(timetable_name varchar(20), start_date date, end_date date)
 LANGUAGE sql
 STABLE STRICT SECURITY DEFINER
 SET search_path TO pg_catalog, pg_temp
AS $function$
	SELECT t.timetable_name, t.start_date, t.end_date
	FROM schedules.timetables AS t
	ORDER BY start_date DESC
$function$;

\echo '🔹 Creating app.schedules_legs_get_by_id()'
CREATE OR REPLACE FUNCTION app.schedules_legs_get_by_id(
    p_schedule_id bigint
)
RETURNS TABLE(
    schedule_id bigint, 
                     leg_no integer, 
                     location varchar(7), 
                     wtt_event time without time zone, 
                     pub_event time without time zone, 
                     event_type schedules.station_event,
                     platform varchar(3)
)
LANGUAGE sql
STABLE
STRICT
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
    SELECT schedule_id, 
                     leg_no, 
                     location, 
                     wtt_event, 
                     pub_event, 
                     event_type,
                     platform
                     FROM schedules.station_events
                     WHERE schedule_id = p_schedule_id
                     ORDER BY leg_no
$function$;

\echo '🔹 Creating app.schedules_header_get_by_id()'
CREATE OR REPLACE FUNCTION app.schedules_header_get_by_id(
    p_schedule_id bigint
)
RETURNS TABLE(
    schedule_id bigint,
    uid varchar(5), 
        wttid char(4), 
        stp_ind schedules.stp_type, 
        start_date date, 
        end_date date, 
        days_run integer, 
        toc char(2), 
        origin varchar(7), 
        destination varchar(7), 
        start_time time without time zone, 
        end_time time without time zone
)
LANGUAGE sql
STABLE
STRICT
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $function$
    SELECT schedule_id, 
        uid, 
        wttid, 
        stp_ind, 
        start_date, 
        end_date, 
        days_run, 
        toc, 
        origin, 
        destination, 
        start_time, 
        end_time
     FROM schedules.schedules
     WHERE schedule_id = p_schedule_id
$function$;

\echo '🔹 Creating app.schedules_active_schedules_for_date()'
CREATE OR REPLACE FUNCTION app.schedules_active_schedules_for_date(p_date date)
 RETURNS TABLE(schedule_id bigint, uid character, stp_ind schedules.stp_type)
 LANGUAGE sql
 STABLE
 SECURITY DEFINER
 SET search_path = pg_catalog, pg_temp
AS $function$
WITH
valid_schedules AS (
    SELECT s.*
    FROM schedules.schedules s
    WHERE
        p_date BETWEEN s.start_date AND s.end_date
    -- Second part is the days_run mask returning day of week 1 = Monday... 7 = Sunday
    AND (s.days_run::int & (1 << (extract(isodow FROM p_date)::int - 1))::int) <> 0
),
ranked AS (
    SELECT
        schedule_id,
        uid,
        stp_ind,
        ROW_NUMBER() OVER (
            PARTITION BY uid
            ORDER BY
                CASE stp_ind
                    WHEN 'C' THEN 1
                    WHEN 'O' THEN 2
                    WHEN 'N' THEN 3
                    WHEN 'P' THEN 4
                END
        ) AS rn
    FROM valid_schedules
)
SELECT
    schedule_id,
    uid,
    stp_ind
FROM ranked
WHERE rn = 1
AND stp_ind <> 'C';
$function$;

\echo '🔹 Creating app.schedules_active_schedules_for_date()'
CREATE OR REPLACE FUNCTION app.schedules_active_station_events_for_date(p_date date)
 RETURNS TABLE(
    schedule_id bigint,
    leg_no smallint,
    location character varying,
    wtt_event time without time zone,
    pub_event time without time zone,
    platform character varying,
    event_type schedules.station_event
 )
 LANGUAGE sql
 STABLE
 SECURITY DEFINER
 SET search_path = pg_catalog, pg_temp
AS $function$
SELECT
    e.schedule_id,
    e.leg_no,
    e.location,
    e.wtt_event,
    e.pub_event,
    e.platform,
    e.event_type
FROM app.schedules_active_schedules_for_date(p_date) a
JOIN schedules.station_events e
  ON e.schedule_id = a.schedule_id;
$function$;

\echo '🔹 Creating app.schedules_active_timetable_for_date()'
CREATE OR REPLACE FUNCTION app.schedules_timetable_for_date(p_date date)
RETURNS TABLE (
    timetable_id int,
    timetable_name varchar,
    start_date date,
    end_date date
)
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, pg_temp
AS $$
    SELECT
        t.timetable_id,
        t.timetable_name,
        t.start_date,
        t.end_date
    FROM schedules.timetables t
    WHERE p_date >= t.start_date
      AND p_date <= t.end_date
    LIMIT 1;
$$;

-- DROP FUNCTION app.station_lineup_for(text, date);

CREATE OR REPLACE FUNCTION app.schedules_station_lineup_for(p_tiploc text, p_date date)
 RETURNS TABLE(schedule_id bigint, leg_no smallint, uid character, wttid character, stp_ind schedules.stp_type, toc character, start_time time without time zone, origin character varying, destination character varying, end_time time without time zone, location character varying, platform character varying, wtt_event time without time zone, pub_event time without time zone, event_type schedules.station_event, start_date date, end_date date, days_run smallint)
 LANGUAGE sql
 STABLE STRICT SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'pg_temp'
AS $function$
  SELECT
    sl.schedule_id,
    sl.leg_no,
    sl.uid,
    sl.wttid,
    sl.stp_ind,
    sl.toc,
    sl.start_time,
    sl.origin,
    sl.destination,
    sl.end_time,
    sl.location,
    sl.platform,
    sl.wtt_event,
    sl.pub_event,
    sl.event_type,
    sl.start_date,
    sl.end_date,
    sl.days_run
  FROM schedules.station_lineup sl
  WHERE sl.location = p_tiploc
    AND p_date BETWEEN sl.start_date AND sl.end_date
    AND (sl.days_run::int & (1 << (extract(isodow from p_date)::int - 1))) <> 0
  ORDER BY sl.wtt_event, sl.uid, sl.wttid, sl.leg_no;
$function$
;


COMMIT;

