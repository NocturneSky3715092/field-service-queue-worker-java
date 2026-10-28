package example.fieldservice;

public final class FieldServiceWorkerTest {
    public static void main(String[] args) {
        WorkOrderPhoto photo = new WorkOrderPhoto("photo-1", "wo-1", "photos/wo-1.jpg");
        FieldServiceJob followUp = new FieldServiceJob("job-1", photo, DispatchStatus.FOLLOW_UP_REQUIRED, "Call technician");
        FieldServiceJob complete = new FieldServiceJob("job-2", photo, DispatchStatus.COMPLETE, "");
        FieldServiceWorker worker = new FieldServiceWorker(null, "field-service-jobs");
        check(worker.shouldFollowUp(followUp), "follow-up status should be actionable");
        check(!worker.shouldFollowUp(complete), "complete status should not be actionable");
        System.out.println("FieldServiceWorkerTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
