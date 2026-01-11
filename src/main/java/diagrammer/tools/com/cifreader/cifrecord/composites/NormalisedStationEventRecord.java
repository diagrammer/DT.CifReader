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
public record NormalisedStationEventRecord(@CsvBindByPosition(position = 0) String uid,
            @CsvBindByPosition(position = 1) String startDate,
            @CsvBindByPosition(position = 2) char stpInd,
            @CsvBindByPosition(position = 3) int legNo, 
            @CsvBindByPosition(position = 4) String location, 
            @CsvBindByPosition(position = 5) String eventTimeWtt,
            @CsvBindByPosition(position = 6) String eventTimePublic,
            @CsvBindByPosition(position = 7) String platform,
            @CsvBindByPosition(position = 8) char eventType) {}
