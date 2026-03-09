/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.location;

import com.opencsv.bean.CsvBindByPosition;

/**
 *
 * @author supershaun
 */
public record CIFLocationUpdate(@CsvBindByPosition(position = 0) String recordAction,
        @CsvBindByPosition(position = 1)String tiploc,
        @CsvBindByPosition(position = 2)String capsId,
        @CsvBindByPosition(position = 3)String nalco,
        @CsvBindByPosition(position = 4)String nlcCheck,
        @CsvBindByPosition(position = 5)String tpsDesc,
        @CsvBindByPosition(position = 6)String stanox,
        @CsvBindByPosition(position = 7)String poMcp,
        @CsvBindByPosition(position = 8)String crs,
        @CsvBindByPosition(position = 9)String capriDesc,
        @CsvBindByPosition(position = 10)String newTiploc,
        String spare) {
    
    public static CIFLocationUpdate POISON_PILL = new CIFLocationUpdate(null, null, null, null, null, null, null, null, null, null, null, null);
    
    public boolean isPoisonPill() {
        return this == POISON_PILL;
    }
}
