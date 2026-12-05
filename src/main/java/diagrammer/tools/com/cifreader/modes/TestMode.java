/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.modes;

import diagrammer.tools.com.cifreader.CIFReaderConfig;
import diagrammer.tools.com.cifreader.SystemdCredentials;
import diagrammer.tools.com.config.DTCoreConfig;
import java.nio.file.Path;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 *
 * @author supershaun
 */
public class TestMode implements RunningMode {

    private final JdbcTemplate jdbcTemplate;

    public TestMode(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }
    
    @Override
    public void run() {
        String password = SystemdCredentials.read("db-password");

        var result = jdbcTemplate.queryForMap(
                "SELECT current_database(), current_user, session_user;"
        );

        if (password.isEmpty()) {
            throw new IllegalStateException("Database credential is empty");
        }

        System.out.println("Database credential loaded successfully");

        result.forEach((key, value)
                -> System.out.println(key + ": " + value));

        // Path Tests
        Path root = Path.of(
                CIFReaderConfig.getRequiredEnv("DT_CIF_ROOT"));

        Path updateInput = root.resolve(
                CIFReaderConfig.get("dt.cifreader.ciffile.input.path"));

        Path updateOutput = root.resolve(
                CIFReaderConfig.get("dt.cifreader.ciffile.output.path"));

        Path fullInput = root.resolve(
                CIFReaderConfig.get("dt.cifreader.ciffile.full.path"));

        System.out.println("Properties            : " + System.getenv("DT_CIF_PROPERTIES"));
        System.out.println("CIF Root              : " + root.toAbsolutePath());
        System.out.println("CIF Update Input      : " + updateInput.toAbsolutePath());
        System.out.println("CIF Update Output     : " + updateOutput.toAbsolutePath());
        System.out.println("CIF Full Import       : " + fullInput.toAbsolutePath());
    }

}
