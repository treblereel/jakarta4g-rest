# jakarta4g-rest

Compile-time JAX-RS proxy generator for [J2CL](https://github.com/nicolestandifer3/nicolestandifer3-nicolestandifer3-nicolestandifer3.github.io) and [GWT](https://www.gwtproject.org/). Define standard Jakarta REST interfaces — the annotation processor generates type-safe HTTP client proxies that run in the browser.

## Features

- Standard Jakarta JAX-RS annotations (`@Path`, `@GET`, `@POST`, `@PUT`, `@DELETE`, `@PATCH`)
- Path, query, header, cookie, and form parameters
- Callback-based and Promise-based async APIs
- Automatic JSON serialization via [mapper-json](https://github.com/nicolestandifer3/nicolestandifer3-nicolestandifer3-nicolestandifer3.github.io)
- Request/response filters (interceptors)
- Configurable retry policy with exponential backoff
- Bearer token authentication
- Sub-resource locators
- Content negotiation (`@Produces`, `@Consumes`)
- Zero-reflection, J2CL-compatible output

## Maven Setup

Add the API runtime and the annotation processor to your project:

```xml
<dependencies>
    <!-- Runtime API -->
    <dependency>
        <groupId>org.treblereel.gwt.jakarta.rest</groupId>
        <artifactId>api</artifactId>
        <version>0.1-SNAPSHOT</version>
    </dependency>

    <!-- Annotation Processor (compile-time only) -->
    <dependency>
        <groupId>org.treblereel.gwt.jakarta.rest</groupId>
        <artifactId>processor</artifactId>
        <version>0.1-SNAPSHOT</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

## Quick Start

### 1. Define a JAX-RS interface

```java
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

@Path("/api/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface UserService {

    @GET
    @Path("/{id}")
    User getUser(@PathParam("id") long id);

    @POST
    User createUser(User user);

    @PUT
    @Path("/{id}")
    User updateUser(@PathParam("id") long id, User user);

    @DELETE
    @Path("/{id}")
    void deleteUser(@PathParam("id") long id);
}
```

### 2. Configure and create the caller

```java
RestConfig config = RestConfig.builder()
        .baseUrl("https://api.example.com")
        .build();

UserService service = new UserService_RestCaller(config);
```

The annotation processor generates `UserService_RestCaller` at compile time.

### 3. Make requests

```java
// Callback-based
Caller<UserService> caller = (Caller<UserService>) service;

caller.call((ResponseCallback<User>) user -> {
    // handle the user
}).onError((response, error) -> {
    // handle error
});
service.getUser(42);

// Promise-based
UserService_RestCaller restCaller = (UserService_RestCaller) service;
restCaller.promiseGetUser(42)
        .then(user -> { /* handle user */ })
        .catchError(error -> { /* handle error */ });
```

## Supported Annotations

| Annotation | Target | Description |
|---|---|---|
| `@Path` | Interface, Method | URL path (supports `{param}` templates) |
| `@GET` | Method | HTTP GET |
| `@POST` | Method | HTTP POST |
| `@PUT` | Method | HTTP PUT |
| `@DELETE` | Method | HTTP DELETE |
| `@PATCH` | Method | HTTP PATCH |
| `@PathParam` | Parameter | Binds to `{param}` in `@Path` |
| `@QueryParam` | Parameter | Adds `?name=value` to URL |
| `@HeaderParam` | Parameter | Adds custom HTTP header |
| `@CookieParam` | Parameter | Adds value to `Cookie` header |
| `@FormParam` | Parameter | Adds form field (URL-encoded body) |
| `@DefaultValue` | Parameter | Default value when parameter is `null` |
| `@Produces` | Interface, Method | Sets `Accept` header |
| `@Consumes` | Interface, Method | Sets `Content-Type` header |

## Configuration

`RestConfig` is built via the builder pattern:

```java
RestConfig config = RestConfig.builder()
        .baseUrl("https://api.example.com")
        .header("X-Api-Key", "my-key")
        .bearerToken("eyJhbGciOiJIUzI1NiJ9...")
        .timeoutMs(30000)
        .transport(new FetchTransport())
        .requestFilter(ctx -> {
            ctx.getHeaders().put("X-Request-Id", generateId());
        })
        .responseFilter((req, resp) -> {
            log("Status: " + resp.getStatusCode());
        })
        .retryPolicy(RetryPolicy.builder()
                .maxRetries(3)
                .delayMs(1000)
                .exponentialBackoff(true)
                .build())
        .build();
```

| Option | Default | Description |
|---|---|---|
| `baseUrl(String)` | `""` | Base URL prepended to all request paths |
| `header(String, String)` | — | Default header sent with every request |
| `bearerToken(String)` | — | Sets `Authorization: Bearer <token>` header |
| `bearerToken(Supplier<String>)` | — | Dynamic bearer token (evaluated per request) |
| `transport(RestTransport)` | `FetchTransport` | HTTP transport implementation |
| `requestFilter(ClientRequestFilter)` | — | Request interceptor (can add multiple) |
| `responseFilter(ClientResponseFilter)` | — | Response interceptor (can add multiple) |
| `timeoutMs(int)` | `0` (none) | Request timeout in milliseconds |
| `retryPolicy(RetryPolicy)` | `null` (none) | Automatic retry configuration |
| `scheduler(Scheduler)` | — | Custom task scheduler for retry delays |
| `exceptionMapper(ExceptionMapper)` | `null` | Maps HTTP errors to custom exception types |

## Callback API

Three callback interfaces handle async responses:

```java
Caller<UserService> caller = (Caller<UserService>) service;

// Simple success callback
caller.call((ResponseCallback<User>) user -> {
    console.log("Got user: " + user.getName());
});

// Full response callback (access status code and headers)
caller.call((FullResponseCallback<User>) (user, response) -> {
    int status = response.getStatusCode();
    String etag = response.getHeader("ETag");
});

// Error callback
caller.onError((response, throwable) -> {
    if (response != null) {
        console.log("HTTP " + response.getStatusCode());
    } else {
        console.log("Network error: " + throwable.getMessage());
    }
});

// Then invoke the method
service.getUser(42);
```

**Important:** Set callbacks *before* calling the service method. The method call triggers the HTTP request.

## Promise API

You can use `RestPromise<T>` as a return type directly in the interface:

```java
@Path("/api/users")
@Produces(MediaType.APPLICATION_JSON)
public interface UserService {

    @GET
    @Path("/{id}")
    RestPromise<User> getUser(@PathParam("id") long id);

    @POST
    RestPromise<User> createUser(User user);
}
```

Usage is straightforward — no casting, no separate method names:

```java
UserService service = new UserService_RestCaller(config);

service.getUser(42)
        .then(user -> {
            console.log("User: " + user.getName());
        })
        .catchError(error -> {
            console.log("Error: " + error.getMessage());
        });
```

Alternatively, for interfaces that use callback-style (non-`RestPromise`) return types, the processor generates a `promise`-prefixed variant for each method:

```java
// Interface returns User (callback-style)
// Generated: promiseGetUser() returning RestPromise<User>
UserService_RestCaller restCaller = (UserService_RestCaller) service;
restCaller.promiseGetUser(42)
        .then(user -> { ... })
        .catchError(error -> { ... });
```

Promise method naming convention: `methodName` -> `promiseMethodName`.

## Filters

Filters intercept requests and responses. They work like Jakarta JAX-RS `ClientRequestFilter` / `ClientResponseFilter`.

### Request Filter

```java
RestConfig config = RestConfig.builder()
        .baseUrl("https://api.example.com")
        .requestFilter(ctx -> {
            // Add headers
            ctx.getHeaders().put("X-Correlation-Id", correlationId);

            // Modify URL
            ctx.setUrl(ctx.getUrl() + "?_t=" + System.currentTimeMillis());

            // Abort request early (skip HTTP call)
            if (!isAuthenticated()) {
                ctx.abortWith(new RestResponse(401, "Unauthorized", "", Map.of()));
            }
        })
        .build();
```

### Response Filter

```java
RestConfig config = RestConfig.builder()
        .baseUrl("https://api.example.com")
        .responseFilter((requestCtx, responseCtx) -> {
            // Inspect or modify response
            if (responseCtx.getStatusCode() == 401) {
                refreshToken();
            }

            // Modify response body
            responseCtx.setBody(transform(responseCtx.getBody()));
        })
        .build();
```

## Retry Policy

Configure automatic retries for failed requests:

```java
RetryPolicy policy = RetryPolicy.builder()
        .maxRetries(3)           // max retry attempts (default: 3)
        .delayMs(1000)           // delay between retries in ms (default: 1000)
        .exponentialBackoff(true) // multiply delay on each retry
        .condition((response, error) -> {
            // custom retry condition
            return response != null && response.getStatusCode() >= 500;
        })
        .build();

RestConfig config = RestConfig.builder()
        .baseUrl("https://api.example.com")
        .retryPolicy(policy)
        .build();
```

By default, retries trigger on network errors and HTTP status codes 429, 502, 503, 504.

## Exception Mapper

Map HTTP error codes to specific exception types:

```java
RestConfig config = RestConfig.builder()
        .baseUrl("https://api.example.com")
        .exceptionMapper(response -> {
            switch (response.getStatusCode()) {
                case 404: return new NotFoundException(response);
                case 401: return new UnauthorizedException(response);
                case 403: return new ForbiddenException(response);
                default:
                    if (response.getStatusCode() >= 500) {
                        return new ServerErrorException(response);
                    }
                    return null; // use default RestException
            }
        })
        .build();
```

Built-in exception subclasses of `RestException`:

| Class | Status Code |
|---|---|
| `NotFoundException` | 404 |
| `UnauthorizedException` | 401 |
| `ForbiddenException` | 403 |
| `ServerErrorException` | 5xx |

Return `null` from the mapper to fall back to the default `RestException`. Works with both callback and promise APIs.

## Sub-resource Locators

JAX-RS sub-resource locators let you build hierarchical APIs:

```java
@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
public interface ParentResource {

    @GET
    String root();

    @Path("/users/{userId}")
    UserSubResource user(@PathParam("userId") long userId);

    @Path("/users/{userId}/posts")
    PostSubResource posts(@PathParam("userId") long userId);
}

public interface UserSubResource {
    @GET
    String get();

    @DELETE
    void delete();
}

public interface PostSubResource {
    @GET
    String list();

    @GET
    @Path("/{postId}")
    String getById(@PathParam("postId") String postId);
}
```

Usage:

```java
ParentResource parent = new ParentResource_RestCaller(config);

// Get user sub-resource — creates a new caller with baseUrl = /api/users/42
UserSubResource userSub = parent.user(42);

// Set callback on the sub-resource, then call
((Caller<UserSubResource>) userSub).call((ResponseCallback<String>) result -> {
    console.log("User: " + result);
});
userSub.get();
```

**Note:** Callbacks must be set on the sub-resource caller directly, not on the parent.

## Form Parameters

Use `@FormParam` with `@Consumes(APPLICATION_FORM_URLENCODED)` to send form data:

```java
@Path("/api/auth")
public interface AuthService {

    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.APPLICATION_JSON)
    String login(@FormParam("username") String username,
                 @FormParam("password") String password);
}
```

The generated proxy automatically encodes the body as `username=value&password=value`.

## JSON Serialization

The project integrates with [mapper-json](https://github.com/nicolestandifer3/nicolestandifer3-nicolestandifer3-nicolestandifer3.github.io) for JSON serialization. The annotation processor automatically:

1. Adds `@JSONMappers({YourType.class})` to the generated `*_RestCaller` class
2. Uses the generated `YourType_JsonMapperImpl.INSTANCE` for serialization/deserialization
3. Handles `List<T>` via `ListMapper`

Your model classes just need to be plain Java beans:

```java
public class User {
    private long id;
    private String name;
    private String email;

    // getters and setters
}
```

Make sure `mapper-json` annotation processor is also on the compile classpath so that `User_JsonMapperImpl` is generated.

## Custom Transport

The default `FetchTransport` uses the browser Fetch API. For non-browser environments (testing, server-side), implement `RestTransport`:

```java
public class MyTransport implements RestTransport {

    @Override
    public void send(RestRequest request, TransportCallback callback) {
        try {
            // Execute HTTP request using your preferred client
            // ...

            RestResponse response = new RestResponse(
                    statusCode, statusText, responseBody, responseHeaders);
            callback.onSuccess(response);
        } catch (Exception e) {
            callback.onError(e);
        }
    }
}
```

Then pass it to `RestConfig`:

```java
RestConfig config = RestConfig.builder()
        .baseUrl("https://api.example.com")
        .transport(new MyTransport())
        .build();
```

## Project Structure

```
jakarta4g-rest/
  api/          — Runtime API (Caller, RestConfig, RestTransport, RestPromise, ...)
  processor/    — Annotation processor (generates *_RestCaller classes)
  tests/        — Unit and integration tests
```

## Building

```bash
mvn clean install
```

Requires Java 17+.

## License

[Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)
