/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author supershaun
 */
public class CifPipelineRunner {

    public void runAll(List<NamedTask> tasks) {

        List<Thread> threads = new ArrayList<>();

        for (NamedTask task : tasks) {
            threads.add(
                    Thread.ofVirtual()
                            .name(task.name())
                            .start(task.task())
            );
        }

        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                System.getLogger(CifPipelineRunner.class.getName())
                        .log(System.Logger.Level.ERROR, "Interrupted", ex);
                break;
            }
        }
    }
}
