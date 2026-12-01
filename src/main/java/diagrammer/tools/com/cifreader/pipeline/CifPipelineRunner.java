package diagrammer.tools.com.cifreader.pipeline;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class CifPipelineRunner {

    public void runAll(List<NamedTask> tasks) {

        try (ExecutorService executor
                = Executors.newVirtualThreadPerTaskExecutor()) {

            CompletionService<Void> completionService
                    = new ExecutorCompletionService<>(executor);

            List<Future<Void>> futures = new ArrayList<>();

            try {
                for (NamedTask task : tasks) {
                    futures.add(completionService.submit(() -> {
                        Thread.currentThread().setName(task.name());
                        task.task().run();

                        return null;
                    }));
                }

                for (int i = 0; i < tasks.size(); i++) {
                    completionService.take().get();
                }

            } catch (ExecutionException ex) {
                cancelAll(futures);
                throw new IllegalStateException(
                        "CIF pipeline task failed", ex.getCause());

            } catch (InterruptedException ex) {
                cancelAll(futures);

                Thread.currentThread().interrupt();

                throw new IllegalStateException(
                        "CIF pipeline interrupted", ex);
            } finally {
                cancelAll(futures);
            }
        }
    }

    private void cancelAll(List<Future<Void>> futures) {
        futures.forEach(future -> future.cancel(true));
    }
}
