/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.consumer;

import diagrammer.tools.com.cifreader.serialisers.Serialiser;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 *
 * @author supershaun
 * @param <T>
 */
public class RecordConsumer<T extends Record> implements Runnable {

    private final Serialiser<String> writer;
    private final BlockingQueue<T> recordQueue;
    private final String path;
    private final Integer flushRate;
    private final T poisonPill;

    public RecordConsumer(Serialiser writer, BlockingQueue<T> recordQueue, String path, Integer flushRate, T poisonPill) {
        this.writer = writer;
        this.recordQueue = recordQueue;
        this.path = path;
        this.flushRate = flushRate;
        this.poisonPill = poisonPill;
    }

    public RecordConsumer(Serialiser writer, BlockingQueue<T> recordQueue, String path) {
        this(writer, recordQueue, path, 1000, null);
    }

    @Override
    public void run() {
        System.getLogger(RecordConsumer.class.getName()).log(System.Logger.Level.INFO, "{0} now running", Thread.currentThread().getName());

        Integer numberRecords = 0;
        Integer numberAttempts = 0;

        try (BufferedWriter bufferedWriter = new BufferedWriter(Files.newBufferedWriter(
                Path.of(path),
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING),
                1024 * 1024)) {

            while (true) {
                T record = recordQueue.poll(500, TimeUnit.MILLISECONDS);

                if (record != null) {
                    if (record == poisonPill) {
                        // Nothing more to come - flush the buffer and finish up
                        System.getLogger(RecordConsumer.class.getName()).log(System.Logger.Level.WARNING, "{0} Poison pill. Flushing and finishing", Thread.currentThread().getName());
                        bufferedWriter.flush();
                        break;
                    }
                    
                    String output = writer.write(record);
                    bufferedWriter.write(output);

                    numberRecords++;

                    if (numberRecords % flushRate == 0) {
                        bufferedWriter.flush();
                    }

                    // Reset just in case there was some latency
                    numberAttempts = 0;
                } else {
                    System.getLogger(RecordConsumer.class.getName()).log(System.Logger.Level.WARNING, "{0} Failed to get a record, retrying", Thread.currentThread().getName());
                    numberAttempts++;
                }
            }

        } catch (IOException ex) {
            System.getLogger(RecordConsumer.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        } catch (InterruptedException ex) {
            System.getLogger(RecordConsumer.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            Thread.currentThread().interrupt();
        }

        System.getLogger(RecordConsumer.class.getName()).log(System.Logger.Level.INFO, "{0} Finishing up.", Thread.currentThread().getName());
    }
}
