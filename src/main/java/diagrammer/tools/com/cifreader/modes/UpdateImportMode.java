/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.modes;

import diagrammer.tools.com.cifreader.CifFileType;
import diagrammer.tools.com.cifreader.audit.CifRepository;
import diagrammer.tools.com.cifreader.pipeline.DirectoryScanResult;
import diagrammer.tools.com.cifreader.pipeline.DirectoryScanner;
import diagrammer.tools.com.cifreader.reports.ExecutionReportCollector;
import diagrammer.tools.com.cifreader.reports.ExecutionReportWriter;
import diagrammer.tools.com.cifreader.reports.ExecutionStatus;
import java.io.IOException;
import java.nio.file.Path;

/**
 *
 * @author supershaun
 */
public class UpdateImportMode implements RunningMode {

    private final CifRepository repo;

    public UpdateImportMode(CifRepository repo) {
        this.repo = repo;
    }

    @Override
    public void run() {

        ExecutionReportCollector reporter
                = new ExecutionReportCollector();

        ExecutionReportWriter writer
                = new ExecutionReportWriter();
        
        DirectoryScanner directoryScanner = new DirectoryScanner(repo, reporter);

        try {
            DirectoryScanResult result
                    = directoryScanner.run(CifFileType.UPDATE);

            reporter.recordScanResult(result);

            for (Runnable job : result.jobs()) {
                job.run();
                reporter.recordFileCompleted();
            }

            reporter.setStatus(
                    result.isPartial()
                    ? ExecutionStatus.PARTIAL
                    : ExecutionStatus.COMPLETED
            );

            reporter.info("Selected import jobs completed.");

        } catch (RuntimeException ex) {

            reporter.error("Update execution aborted: "
                    + ex.getMessage());

            throw ex;

        } finally {
            try {                
                Path reportPath = writer.write(
                        reporter.toReport(),
                        "UPDATE"
                );

                System.out.println(
                        "Execution report written to: " + reportPath
                );

            } catch (IOException ex) {
                System.getLogger(UpdateImportMode.class.getName())
                        .log(System.Logger.Level.ERROR,
                                "Failed to write execution report", ex);
            }
        }
    }
}
