/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.producer;

import diagrammer.tools.com.cifreader.consumer.RecordConsumer;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 *
 * @author supershaun
 */
public class StringProducer implements Runnable {

    private final String path;
    private final BlockingQueue<CIFLine> stringQueue;
    private int lineNo;

    public StringProducer(String path, BlockingQueue<CIFLine> stringQueue) {
        this.path = path;
        this.stringQueue = stringQueue;
        this.lineNo = 0;
    }

    @Override
    public void run() {
        System.getLogger(StringProducer.class.getName()).log(System.Logger.Level.INFO, "{0} now running", Thread.currentThread().getName());

        try (Stream<String> lines = Files.lines(Paths.get(path), Charset.forName("UTF-8"))) {
            lines.
                    map(
                            (line) -> new CIFLine(lineNo, line)
                    ).
                    forEach((cifRecordLine) -> {
                        try {
                            boolean offerResult = stringQueue.offer(cifRecordLine, 500, TimeUnit.MILLISECONDS);
                            lineNo++;

                            if (!offerResult) {
                                System.getLogger(StringProducer.class.getName()).log(System.Logger.Level.WARNING, "{0} unable to offer line \n{1}", new Object[]{Thread.currentThread().getName(), cifRecordLine});
                            }
                        } catch (InterruptedException ex) {
                            Logger.getLogger(StringProducer.class.getName()).log(Level.SEVERE, null, ex);
                        }
                    });
        } catch (IOException ex) {
            Logger.getLogger(StringProducer.class.getName()).log(Level.SEVERE, null, ex);
            Thread.currentThread().interrupt();
        } finally {
            // Signal the end of processing
            stringQueue.offer(CIFLine.POISON_PILL);
            System.getLogger(StringProducer.class.getName()).log(System.Logger.Level.INFO, "{0} Poison pill. Flushing and finishing", Thread.currentThread().getName());
        }
    }
}
