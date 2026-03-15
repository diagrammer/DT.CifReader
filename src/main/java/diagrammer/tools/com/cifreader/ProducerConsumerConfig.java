/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader;

import diagrammer.tools.com.cifreader.pipeline.OutputPaths;
import java.nio.file.Path;

/**
 *
 * @author supershaun
 */
public record ProducerConsumerConfig(String inputPath, String outputPath, DTCifReaderMode mode, String threadSuffix, String fileHash) {
    public OutputPaths createOutputPaths() {        
        return new OutputPaths(Path.of(outputPath(), CIFReaderConfig.get("output.header.csv")), 
                Path.of(outputPath(), CIFReaderConfig.get("output.location.csv")), 
                Path.of(outputPath(), CIFReaderConfig.get("output.schedule.csv")),
                Path.of(outputPath(), CIFReaderConfig.get("output.schedule.delete.csv")),
                Path.of(outputPath(), CIFReaderConfig.get("output.events.csv"))
        );
    }
}
