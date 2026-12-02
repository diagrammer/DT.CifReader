/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.audit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import diagrammer.tools.com.cifreader.reports.ImportReport;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 *
 * @author supershaun
 */
public class CifRepository {

    private final JdbcTemplate jdbcTemplate;

    private static final String INSERT_AUDIT_SQL = """
        SELECT app.cif_import_insert_audit(
            CAST(? AS text), CAST(? AS text), CAST(? AS text),
            CAST(? AS timestamptz),
            CAST(? AS bigint), CAST(? AS bigint), CAST(? AS bigint), CAST(? AS bigint),
            CAST(? AS text), CAST(? AS text), CAST(? AS date), CAST(? AS time),
            CAST(? AS jsonb), CAST(? AS boolean)
        )
        """;

    public CifRepository(JdbcTemplate jdbc) {
        this.jdbcTemplate = jdbc;
    }

    private static final DateTimeFormatter CIF_DATE = DateTimeFormatter.ofPattern("ddMMyy");
    private static final DateTimeFormatter CIF_TIME = DateTimeFormatter.ofPattern("HHmm");

    private LocalDate parseCifDate(String value) {
        return LocalDate.parse(value, CIF_DATE);
    }

    private LocalTime parseCifTime(String value) {
        return LocalTime.parse(value, CIF_TIME);
    }

    public boolean hashExists(String hash) {
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
                "SELECT app.cif_import_hash_exists(CAST(? AS text))",
                Boolean.class, hash));
    }

    public void clean() throws SQLException {
        jdbcTemplate.execute("SELECT app.cif_clean()");
    }

    public void recordSuccessfulImport(ImportReport report) {
        // Clean up dates and times for Postgres
        try {
            DateTimeFormatter cifDateFormatter = DateTimeFormatter.ofPattern("ddMMyy");
            LocalDate normalisedExtractDate = LocalDate.parse(report.fileHeaderRecord().EXTRACT_DATE(), cifDateFormatter);

            DateTimeFormatter cifTimeFormatter = DateTimeFormatter.ofPattern("HHmm");
            LocalTime normalisedExtractTime = LocalTime.parse(report.fileHeaderRecord().EXTRACT_TIME(), cifTimeFormatter);

            Integer rows = jdbcTemplate.queryForObject(INSERT_AUDIT_SQL, Integer.class,
                    report.filename(),
                    report.hash(),
                    report.fileHeaderRecord().UPDATE_IND(),
                    null, // Use database current time
                    report.numberStationEvents(),
                    report.newLocations(),
                    report.amendedLocations(),
                    report.deletedLocations(),
                    report.fileHeaderRecord().LAST_FILE_REF(),
                    report.fileHeaderRecord().CURRENT_FILE_REF(),
                    normalisedExtractDate,
                    normalisedExtractTime,
                    report.toJson(),
                    true // Ignore duplicate hash; handled below
            );

            if (rows == null || rows == 0) {
                throw new IllegalStateException(
                        "Duplicate import attempt for file: " + report.filename()
                );
            } else {
                System.getLogger(CifRepository.class.getName()).log(System.Logger.Level.INFO, "Logged report into database. Hash: {0}.", report.hash());
            }

        } catch (org.springframework.dao.DataAccessException e) {
            e.printStackTrace();
            System.out.println("Root cause: " + e.getMostSpecificCause().getMessage());
            throw e;
        }
    }

    public void recordFailedImport(
            String filename,
            String fileHash,
            String failureMessage) {

        jdbcTemplate.execute(
                """
            SELECT app.cif_import_record_parse_failure(
                CAST(? AS text),
                CAST(? AS text),
                CAST(? AS text)
            )
            """,
                (PreparedStatement ps) -> {
                    ps.setString(1, filename);
                    ps.setString(2, fileHash);
                    ps.setString(3, failureMessage);
                    ps.execute();
                    return null;
                });
    }

    public boolean requiresParsing(String hash) {
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
                """
            SELECT app.cif_import_requires_parsing(
                CAST(? AS text)
            )
            """,
                Boolean.class,
                hash));
    }

    public List<ImportAuditRecord> recentImports(int limit) {
        return jdbcTemplate.query(
                """
        SELECT * FROM app.cif_import_recent_imports(CAST(? AS integer))
        ORDER BY imported_at DESC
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

    public void recordImportReport(ImportAuditRecord record) {
        ObjectMapper mapper = new ObjectMapper();

        try {
            JsonNode root = mapper.readTree(record.reportJson());
            JsonNode header = root.path("fileHeaderRecord");

            jdbcTemplate.queryForObject(INSERT_AUDIT_SQL, Integer.class,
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
                    record.reportJson(),
                    false // Preserve duplicate-key error
            );
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to parse reportJson for " + record.filename(), ex);
        }
    }

    public Optional<LocalDate> getLastParsedDate() {
        return Optional.ofNullable(
                jdbcTemplate.queryForObject(
                        "SELECT app.cif_import_last_parsed_date()",
                        LocalDate.class
                )
        );
    }

    public Optional<LocalDate> getLastAppliedDate() {
        return Optional.ofNullable(
                jdbcTemplate.queryForObject(
                        "SELECT app.cif_import_last_applied_date()",
                        LocalDate.class
                )
        );
    }

    public Optional<LocalDate> getLastFullDate() {
        return Optional.ofNullable(
                jdbcTemplate.queryForObject(
                        "SELECT app.cif_import_last_full_date()",
                        LocalDate.class));
    }
}
