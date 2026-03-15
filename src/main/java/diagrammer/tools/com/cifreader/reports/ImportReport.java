/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.reports;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 *
 * @author supershaun
 */
@JsonAutoDetect(
    fieldVisibility = JsonAutoDetect.Visibility.ANY,
    getterVisibility = JsonAutoDetect.Visibility.NONE,
    isGetterVisibility = JsonAutoDetect.Visibility.NONE
)
public record ImportReport(String inputPath,
        String filename,
        Map<TOCStpKey, Integer> scheduleCounts,
        Map<String, Integer> stpCounts,
        Map<TOCActionKey, Integer> actionCounts,
        Map<ActionSTPKey, Integer> actionAndStpCounts,
        int numberStationEvents,
        int newLocations,
        int amendedLocations,
        int deletedLocations,
        String hash, 
        FileHeaderRecord fileHeaderRecord) {
    
    private static final ObjectMapper mapper = new ObjectMapper();
    
    public String toJson() {
         try {
            return mapper.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialise ImportReport", e);
        }
    }
    
    public String getFriendlyFileInfo() {
        StringBuilder sb = new StringBuilder();
        
        sb.append("File imported : \n");
        sb.append(filename());
        sb.append("\nFile hash   : \n");
        sb.append(hash);
        sb.append("\n\n");
        
        return sb.toString();
    }
    
    public String getFriendlyLocationCounts() {
        StringBuilder sb = new StringBuilder();
        
        sb.append("Locations imported:\n");
        sb.append("-------------------\n");
        
        sb.append(String.format("%-10s %-7d \n%-10s %-7d \n%-10s %-7d\n", "New", newLocations, "Amended", amendedLocations, "Deleted", deletedLocations));
        
        return sb.toString();
    }

    public String getFriendlyScheduleCounts() {
        StringBuilder sb = new StringBuilder();

        sb.append("\nSchedules by operator (LTP, Overlay, New or Cancellation)\n");

        sb.append("\nP, O and N schedules without an operator will be deletions\n");
        sb.append("C schedules without an operator could be a cancellation or a deletion of a cancellation\n");
        sb.append("This is summarised in the schedule type by action table\n");
        
        sb.append(String.format("%-5s %-7s %-7s %-7s %-7s%n",
                "TOC", "P", "O", "N", "C"));

        sb.append("\n--------------------------------\n");

        Set<String> tocs
                = scheduleCounts.keySet()
                        .stream()
                        .map(TOCStpKey::toc)
                        .collect(Collectors.toCollection(TreeSet::new));

        int totalP = 0;
        int totalO = 0;
        int totalN = 0;
        int totalC = 0;

        for (String toc : tocs) {

            int p = getStpCount(toc, "P");
            int o = getStpCount(toc, "O");
            int n = getStpCount(toc, "N");
            int c = getStpCount(toc, "C");

            totalP += p;
            totalO += o;
            totalN += n;
            totalC += c;

            sb.append(String.format("%-5s %-7d %-7d %-7d %-7d%n",
                    toc, p, o, n, c));
        }

        sb.append("--------------------------------\n");

        sb.append(String.format("%-5s %-7d %-7d %-7d %-7d%n",
                "TOTAL", totalP, totalO, totalN, totalC));

        return sb.toString();
    }
    
    public String getFriendlyScheduleActionCounts() {
        StringBuilder sb = new StringBuilder();

        sb.append("\nSchedules type (Permenant, New, Overlay or Cancellation) gruoped by action (New, Revise, Delete)\n");
        
        sb.append("\nThis will clarify how schedules are new cancellation, and how many cancellations are to be deleted (reinstatment of a P shcedule)\n\n");

        sb.append(String.format("%-5s %-7s %-7s %-7s %-7s%n",
                "Action", "P", "O", "N", "C"));

        sb.append("\n--------------------------------\n");

        Set<String> actions
                = actionAndStpCounts.keySet()
                        .stream()
                        .map(ActionSTPKey::action)
                        .collect(Collectors.toCollection(TreeSet::new));

        int totalP = 0;
        int totalO = 0;
        int totalN = 0;
        int totalC = 0;

        for (String action : actions) {

            int p = getActionAndStpCount(action, "P");
            int o = getActionAndStpCount(action, "O");
            int n = getActionAndStpCount(action, "N");
            int c = getActionAndStpCount(action, "C");

            totalP += p;
            totalO += o;
            totalN += n;
            totalC += c;

            sb.append(String.format("%-5s %-7d %-7d %-7d %-7d%n",
                    action, p, o, n, c));
        }

        sb.append("--------------------------------\n");

        sb.append(String.format("%-5s %-7d %-7d %-7d %-7d%n",
                "TOTAL", totalP, totalO, totalN, totalC));

        return sb.toString();
    }
    
    public String getFriendlyActionCounts() {
        StringBuilder sb = new StringBuilder();

        sb.append("\nSchedule action by operator\n");

        sb.append(String.format("%-5s %-7s %-7s %-7s%n",
                "TOC", "New", "Revise", "Delete"));

        sb.append("\n--------------------------------\n");

        Set<String> tocs
                = actionCounts.keySet()
                        .stream()
                        .map(TOCActionKey::toc)
                        .collect(Collectors.toCollection(TreeSet::new));

        int totalN = 0;
        int totalR = 0;
        int totalD = 0;

        for (String toc : tocs) {

            int n = getActionCount(toc, "N");
            int r = getActionCount(toc, "R");
            int d = getActionCount(toc, "D");

            totalN += n;
            totalR += r;
            totalD += d;

            sb.append(String.format("%-5s %-7d %-7d %-7d%n",
                    toc, n, r, d));
        }

        sb.append("--------------------------------\n");

        sb.append(String.format("%-5s %-7d %-7d %-7d%n",
                "TOTAL", totalN, totalR, totalD));

        return sb.toString();
    }
    
    public String getStationEvents() {
        StringBuilder sb = new StringBuilder();
        
        sb.append("--------------------------------\n");
        sb.append(String.format("\n%-20s : %-10d\n", "Number of station events", numberStationEvents()));
        sb.append("--------------------------------\n");
        
        return sb.toString();
    }

    private int getStpCount(String toc, String stp) {
        return scheduleCounts().getOrDefault(new TOCStpKey(toc, stp), 0);
    }
    
    private int getActionCount(String toc, String action) {
        return actionCounts().getOrDefault(new TOCActionKey(toc, action), 0);
    }
    
    private int getActionAndStpCount(String action, String stpInd) {
        return actionAndStpCounts().getOrDefault(new ActionSTPKey(action, stpInd), 0);
    }
}
