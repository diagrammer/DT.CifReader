/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.modes;

import diagrammer.tools.com.cifreader.CifFileType;
import diagrammer.tools.com.cifreader.audit.CifRepository;
import diagrammer.tools.com.cifreader.pipeline.DirectoryScanner;
import diagrammer.tools.com.cifreader.pipeline.DirectoryScanResult;
import diagrammer.tools.com.cifreader.reports.ExecutionReportCollector;
import diagrammer.tools.com.cifreader.reports.ImportReporter;

/**
 *
 * @author supershaun
 */
public class FullImportMode implements RunningMode {
    
    private final CifRepository repo;

    public FullImportMode(CifRepository repo) {
        this.repo = repo;
    }

    @Override
    public void run() {
        ImportReporter reporter = new ExecutionReportCollector();
        DirectoryScanner directoryScanner = new DirectoryScanner(repo, reporter);

        DirectoryScanResult result = directoryScanner.run(CifFileType.FULL);

        for (Runnable job : result.jobs()) {
            job.run();
        }
    }

}
