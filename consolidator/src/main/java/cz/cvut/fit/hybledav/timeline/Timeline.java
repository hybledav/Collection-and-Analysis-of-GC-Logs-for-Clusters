package cz.cvut.fit.hybledav.timeline;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import cz.cvut.fit.hybledav.Blob;
import cz.cvut.fit.hybledav.Helper;
import cz.cvut.fit.hybledav.LogDir;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * AWS Lambda function handler for generating a timeline from S3 logs.
 */
public class Timeline implements RequestHandler<TimelineInput, TimelineOutput> {
    static S3Client client;

    /**
     * Handles the AWS Lambda request detailed info about a log stored in S3.
     *
     * @param timelineInput the input parameters for the timeline generation
     * @param context the AWS Lambda context
     * @return the detailed info
     */
    @Override
    public TimelineOutput handleRequest(TimelineInput timelineInput, Context context) {
        client = S3Client.builder().build();
        return getTimelineOutput(timelineInput);
    }

    /**
     * Retrieves the detailed info about a log stored in S3.
     *
     * @param timelineInput the input parameters for the timeline generation
     * @return the detailed info
     */
    TimelineOutput getTimelineOutput(TimelineInput timelineInput) {
        LogDir logDir = Helper.getLogDir(timelineInput.getPrefix(), timelineInput.getBucketName(), client);

        TimelineOutput output = new TimelineOutput();
        output.setCompression(logDir.getCompression());
        output.setStartTime(logDir.getStartTime());
        output.setTimeline(logDir.getChunks().values().stream().map(blob -> blob.timestamp().toEpochMilli()).sorted().toList());
        output.setAccumulators(logDir.getAccumulators().stream().map(Blob::key).toList());
        return output;
    }
}