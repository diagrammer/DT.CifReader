/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.consumer;

import diagrammer.tools.com.cifreader.reports.ImportReport;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class LoggingRecordConsumer implements Runnable {

    private final String path;
    private final ImportReport reportToWrite;

    public LoggingRecordConsumer(ImportReport reportToWrite) {
        this.path = reportToWrite.inputPath() + "import_report.log";
        this.reportToWrite = reportToWrite;
    }

    @Override
    public void run() {
        System.getLogger(LoggingRecordConsumer.class.getName()).log(System.Logger.Level.INFO, "{0} now running", Thread.currentThread().getName());

        try (BufferedWriter bufferedWriter = new BufferedWriter(Files.newBufferedWriter(
                Path.of(path),
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING),
                1024 * 1024)) {
            
            bufferedWriter.append(reportToWrite.getLocationCounts());
            bufferedWriter.append(reportToWrite.getScheduleCounts());
            bufferedWriter.append(reportToWrite.getStationEvents());
            bufferedWriter.append(reportToWrite.getScheduleActionCounts());
            bufferedWriter.append(reportToWrite.getActionCounts());
            bufferedWriter.flush();

        } catch (IOException ex) {
            System.getLogger(LoggingRecordConsumer.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }

        System.getLogger(LoggingRecordConsumer.class.getName()).log(System.Logger.Level.INFO, "{0} Logging complete.", Thread.currentThread().getName());
    }
}
