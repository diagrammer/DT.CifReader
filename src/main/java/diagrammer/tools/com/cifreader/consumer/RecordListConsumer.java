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
import java.util.List;
import java.util.concurrent.BlockingQueue;

/**
 *
 * @author supershaun
 * @param <T>
 */
public class RecordListConsumer<T extends Record> implements Runnable {

    private final Serialiser<String> writer;
    private final BlockingQueue<List<T>> recordQueue;
    private final Path path;
    private final Integer flushRate;
    private final T poisonPill;

    public RecordListConsumer(Serialiser writer, BlockingQueue<List<T>> recordQueue, Path path, Integer flushRate, T poisonPill) {
        this.writer = writer;
        this.recordQueue = recordQueue;
        this.path = path;
        this.flushRate = flushRate;
        this.poisonPill = poisonPill;
    }

    public RecordListConsumer(Serialiser writer, BlockingQueue<List<T>> recordQueue, Path path) {
        this(writer, recordQueue, path, 1000, null);
    }

    @Override
    public void run() {
        System.getLogger(RecordListConsumer.class.getName()).log(System.Logger.Level.INFO, "{0} now running", Thread.currentThread().getName());

        Integer numberRecords = 0;

        try (var bufferedWriter = new BufferedWriter(Files.newBufferedWriter(
                path,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING),
                1024 * 1024)) {

            while (true) {
                List<T> records = recordQueue.take();

                if (!records.isEmpty() && records.getFirst() == poisonPill) {
                    // Nothing more to do. Finish up and flush!
                    System.getLogger(RecordListConsumer.class.getName()).log(System.Logger.Level.INFO, "{0} Poison pill. Flushing and finishing", Thread.currentThread().getName());
                    System.getLogger(RecordListConsumer.class.getName()).log(System.Logger.Level.INFO, "{0} Items left to process: {1} ", new Object[]{Thread.currentThread().getName(), recordQueue.size()});
                    bufferedWriter.flush();
                    return;
                }

                for (T record : records) {
                    String output = writer.write(record);
                    bufferedWriter.write(output);
                    numberRecords++;
                }

                if (numberRecords % flushRate == 0) {
                    bufferedWriter.flush();
                }
            }
        } catch (IOException ex) {
            System.getLogger(RecordListConsumer.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        } catch (InterruptedException ex) {
            System.getLogger(RecordListConsumer.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            Thread.currentThread().interrupt();
        }
    }
}
