TRUNCATE
    locations.locations,
    locations.tiplocs_master,
    locations.tiplocs_versions,
    schedules.schedules,
    schedules.station_events,
    cif_import.station_events_tmp,
    cif_import.import_audit,
    cif_import.stage_schedules_update,
    cif_import.stage_station_events_update  
RESTART IDENTITY;
