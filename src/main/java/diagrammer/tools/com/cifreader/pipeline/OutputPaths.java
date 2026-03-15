/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import java.nio.file.Path;

/**
 *
 * @author supershaun
 */
public record OutputPaths(
        Path headerPath,
        Path tiplocsPath,
        Path schedulePath,
        Path scheduleDeletePath,
        Path stationEventPath
) {}
