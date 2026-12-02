/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import java.io.File;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;

/**
 *
 * @author supershaun
 */
public record FileHeaderRecordWithFile(FileHeaderRecord hdRecord, File file) {

    public String getCanonicalDirectoryName() {

        String date = hdRecord.getExtractDateAsLocalDate()
                .format(DateTimeFormatter.BASIC_ISO_DATE);

        String time = hdRecord.EXTRACT_TIME();

        String type = "U".equals(hdRecord.UPDATE_IND())
                ? "Update"
                : "Full";

        return date + " " + time + "-" + type;
    }

    public Path getProcessingDirectory(Path outputRoot) {
        return outputRoot.resolve(
                getCanonicalDirectoryName() + ".processing");
    }

    public Path getCompletedDirectory(Path outputRoot) {
        return outputRoot.resolve(
                getCanonicalDirectoryName());
    }
}
