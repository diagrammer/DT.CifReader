/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.reports;

import java.time.LocalDateTime;

/**
 *
 * @author supershaun
 */
public record ReportEntry(
        LocalDateTime timestamp,
        ReportSeverity severity,
        String message) {
}
