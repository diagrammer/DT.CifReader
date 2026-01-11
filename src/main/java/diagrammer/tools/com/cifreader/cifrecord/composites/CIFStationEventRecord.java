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
public record CIFStationEventRecord(@CsvBindByPosition(position = 0) String uid,
            @CsvBindByPosition(position = 1) String startDate,
            @CsvBindByPosition(position = 2) char stpInd,
            @CsvBindByPosition(position = 3) int legNo, 
            @CsvBindByPosition(position = 4) String location, 
            @CsvBindByPosition(position = 5) String arr, 
            @CsvBindByPosition(position = 6) String dep, 
            @CsvBindByPosition(position = 7) String pass,
            @CsvBindByPosition(position = 8) String platform,
            @CsvBindByPosition(position = 9) char eventType) {
}
