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
public record ReducedNormalisedStationEventRecord(
            @CsvBindByPosition(position = 0) int legNo, 
            @CsvBindByPosition(position = 1) int dayOffset, 
            @CsvBindByPosition(position = 2) String location, 
            @CsvBindByPosition(position = 3) String eventTimeWtt,
            @CsvBindByPosition(position = 4) String eventTimePublic,
            @CsvBindByPosition(position = 5) String platform,
            @CsvBindByPosition(position = 6) char eventType) {}
