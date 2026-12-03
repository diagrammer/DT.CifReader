/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.reports;

import diagrammer.tools.com.cifreader.pipeline.DirectoryScanResult;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author supershaun
 */
public class ExecutionReportCollector implements ImportReporter {

    private final List<ReportEntry> entries = new ArrayList<>();
    private final LocalDateTime startedAt = LocalDateTime.now();
    private ExecutionStatus status = ExecutionStatus.FAILED;

    private int filesDiscovered;
    private int filesEligible;
    private int filesValidated;
    private int filesSelected;
    private int filesCompleted;

    private boolean sequenceInterrupted;
    private boolean fileLimitReached;

    @Override
    public void info(String message) {
        addEntry(ReportSeverity.INFO, message);
    }

    @Override
    public void warning(String message) {
        addEntry(ReportSeverity.WARNING, message);
    }

    @Override
    public void error(String message) {
        addEntry(ReportSeverity.ERROR, message);
    }

    private void addEntry(ReportSeverity severity, String message) {
        entries.add(new ReportEntry(
                LocalDateTime.now(),
                severity,
                message
        ));
    }

    public List<ReportEntry> getEntries() {
        return List.copyOf(entries);
    }

    public ExecutionReport toReport() {
        return new ExecutionReport(startedAt,
                LocalDateTime.now(),
                status,
                filesDiscovered,
                filesEligible, 
                filesValidated, 
                filesSelected, 
                filesCompleted, 
                sequenceInterrupted, 
                fileLimitReached, 
                entries
        );
    }

    public void recordScanResult(DirectoryScanResult result) {
        filesDiscovered = result.filesDiscovered();
        filesEligible = result.filesEligible();
        filesValidated = result.filesValidated();
        filesSelected = result.jobs().size();

        sequenceInterrupted = result.sequenceInterrupted();
        fileLimitReached = result.fileLimitReached();
    }

    public void recordFileCompleted() {
        filesCompleted++;
    }

    public void setStatus(ExecutionStatus status) {
        this.status = status;
    }
}
