/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.locationamend;

/**
 *
 * @author supershaun
 */
public record AmendLocationRecord(String recordId,
        String tiploc,
        String capsId,
        String nalco,
        String nlcCheck,
        String tpsDesc,
        String stanox,
        String poMcp,
        String crs,
        String capriDesc,
        String newTiploc,
        String spare) {   
}
