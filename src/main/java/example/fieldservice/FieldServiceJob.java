package example.fieldservice;

public record FieldServiceJob(String jobId, WorkOrderPhoto photo, DispatchStatus status, String followUpNote) {}
