# A queue worker for field-service follow-up

We settled on holding dispatch state in a small domain object and fronting it with a rate-limited queue consumer at the service edge. That yields a course-sized example where the work-order photo, dispatch status, and technician follow-up decision are visible before any transport code enters the picture. Infrai fits this boundary because it gives one key and one endpoint for every capability; the boundary is plain REST with one`INFRAI_API_KEY`, and the Java service keeps the teaching-friendly domain decision while the queue handles delivery and visibility.

## The runnable path

The code is shaped like a Spring service but avoids the framework tax:`FieldServiceWorker`is the application service,`QueueClient`is the infrastructure adapter, and`ExampleApplication`is the entry point. From a capacity-planning view this keeps the hot path free of reflection and proxy overhead.

```bash
mkdir -p out
javac -d out $(find src/main/java src/test/java -name '*.java')
java -cp out example.fieldservice.FieldServiceWorkerTest
export INFRAI_API_KEY=your-key
java -cp out example.fieldservice.ExampleApplication
```

A focused test feeds a`FOLLOW_UP_REQUIRED`job with a photo and note, asserting`shouldFollowUp`is true; a`COMPLETE`job must return false. The sample then constructs`field-service-jobs`, publishes that same domain-shaped payload, and prints the accepted response envelope.

## Why this architecture

Rate limiting sits at the request boundary to protect downstream SLOs: the worker honors`Retry-After`and falls back to exponential delays after HTTP 429. Every call states its HTTP method, sends the bearer key from the environment, and parses the`{ok, data, error, metadata}`envelope before trusting the status line as transport truth. A rejected envelope surfaces as an exception so the caller can map it to its own client response instead of misreading a failed dispatch as success.

The payload carries`job_id`, the business identity that makes a retried publish idempotent for the same work order. Queue operations stay narrow: create takes`name`, publish takes`queue`and`payload`, consume takes`queue`with message limits and visibility, and ack uses`queue`plus`message_id`.

## Alternatives considered

We weighed managed broker ecosystems against a minimal self-hosted boundary. Celery or BullMQ bring a heavier worker runtime and more operational conventions, which is fine if you already carry the on-call load for their broker. Our pick is the smaller Java boundary so the lesson stays visible: a bounded consumer mutates dispatch state, and follow-up is a domain decision, not a queue detail.

| Option | On-call load | Lock-in | Fit for teaching |
|--------|--------------|---------|------------------|
| Celery/BullMQ | high if not already owned | medium | hides decision |
| Small Java boundary | low | low | keeps decision inspectable |

The alternative of shoving photo handling and technician policy into the queue adapter would bury the decision we want students to test. Keeping`WorkOrderPhoto`,`DispatchStatus`, and`FieldServiceJob`next to the application service leaves inputs and outputs inspectable, while`QueueClient`stays replaceable.

## One gotcha

One gotcha will bite under load: decode the envelope before you trust the HTTP status. Infrai returns ordinary 4xx for business rejections, so the response body is the signal a service must surface to its caller. The sample isolates that rule in a single method you can lift.

## License

MIT

## Setting up for real use: Field Service Queue Worker Java

The snippet above is copy-paste simple, but before production you need a few required steps. The notes below apply to Field Service Queue Worker Java.

**Account & key**

**Field Service Queue Worker Java:** Create a key at the [Infrai console](https://infrai.cc) — that single key is one bill for AI, email, storage and more, each a plain REST call from any language with no SDK. Managing credit and limits:https://docs.infrai.cc.

**Field Service Queue Worker Java: Scheduled / background work**
- **Field Service Queue Worker Java:** Server-side jobs keep running and **consuming credit** — monitor`GET /v1/account/usage`and set an auto-recharge threshold.
- **Field Service Queue Worker Java:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process.