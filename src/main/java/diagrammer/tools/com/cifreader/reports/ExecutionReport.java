/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.reports;

import java.time.LocalDateTime;
import java.util.List;

/**
 *
 * @author supershaun
 */
public record ExecutionReport(
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        ExecutionStatus status,
        int filesDiscovered,
        int filesEligible,
        int filesValidated,
        int filesSelected,
        int filesCompleted,
        boolean sequenceInterrupted,
        boolean fileLimitReached,
        List<ReportEntry> entries) {
}
