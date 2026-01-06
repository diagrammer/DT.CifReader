/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifbuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import diagrammer.tools.com.cifreader.cifrecord.CIFParser;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderParser;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;

/**
 *
 * @author supershaun
 */
public class HeaderBuilder implements CIFBuilder {

    private final Map<String, CIFParser> parsers;
    private final BlockingQueue<FileHeaderRecord> headerQueue;
    private final List<FileHeaderRecord> rejectedHeader;
    
    private CIFBuilder nextBuilder;
    
    public HeaderBuilder(BlockingQueue<FileHeaderRecord> headerQueue) {
        this.headerQueue = headerQueue;
        this.rejectedHeader = new ArrayList<>();
        this.parsers = new HashMap<>();
        parsers.put("HD", new FileHeaderParser());
    }
    
    @Override
    public boolean addLine(String line) {
        String nextState = line.substring(0, 2);
        FileHeaderRecord fhRec = null;

        switch (nextState) {
            case ("HD") -> {
                fhRec = (FileHeaderRecord) parsers.get(nextState).parse(line);
                
                try {
                    boolean recordOffer = headerQueue.offer(fhRec, 500, TimeUnit.MILLISECONDS);
                    
                    if(!recordOffer) {
                        rejectedHeader.add(fhRec);
                    }
                    
                } catch (InterruptedException ex) {
                    Logger.getLogger(LocationBuilder.class.getName()).log(Level.SEVERE, null, ex);
                }
            }
            default -> {
                return false;
            }
        }
        
        return true;
    }

    @Override
    public Set<String> getParsers() {
        return parsers.keySet();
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
