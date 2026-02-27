/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.composites;

import com.opencsv.bean.CsvBindByPosition;

/**
 *
 * @author supershaun
 */
public record PostgreSQLScheduleWithActionRecord(
        @CsvBindByPosition(position = 0) String action, 
        @CsvBindByPosition(position = 1) String uid, 
        @CsvBindByPosition(position = 2) String wttid,
        @CsvBindByPosition(position = 3) char stpInd,
        @CsvBindByPosition(position = 4) String startDate, 
        @CsvBindByPosition(position = 5) String endDate, 
        @CsvBindByPosition(position = 6) String daysRun, 
        @CsvBindByPosition(position = 7) String toc, 
        @CsvBindByPosition(position = 8) String origin,
        @CsvBindByPosition(position = 9) String dest, 
        @CsvBindByPosition(position = 10) String startTime, 
        @CsvBindByPosition(position = 11) String endTime, 
        @CsvBindByPosition(position = 12) String jsonSchedule) {
}
