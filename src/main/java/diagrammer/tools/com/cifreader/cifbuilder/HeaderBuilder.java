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
import diagrammer.tools.com.cifreader.reports.ImportReportCollector;

/**
 *
 * @author supershaun
 */
public class HeaderBuilder implements CIFBuilder {

    private final Map<String, CIFParser> parsers;
    private final BlockingQueue<FileHeaderRecord> headerQueue;
    private final List<FileHeaderRecord> rejectedHeader;
    private final ImportReportCollector collector;
    
    public HeaderBuilder(BlockingQueue<FileHeaderRecord> headerQueue, ImportReportCollector collector) {
        this.headerQueue = headerQueue;
        this.rejectedHeader = new ArrayList<>();
        this.parsers = new HashMap<>();
        this.collector = collector;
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
                    
                    collector.setFileHeader(fhRec);
                    
                    if(!recordOffer) {
                        rejectedHeader.add(fhRec);
                    }
                    
                } catch (InterruptedException ex) {
                    Logger.getLogger(HeaderBuilder.class.getName()).log(Level.SEVERE, null, ex);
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
    
}
