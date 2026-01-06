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
public record PostgreSQLScheduleRecord(@CsvBindByPosition(position = 0) String uid, 
        @CsvBindByPosition(position = 1) String wttid,
        @CsvBindByPosition(position = 2) char stpInd,
        @CsvBindByPosition(position = 3) String startDate, 
        @CsvBindByPosition(position = 4) String endDate, 
        @CsvBindByPosition(position = 5) String daysRun, 
        @CsvBindByPosition(position = 6) String toc, 
        @CsvBindByPosition(position = 7) String origin,
        @CsvBindByPosition(position = 8) String dest, 
        @CsvBindByPosition(position = 9) String startTime, 
        @CsvBindByPosition(position = 10) String endTime, 
        @CsvBindByPosition(position = 11) String jsonSchedule) {
}
