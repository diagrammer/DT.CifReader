/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

/**
 *
 * @author supershaun
 */
public record OutputPaths(
        String headerPath,
        String tiplocsPath,
        String schedulePath,
        String scheduleDeletePath,
        String stationEventPath
) {}
