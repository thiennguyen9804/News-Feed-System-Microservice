---
type: "query"
date: "2026-12-25T14:57:27.977403+00:00"
question: "How does fanout processing interact with event publishing, recipient filtering, feed writes and notifications?"
contributor: "graphify"
outcome: "useful"
source_nodes: ["FanoutOrchestrator", "PostPublished", "SocialGraphPort", "UserQueryPort", "FeedWritePort", "NotificationListener", "CacheClient"]
---

# Q: How does fanout processing interact with event publishing, recipient filtering, feed writes and notifications?

## Answer

Expanded from original query via graph vocab: [fanout, postpublished, event, queue, social, port, feed, timeline, celebrity, cache]. FanoutOrchestrator handles local PostPublished and FanoutPostToUser events. It skips celebrity push, fetches followers, filters recipients through UserQueryPort, emits per-recipient work, then calls FeedWritePort. NotificationListener independently consumes the local PostPublished event. CacheClient currently uses process-local memory.

## Outcome

- Signal: useful

## Source Nodes

- FanoutOrchestrator
- PostPublished
- SocialGraphPort
- UserQueryPort
- FeedWritePort
- NotificationListener
- CacheClient