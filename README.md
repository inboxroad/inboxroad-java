# Inboxroad SDK for Java

Requires Java 17+ and Maven. Run `mvn verify` for tests and `mvn install` to install the checkout into your local Maven repository. Add dependency `com.inboxroad:inboxroad-java:0.1.0`.

Set `INBOXROAD_API_KEY` and use a verified sending address.

```java
import com.inboxroad.sdk.Inboxroad;
import java.util.Map;

var inboxroad = new Inboxroad(System.getenv("INBOXROAD_API_KEY"));
var result = inboxroad.send(Map.of(
    "from_email", "sender@example.com",
    "to_email", "recipient@example.com",
    "subject", "Hello from Inboxroad",
    "text", "Your first email from Java."
));
System.out.println(result.path("message_id").asText());
```

The client also supports bounces, complaints, contact lists, contacts and read-only template access. API exceptions expose the HTTP status, response body and Retry-After header.
