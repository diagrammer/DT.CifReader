/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.locationdelete;

import diagrammer.tools.com.cifreader.cifrecord.location.LocationRecord;

/**
 *
 * @author supershaun
 */
public record DeleteLocationRecord(String recordId,
        String tiploc,
        String spare) implements LocationRecord {

    @Override
    public String getTiploc() {
        return tiploc; // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }
    
}
