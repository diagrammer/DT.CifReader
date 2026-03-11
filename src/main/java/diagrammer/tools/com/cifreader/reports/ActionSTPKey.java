/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.reports;

/**
 *
 * @author supershaun
 */
public record ActionSTPKey(String action, String stpInd) {
    @Override
    public String toString() {
        return action + ":" + stpInd;
    }
}
