/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader;

import java.nio.file.Path;
import java.time.LocalDateTime;

/**
 *
 * @author supershaun
 */
public record ProducerConsumerConfig(
        String inputPath,
        Path processingDirectory,
        Path completedDirectory,
        CifFileType mode,
        String threadSuffix,
        String fileHash,
        LocalDateTime extractDateTime) {
}
