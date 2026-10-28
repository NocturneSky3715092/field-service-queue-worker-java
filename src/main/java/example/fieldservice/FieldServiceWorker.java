package example.fieldservice;

import java.io.IOException;

public final class FieldServiceWorker {
    private final QueueClient queueClient;
    private final String queue;

    public FieldServiceWorker(QueueClient queueClient, String queue) {
        this.queueClient = queueClient;
        this.queue = queue;
    }

    public String dispatch(FieldServiceJob job) throws IOException, InterruptedException {
        String payload = "{\"job_id\":\"" + job.jobId() + "\",\"photo_id\":\""
                + job.photo().photoId() + "\",\"status\":\"" + job.status()
                + "\",\"follow_up_note\":\"" + job.followUpNote() + "\"}";
        return queueClient.publish(queue, payload);
    }

    public boolean shouldFollowUp(FieldServiceJob job) {
        return job.status() == DispatchStatus.FOLLOW_UP_REQUIRED && !job.followUpNote().isBlank();
    }
}
