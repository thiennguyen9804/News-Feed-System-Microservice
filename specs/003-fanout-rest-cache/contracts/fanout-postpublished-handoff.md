# PostPublished REST Handoff Contract

## Endpoint

`POST /internal/v1/fanout/post-published`

Post Service calls this versioned internal endpoint after a post has been persisted successfully. The endpoint is
reachable through the trusted service/API edge. Authentication and rate limiting remain at the stateless edge.

## Request

Content type: `application/json`

The request body is the shared `PostPublished` schema from the root OpenAPI contract:

```yaml
$ref: '../../../contracts/openapi.yaml#/components/schemas/PostPublished'
```

Required properties: `event_id`, `post_id`, `author_id`, and `created_at`. Fanout validates each required field and
invokes its existing fanout application flow.

## Responses

| Status                    | Meaning                                                                                              |
|---------------------------|------------------------------------------------------------------------------------------------------|
| `200 OK`                  | All required delivery messages were published and confirmed.                                         |
| `400 Bad Request`         | The event payload is invalid; no delivery work was published.                                        |
| `503 Service Unavailable` | A required store read or delivery publication failed. Post Service may retry with the same event ID. |

A failure may happen after some per-recipient tasks were already confirmed. This handoff is at-least-once; the
downstream worker must make repeated writes for the same `(recipient_id, post_id)` harmless.

## Compatibility

The existing RabbitMQ `PostPublished` listener remains supported. Post Service sends a given event through either REST
or RabbitMQ, not both.