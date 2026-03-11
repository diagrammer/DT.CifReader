/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.composites.ScheduleEventRecord;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.location.CIFLocationRecord;
import diagrammer.tools.com.cifreader.producer.CIFLine;
import java.util.List;
import java.util.concurrent.BlockingQueue;

/**
 *
 * @author supershaun
 */
public record UpdateImportQueues(
        BlockingQueue<CIFLine> stringQueue,
        BlockingQueue<FileHeaderRecord> headerQueue,
        BlockingQueue<CIFLocationRecord> locationQueue,
        BlockingQueue<CIFBasicSchedule> scheduleQueue,
        BlockingQueue<CIFBasicSchedule> scheduleDeleteQueue,
        BlockingQueue<CIFBasicSchedule> stationEventQueue,
        BlockingQueue<List<ScheduleEventRecord>> stationOutputEventQueue
) {}
