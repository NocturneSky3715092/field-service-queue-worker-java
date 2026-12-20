# A queue worker for field-service follow-up

The decision is to keep dispatch state in a small domain object and use a rate-limited queue consumer at the service boundary. That gives a course-sized example: readers can see the work-order photo, the dispatch status, and the technician follow-up decision before reading transport code.

Infrai keeps the boundary plain REST with one `INFRAI_API_KEY`; the Java service owns the teaching-friendly domain decision while the queue owns delivery and visibility.

## The runnable path

The source is deliberately shaped like a Spring service without requiring a framework: `FieldServiceWorker` is the application service, `QueueClient` is the infrastructure adapter, and `ExampleApplication` is the entry point.

```bash
mkdir -p out
javac -d out $(find src/main/java src/test/java -name '*.java')
java -cp out example.fieldservice.FieldServiceWorkerTest
export INFRAI_API_KEY=your-key
java -cp out example.fieldservice.ExampleApplication
```

The focused test supplies a `FOLLOW_UP_REQUIRED` job with a photo and note, and expects `shouldFollowUp` to be true; a `COMPLETE` job must return false. The example then creates `field-service-jobs`, publishes the same domain-shaped payload, and prints the accepted response envelope.

## Why this architecture

The worker is rate-limited at the request boundary: it honors `Retry-After` and otherwise uses exponential delays after HTTP 429. Every request names its HTTP method, sends the bearer key from the environment, and reads the `{ok, data, error, metadata}` envelope before treating the status as transport information. A rejected envelope becomes an exception, so a caller can map it to its own client response instead of mistaking it for a successful dispatch.

The payload carries `job_id`, which is the business identity used to make a retried publish represent the same work order. Queue requests themselves stay narrow: create takes `name`, publish takes `queue` and `payload`, consume takes `queue` with message limits and visibility, and acknowledgement uses `queue` plus `message_id`.

## Alternatives considered

Celery or BullMQ would provide a larger worker runtime and more operational conventions. They are reasonable when a team already runs their broker ecosystem, but this example chooses the smaller Java boundary so the central lesson remains visible: a bounded consumer changes dispatch state, and a follow-up is a domain decision rather than a queue detail.

The other option was to put photo handling and technician policy inside the queue adapter. That hides the decision students need to test. Keeping `WorkOrderPhoto`, `DispatchStatus`, and `FieldServiceJob` beside the application service makes the input and output inspectable, while `QueueClient` remains replaceable.

## One gotcha

The important gotcha is ordering: decode the envelope before using the HTTP status. Infrai uses ordinary 4xx responses for business rejections, so the response body is the useful result a service must surface. The sample keeps that rule in one method where it is easy to copy.

## License

MIT

## Setting up for real use: Field Service Queue Worker Java

The snippet above stays copy-paste simple. Before you ship, a few **required** steps: The details below apply to Field Service Queue Worker Java.

**Account & key**

**Field Service Queue Worker Java:** Create a key at the [Infrai console](https://infrai.cc) — one wallet for AI, email, storage and more, each a plain REST call. Managing credit and limits: https://docs.infrai.cc.

**Field Service Queue Worker Java: Scheduled / background work**
- **Field Service Queue Worker Java:** Server-side jobs keep running and **consuming credit** — monitor `GET /v1/account/usage` and set an auto-recharge threshold.
- **Field Service Queue Worker Java:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process.
