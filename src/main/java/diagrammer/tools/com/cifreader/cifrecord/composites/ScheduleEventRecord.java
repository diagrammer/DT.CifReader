/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.composites;

import com.opencsv.bean.CsvBindByPosition;

/**
 * These can be created using the convertToEvent() methods on the ScheduleLocationOriginEvent, ScheduleLocationDestEvent and ScheduleIntermediateLocationEvent
 * @author supershaun
 */
public record ScheduleEventRecord(@CsvBindByPosition(position = 0) String uid,
            @CsvBindByPosition(position = 1) String stpInd,
            @CsvBindByPosition(position = 2) String startDate,
            @CsvBindByPosition(position = 3) int legNo,
            @CsvBindByPosition(position = 4) int dayOffset,
            @CsvBindByPosition(position = 5) String location, 
            @CsvBindByPosition(position = 6) String eventTimeWtt,
            @CsvBindByPosition(position = 7) String eventTimePublic,
            @CsvBindByPosition(position = 8) String platform,
            @CsvBindByPosition(position = 9) char eventType,
            @CsvBindByPosition(position = 10) int pathing,
            @CsvBindByPosition(position = 11) int engineering,
            @CsvBindByPosition(position = 12) int srtAdjustment,
            @CsvBindByPosition(position = 13) int performance
        ) {
    
    public static ScheduleEventRecord POISON_PILL = new ScheduleEventRecord(null, null, null, 0, 0, null, null, null, null, ' ', 0, 0, 0, 0);
    
    public boolean isPoisonPill() {
        return this == POISON_PILL;
    }
}
