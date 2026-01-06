/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifbuilder;

import java.util.Set;

/**
 *
 * @author supershaun
 */
public class EndOfFileBuilder implements CIFBuilder {

    private CIFBuilder nextBuilder;
    
    @Override
    public boolean addLine(String line) {
        String nextState = line.substring(0,2);
        
        return nextState.equals("ZZ");
    }

    @Override
    public Set<String> getParsers() {
        return Set.of("ZZ");
    }

    @Override
    public CIFBuilder getNextBuilder() {
        return nextBuilder;
    }

    @Override
    public void setNextBuilder(CIFBuilder nextBuilder) {
        this.nextBuilder = nextBuilder;
    }
    
}
