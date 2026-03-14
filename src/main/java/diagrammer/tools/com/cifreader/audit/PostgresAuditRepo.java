/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.audit;

import diagrammer.tools.com.cifreader.reports.ImportReport;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 *
 * @author supershaun
 */
public class PostgresAuditRepo implements ImportAuditRepository {

    private final JdbcTemplate jdbcTemplate;
    private final Set<String> hashes;

    public PostgresAuditRepo(JdbcTemplate jdbc) {
        this.jdbcTemplate = jdbc;
        this.hashes = initialise();
    }

    @Override
    public boolean hashExists(String hash) {
        return hashes.contains(hash);
    }

    @Override
    public void recordSuccessfulImport(ImportReport report) {
        try{
        int rows = jdbcTemplate.update(
                """
                insert into import_audit (
                    filename,
                    file_hash,
                    imported_at,
                    station_events,
                    new_locations,
                    amended_locations,
                    deleted_locations,
                    report_json
                )
                values (?, ?, now(), ?, ?, ?, ?, ?::jsonb)
                on conflict (file_hash) do nothing
                """,
                report.filename(),
                report.hash(),
                report.numberStationEvents(),
                report.newLocations(),
                report.amendedLocations(),
                report.deletedLocations(),
                report.toJson()
        );

        if (rows == 0) {
            throw new IllegalStateException(
                    "Duplicate import attempt for file: " + report.filename()
            );
        } else {
            System.getLogger(PostgresAuditRepo.class.getName()).log(System.Logger.Level.INFO, "Logged report into database. Hash: {0}.", report.hash());
            hashes.add(report.hash());
        }} catch (Exception e) {
            System.getLogger(PostgresAuditRepo.class.getName()).log(System.Logger.Level.ERROR, "Failed to update import_audit table\n\n{0}", e.toString());
        }
    }  

    @Override
    public List<ImportAuditRecord> recentImports(int limit) {
        return jdbcTemplate.query(
                """
        SELECT *
        FROM import_audit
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
        HashSet<String> hashesFromDb = new HashSet<>(jdbcTemplate.query(
                """
        SELECT file_hash
        FROM import_audit
        """,
                (rs, rowNum) -> rs.getString("file_hash")
        ));
        
        return hashesFromDb;
    }
}
