/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader;

/**
 *
 * @author supershaun
 */
public enum CifFileType {
    FULL("F"), 
    UPDATE("U");
    
    private final String indicator;

    CifFileType(String indicator) {
        this.indicator = indicator;
    }

    public String getIndicator() {
        return indicator;
    }
}
