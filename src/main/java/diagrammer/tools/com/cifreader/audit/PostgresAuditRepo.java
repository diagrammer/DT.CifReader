/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.audit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import diagrammer.tools.com.cifreader.cifbuilder.UpdateFileStatus;
import diagrammer.tools.com.cifreader.reports.ImportReport;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 *
 * @author supershaun
 */
public class PostgresAuditRepo implements ImportAuditRepository {

    private final JdbcTemplate jdbc;
    private final Set<String> hashes;

    public PostgresAuditRepo(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.hashes = initialise();
    }

    private static final DateTimeFormatter CIF_DATE = DateTimeFormatter.ofPattern("ddMMyy");
    private static final DateTimeFormatter CIF_TIME = DateTimeFormatter.ofPattern("HHmm");

    private LocalDate parseCifDate(String value) {
        return LocalDate.parse(value, CIF_DATE);
    }

    private LocalTime parseCifTime(String value) {
        return LocalTime.parse(value, CIF_TIME);
    }

    @Override
    public boolean hashExists(String hash) {
        return hashes.contains(hash);
    }

    @Override
    public void recordSuccessfulImport(ImportReport report) {
        // Clean up dates and times for Postgres
        try {
            DateTimeFormatter cifDateFormatter = DateTimeFormatter.ofPattern("ddMMyy");
            LocalDate normalisedExtractDate = LocalDate.parse(report.fileHeaderRecord().EXTRACT_DATE(), cifDateFormatter);

            DateTimeFormatter cifTimeFormatter = DateTimeFormatter.ofPattern("HHmm");
            LocalTime normalisedExtractTime = LocalTime.parse(report.fileHeaderRecord().EXTRACT_TIME(), cifTimeFormatter);

            int rows = jdbc.update("""
                insert into cif_import.import_audit (
                    filename,
                    file_hash,
                    update_ind,
                    imported_at,
                    station_events,
                    new_locations,
                    amended_locations,
                    deleted_locations,
                    last_file_reference,
                    current_file_reference,
                    extract_date,
                    extract_time,
                    status,
                    report_json
                )
                values (?, ?, ?, now(), ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS cif_import.update_file_status), CAST (? AS jsonb))
                on conflict (file_hash) do nothing
                """,
                    report.filename(),
                    report.hash(),
                    report.fileHeaderRecord().UPDATE_IND(),
                    report.numberStationEvents(),
                    report.newLocations(),
                    report.amendedLocations(),
                    report.deletedLocations(),
                    report.fileHeaderRecord().LAST_FILE_REF(),
                    report.fileHeaderRecord().CURRENT_FILE_REF(),
                    normalisedExtractDate,
                    normalisedExtractTime,
                    UpdateFileStatus.PARSED.name(),
                    report.toJson()
            );

            if (rows == 0) {
                throw new IllegalStateException(
                        "Duplicate import attempt for file: " + report.filename()
                );
            } else {
                System.getLogger(PostgresAuditRepo.class.getName()).log(System.Logger.Level.INFO, "Logged report into database. Hash: {0}.", report.hash());
                hashes.add(report.hash());
            }

        } catch (org.springframework.dao.DataAccessException e) {
            e.printStackTrace();
            System.out.println("Root cause: " + e.getMostSpecificCause().getMessage());
            throw e;
        }
    }

    @Override
    public List<ImportAuditRecord> recentImports(int limit) {
        return jdbc.query(
                """
        SELECT *
        FROM cif_import.import_audit
        ORDER BY imported_at DESC
        LIMIT ?
        """,
                (rs, rowNum) -> new ImportAuditRecord(
                        rs.getLong("audit_id"),
                        rs.getString("filename"),
                        rs.getString("file_hash"),
                        rs.getTimestamp("imported_at").toInstant(),
                        rs.getInt("station_events"),
                        rs.getInt("new_locations"),
                        rs.getInt("amended_locations"),
                        rs.getInt("deleted_locations"),
                        rs.getString("report_json")
                ),
                limit
        );
    }

    private Set<String> initialise() {
        HashSet<String> hashesFromDb = new HashSet<>(jdbc.query(
                """
        SELECT file_hash
        FROM cif_import.import_audit
        """,
                (rs, rowNum) -> rs.getString("file_hash")
        ));

        return hashesFromDb;
    }

    @Override
    public void recordImportReport(ImportAuditRecord record) {
        ObjectMapper mapper = new ObjectMapper();

        try {
            JsonNode root = mapper.readTree(record.reportJson());
            JsonNode header = root.path("fileHeaderRecord");

            String sql = """
                INSERT INTO cif_import.import_audit (
                    filename,
                    file_hash,
                    update_ind,
                    imported_at,
                    station_events,
                    new_locations,
                    amended_locations,
                    deleted_locations,
                    last_file_reference,
                    current_file_reference,
                    extract_date,
                    extract_time,
                    status,
                    report_json
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?::cif_import.update_file_status, ?::jsonb)
                """;

            jdbc.update(
                    sql,
                    record.filename(),
                    record.fileHash(),
                    header.path("UPDATE_IND").asText(),
                    Timestamp.from(record.importedAt()),
                    record.stationEvents(),
                    record.newLocations(),
                    record.amendedLocations(),
                    record.deletedLocations(),
                    header.path("LAST_FILE_REF").asText(),
                    header.path("CURRENT_FILE_REF").asText(),
                    Date.valueOf(parseCifDate(header.path("EXTRACT_DATE").asText())),
                    Time.valueOf(parseCifTime(header.path("EXTRACT_TIME").asText())),
                    "PARSED",
                    record.reportJson()
            );
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to parse reportJson for " + record.filename(), ex);
        }
    }
}
