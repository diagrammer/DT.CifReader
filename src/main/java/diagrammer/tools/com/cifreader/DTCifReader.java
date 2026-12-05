/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */
package diagrammer.tools.com.cifreader;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import diagrammer.tools.com.cifreader.audit.CifRepository;
import diagrammer.tools.com.cifreader.modes.CleanMode;
import diagrammer.tools.com.cifreader.modes.FullImportMode;
import diagrammer.tools.com.cifreader.modes.RunMode;
import diagrammer.tools.com.cifreader.modes.RunningMode;
import diagrammer.tools.com.cifreader.modes.TestMode;
import diagrammer.tools.com.cifreader.modes.UpdateImportMode;
import diagrammer.tools.com.cifreader.pipeline.RebuildAuditsMode;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;

public class DTCifReader {

    public static void main(String[] args) {
        var RUN_MODE = getRunMode(args);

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
            case (RunMode.FULL) ->
                new FullImportMode(repo);
            case (RunMode.UPDATE) ->
                new UpdateImportMode(repo);
            case (RunMode.CLEAN) ->
                new CleanMode(repo);
            case (RunMode.REBULID_AUDIT) ->
                new RebuildAuditsMode(repo);
            case (RunMode.TEST) ->
                new TestMode(jdbcTemplate);
            default ->
                throw new IllegalStateException("Unexpected value: " + (RUN_MODE));
        };

        mode.run();
    }

    private static RunMode getRunMode(String[] args) {
        if (args.length != 1) {
            throw new IllegalArgumentException(
                    "Expected a run mode: FULL, UPDATE, CLEAN or TEST");
        }

        return RunMode.valueOf(args[0].toUpperCase(Locale.ROOT));
    }
}
