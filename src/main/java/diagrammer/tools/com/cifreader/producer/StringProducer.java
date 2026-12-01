/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.producer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.BlockingQueue;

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
        System.getLogger(StringProducer.class.getName())
                .log(System.Logger.Level.INFO,
                        "{0} now running",
                        Thread.currentThread().getName());

        try (BufferedReader reader = Files.newBufferedReader(
                Paths.get(path), StandardCharsets.UTF_8)) {

            String line;

            while ((line = reader.readLine()) != null) {
                stringQueue.put(new CIFLine(lineNo, line));
                lineNo++;
            }

        } catch (IOException ex) {
            throw new UncheckedIOException(
                    "Failed to read CIF file: " + path, ex);

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "CIF producer interrupted", ex);
        }

        // Only signal completion after successful reading.
        try {
            stringQueue.put(CIFLine.POISON_PILL);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Interrupted sending producer poison pill", ex);
        }
    }
}
