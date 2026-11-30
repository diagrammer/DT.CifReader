/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */
package diagrammer.tools.com.cifreader;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import diagrammer.tools.com.cifreader.audit.CifRepository;
import diagrammer.tools.com.cifreader.modes.CleanMode;
import diagrammer.tools.com.cifreader.modes.FullImportMode;
import diagrammer.tools.com.cifreader.modes.RunningMode;
import diagrammer.tools.com.cifreader.modes.TestMode;
import diagrammer.tools.com.cifreader.modes.UpdateImportMode;
import diagrammer.tools.com.cifreader.pipeline.RebuildAuditsMode;
import org.springframework.jdbc.core.JdbcTemplate;

public class DTCifReader {

    public static void main(String[] args) {
        String RUN_MODE = CIFReaderConfig.get("dt.cifreader.run.mode");

        HikariConfig config = new HikariConfig();

        String jdbcUrl = String.format(
                "jdbc:postgresql://%s:%s/%s",
                CIFReaderConfig.getRequiredEnv("DT_DB_HOST"),
                CIFReaderConfig.getRequiredEnv("DT_DB_PORT"),
                CIFReaderConfig.getRequiredEnv("DT_DB_NAME")
        );

        config.setJdbcUrl(jdbcUrl);
        config.setUsername(CIFReaderConfig.getRequiredEnv("DT_DB_USER"));
        config.setPassword(SystemdCredentials.read("db-password"));

        HikariDataSource ds = new HikariDataSource(config);

        // Set up database config
        JdbcTemplate jdbcTemplate = new JdbcTemplate(ds);

        CifRepository repo = new CifRepository(jdbcTemplate);

        RunningMode mode = switch (RUN_MODE) {
            case ("FULL") ->
                new FullImportMode(repo);
            case ("UPDATE") ->
                new UpdateImportMode(repo);
            case ("CLEAN") ->
                new CleanMode(repo);
            case ("REBUILD_AUDIT") ->
                new RebuildAuditsMode(repo);
            case ("TEST") ->
                new TestMode(jdbcTemplate);
            default ->
                throw new IllegalStateException("Unexpected value: " + (RUN_MODE));
        };
                
        mode.run();
    }
}
