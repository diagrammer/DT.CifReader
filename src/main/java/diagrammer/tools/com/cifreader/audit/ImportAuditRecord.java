/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.audit;

import java.time.Instant;

/**
 *
 * @author supershaun
 */
public record ImportAuditRecord(
        long auditId,
        String filename,
        String fileHash,
        Instant importedAt,
        int stationEvents,
        int newLocations,
        int amendedLocations,
        int deletedLocations,
        String reportJson
) {}
