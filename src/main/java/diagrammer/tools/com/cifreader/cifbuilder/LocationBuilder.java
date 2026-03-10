/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifbuilder;

import diagrammer.tools.com.cifreader.cifrecord.CIFParser;
import diagrammer.tools.com.cifreader.cifrecord.location.FullLocationParser;
import diagrammer.tools.com.cifreader.cifrecord.location.CIFLocationRecord;
import diagrammer.tools.com.cifreader.reports.ImportReportCollector;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author supershaun
 */
public class LocationBuilder implements CIFBuilder {

    private final Map<String, CIFParser<CIFLocationRecord>> parsers;
    private final BlockingQueue<CIFLocationRecord> upsertLocationQueue;
    private final List<CIFLocationRecord> rejectedLocs;
    private final ImportReportCollector collector;

    public LocationBuilder(BlockingQueue<CIFLocationRecord> locationQueue, ImportReportCollector collector) {
        this.upsertLocationQueue = locationQueue;
        this.rejectedLocs = new ArrayList<>();
        this.parsers = new HashMap<>();

        // Consistent with other buliders which does need different parsers in case you were wondering why no private final FullLocationParser.
        parsers.put("TI", new FullLocationParser());
        parsers.put("TA", new FullLocationParser());
        parsers.put("TD", new FullLocationParser());
        
        this.collector = collector;
    }

    @Override
    public boolean addLine(String line) {
        String nextState = line.substring(0, 2);
        CIFLocationRecord locRecord;

        switch (nextState) {
            case ("TI"), ("TA"), ("TD") -> {
                locRecord = parsers.get(nextState).parse(line);

                if (locRecord == null) {
                    Logger.getLogger(LocationBuilder.class.getName())
                            .log(Level.WARNING,
                                    "Location not queued {0}", line);

                    // Correct type of record but line possibly dodgy (not of right length)
                    return true;
                }

                try {
                    boolean recordOffer = upsertLocationQueue.offer(locRecord, 500, TimeUnit.MILLISECONDS);

                    if (!recordOffer) {
                        rejectedLocs.add(locRecord);
                    } else {
                        collector.recordLocationSeen(locRecord);
                    }

                } catch (InterruptedException ex) {
                    Logger.getLogger(LocationBuilder.class.getName()).log(Level.SEVERE, null, ex);
                    Thread.currentThread().interrupt();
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
