/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.producer;

/**
 *
 * @author supershaun
 */
public record CIFLine(int lineNo, String line) {
    public static final CIFLine POISON_PILL = new CIFLine(-1, null);
    
    public boolean isPoisonPill() {
        return this.equals(POISON_PILL);
    }
}
