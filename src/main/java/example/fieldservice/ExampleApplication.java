package example.fieldservice;

public final class ExampleApplication {
    public static void main(String[] args) throws Exception {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("Set INFRAI_API_KEY before running the example");
        }
        QueueClient client = new QueueClient(key, "https://api.infrai.cc");
        FieldServiceWorker worker = new FieldServiceWorker(client, "field-service-jobs");
        WorkOrderPhoto photo = new WorkOrderPhoto("photo-17", "wo-204", "work-orders/wo-204/front.jpg");
        FieldServiceJob job = new FieldServiceJob("job-204", photo, DispatchStatus.FOLLOW_UP_REQUIRED,
                "Technician must confirm the replacement part after the visit");
        System.out.println(client.createQueue("field-service-jobs"));
        System.out.println(worker.dispatch(job));
        System.out.println("follow-up=" + worker.shouldFollowUp(job));
    }
}
