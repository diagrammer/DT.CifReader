/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package diagrammer.tools.com.cifreader.audit;

import diagrammer.tools.com.cifreader.reports.ImportReport;
import java.util.List;

/**
 *
 * @author supershaun
 */
public interface ImportAuditRepository {
    public boolean hashExists(String hash);
    
    public void recordSuccessfulImport(ImportReport report);
    
    public void recordImportReport(ImportAuditRecord report);
    
    public List<ImportAuditRecord> recentImports(int numberRecords);
}
