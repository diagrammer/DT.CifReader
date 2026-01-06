/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifbuilder;

import java.util.Set;

/**
 *
 * @author supershaun
 */
public interface CIFBuilder {

    boolean addLine(String line);
    
    Set<String> getParsers();
    
    CIFBuilder getNextBuilder();

    void setNextBuilder(CIFBuilder nextBuilder);
}
