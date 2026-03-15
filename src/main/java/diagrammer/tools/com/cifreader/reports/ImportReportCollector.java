/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.reports;

import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.composites.ScheduleEventRecord;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.location.CIFLocationRecord;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 *
 * @author supershaun
 */
public class ImportReportCollector {

    private final String inputPath;
    private final String fileName;

    private int stationEventRowsEmitted;

    private final Map<TOCStpKey, Integer> scheduleCounts;
    private final Map<String, Integer> stpCounts;
    private final Map<TOCActionKey, Integer> actionCounts;
    private final Map<ActionSTPKey, Integer> actionAndStpCounts;

    private int newLocation;
    private int amendLocation;
    private int deleteLocation;
    
    private FileHeaderRecord fileHeaderRecord;
    private String sha256FileHash;

    public ImportReportCollector(String inputPath, String fileName) {
        this.inputPath = inputPath;
        this.fileName = fileName;
        this.scheduleCounts = new HashMap<>();
        this.stpCounts = new HashMap<>();
        this.actionCounts = new HashMap<>();
        this.actionAndStpCounts = new HashMap<>();
    }
    
    public void setSha256Hash(String hash) {
        this.sha256FileHash = hash;
    }
    
    public void setFileHeader(FileHeaderRecord fileHeaderRecord) {
        this.fileHeaderRecord = fileHeaderRecord;
    }

    public void recordLocationSeen(CIFLocationRecord locationUpdate) {
        switch (locationUpdate.recordAction()) {
            case ("TI") -> newLocation++;
            case ("TA") -> amendLocation++;
            case ("TD") -> deleteLocation++;
            default -> {}
        }
    }

    public void recordScheduleSeen(CIFBasicSchedule schedule) {
        scheduleCounts.merge(new TOCStpKey(schedule.scheduleExtraRecord().ATOC_CODE(), schedule.scheduleHeader().STP_INDICATOR()), 1, Integer::sum);

        stpCounts.merge(schedule.scheduleHeader().STP_INDICATOR(), 1, Integer::sum);

        actionCounts.merge(new TOCActionKey(schedule.scheduleExtraRecord().ATOC_CODE(), schedule.scheduleHeader().ACTION()), 1, Integer::sum);

        actionAndStpCounts.merge(new ActionSTPKey(schedule.scheduleHeader().ACTION(), schedule.scheduleHeader().STP_INDICATOR()), 1, Integer::sum);
    }

    public void recordStationEventRowsEmitted(List<ScheduleEventRecord> scheduleEvents) {
        stationEventRowsEmitted += scheduleEvents.size();
    }

    public ImportReport toReport() {
        return new ImportReport(
                inputPath,
                fileName,
                scheduleCounts,
                stpCounts,
                actionCounts,
                actionAndStpCounts,
                stationEventRowsEmitted,
                newLocation,
                amendLocation,
                deleteLocation,
                sha256FileHash,
                fileHeaderRecord
        );
    }
}
