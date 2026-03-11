/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.consumer;

import diagrammer.tools.com.cifreader.reports.ImportReport;
import diagrammer.tools.com.cifreader.serialisers.JsonSerialiser;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class LoggingRecordConsumer implements Runnable {

    private final String friendlyReportPath;
    private final String jsonReportPath;
    private final JsonSerialiser jsonSerialiser;
    private final ImportReport reportToWrite;

    public LoggingRecordConsumer(ImportReport reportToWrite) {
        this.friendlyReportPath = reportToWrite.inputPath() + "import_report.log";
        this.jsonReportPath = reportToWrite.inputPath() + "import_report.json";
        this.jsonSerialiser = new JsonSerialiser();
        this.reportToWrite = reportToWrite;
    }

    @Override
    public void run() {
        System.getLogger(LoggingRecordConsumer.class.getName()).log(System.Logger.Level.INFO, "{0} now running", Thread.currentThread().getName());

        try (BufferedWriter bufferedWriter = new BufferedWriter(Files.newBufferedWriter(
                Path.of(friendlyReportPath),
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING),
                1024 * 1024)) {
            
            bufferedWriter.append(reportToWrite.getFriendlyFileInfo());
            bufferedWriter.append(reportToWrite.getFriendlyLocationCounts());
            bufferedWriter.append(reportToWrite.getFriendlyScheduleCounts());
            bufferedWriter.append(reportToWrite.getStationEvents());
            bufferedWriter.append(reportToWrite.getFriendlyScheduleActionCounts());
            bufferedWriter.append(reportToWrite.getFriendlyActionCounts());
            bufferedWriter.flush();

        } catch (IOException ex) {
            System.getLogger(LoggingRecordConsumer.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }
        
        String jsonReport = jsonSerialiser.write(reportToWrite);
        
        try (BufferedWriter bufferedWriter = new BufferedWriter(Files.newBufferedWriter(
                Path.of(jsonReportPath),
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING),
                1024 * 1024)) {
                bufferedWriter.append(jsonReport);
        } catch (IOException ex) {
            System.getLogger(LoggingRecordConsumer.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }

        System.getLogger(LoggingRecordConsumer.class.getName()).log(System.Logger.Level.INFO, "{0} Logging complete.", Thread.currentThread().getName());
    }
}
