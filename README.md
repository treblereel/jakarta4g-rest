# jakarta4g-rest

Compile-time JAX-RS proxy generator for [J2CL](https://github.com/google/j2cl) and [GWT](https://www.gwtproject.org/). Define standard Jakarta REST interfaces — the annotation processor generates type-safe HTTP client proxies that run in the browser.

## Features

- Standard Jakarta JAX-RS annotations (`@Path`, `@GET`, `@POST`, `@PUT`, `@DELETE`, `@PATCH`, `@HEAD`, `@OPTIONS`)
- Path, query, header, cookie, form and multipart parameters
- Callback-based and Promise-based async APIs
- Automatic JSON serialization via [mapper-json](https://github.com/treblereel/mapper-json)
- File download and upload as `byte[]`, with the file name from `Content-Disposition`
- Request/response filters (interceptors)
- Request timeouts, and a retry policy with exponential backoff
- Bearer token authentication
- Sub-resource locators
- Content negotiation (`@Produces`, `@Consumes`)
- Compile-time errors for types the client cannot send or read
- Zero-reflection output for J2CL, GWT 2 and the JVM

## Maven Setup

The latest release on Maven Central is `0.2`. Features marked *since 0.3* are on the
`development` branch and come with the next release; to try them, build the project and use
`9999-SNAPSHOT`.

Add the runtime API as a dependency, and both annotation processors — this one and
mapper-json's, which writes the JSON mappers of your model classes — to the compiler:

```xml
<dependencies>
    <dependency>
        <groupId>org.treblereel.gwt.jakarta.rest</groupId>
        <artifactId>api</artifactId>
        <version>0.2</version>
    </dependency>
</dependencies>

<build>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-compiler-plugin</artifactId>
            <configuration>
                <annotationProcessorPaths>
                    <path>
                        <groupId>org.treblereel.gwt.jakarta.rest</groupId>
                        <artifactId>processor</artifactId>
                        <version>0.2</version>
                    </path>
                    <path>
                        <groupId>org.treblereel.gwt.json.mapper</groupId>
                        <artifactId>processor</artifactId>
                        <version>0.10</version>
                    </path>
                </annotationProcessorPaths>
            </configuration>
        </plugin>
    </plugins>
</build>
```

`annotationProcessorPaths` is needed from JDK 23 on, which no longer runs processors it finds on
the classpath.

For GWT 2, inherit the module:

```xml
<inherits name="org.treblereel.gwt.rest.REST"/>
```

J2CL needs nothing more.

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

UserService_RestCaller service = new UserService_RestCaller(config);
```

The annotation processor generates `UserService_RestCaller` at compile time. It implements both
`UserService` and `Caller<UserService>`.

### 3. Make requests

```java
// Callback-based: call(...) returns the service, whose method sends the request
service.onError((response, error) -> {
    // handle error
});
service.call((ResponseCallback<User>) user -> {
    // handle the user
}).getUser(42);

// Promise-based
service.promiseGetUser(42)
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
| `@HEAD` | Method | HTTP HEAD |
| `@OPTIONS` | Method | HTTP OPTIONS |
| `@PathParam` | Parameter | Binds to `{param}` in `@Path` |
| `@QueryParam` | Parameter | Adds `?name=value` to URL |
| `@HeaderParam` | Parameter | Adds custom HTTP header |
| `@CookieParam` | Parameter | Adds value to `Cookie` header |
| `@FormParam` | Parameter | Adds form field (URL-encoded, or multipart with `@Consumes("multipart/form-data")`) |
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
| `timeoutMs(int)` | `0` (none) | Request timeout in milliseconds; fails the call with `RestTimeoutException` (*since 0.3*) |
| `retryPolicy(RetryPolicy)` | `null` (none) | Automatic retry configuration |
| `scheduler(Scheduler)` | — | Custom task scheduler for retry delays |
| `exceptionMapper(ExceptionMapper)` | `null` | Maps HTTP errors to custom exception types |

## Callback API

Three callback interfaces handle async responses:

```java
// Error callback, for every call of this caller
service.onError((response, throwable) -> {
    if (response != null) {
        console.log("HTTP " + response.getStatusCode());
    } else {
        console.log("Network error: " + throwable.getMessage());
    }
});

// Simple success callback
service.call((ResponseCallback<User>) user -> {
    console.log("Got user: " + user.getName());
}).getUser(42);

// Full response callback (access status code and headers)
service.call((FullResponseCallback<User>) (user, response) -> {
    int status = response.getStatusCode();
    String etag = response.getHeader("ETag");
}).getUser(42);
```

**Important:** Set callbacks *before* calling the service method. The method call triggers the HTTP request.

An exception thrown by your callback is not taken for a failed request: it is neither passed
to the error callback nor retried (*since 0.3*).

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
service.promiseGetUser(42)
        .then(user -> { ... })
        .catchError(error -> { ... });
```

Promise method naming convention: `methodName` -> `promiseMethodName`. A method with no result
gives a `RestPromise<Void>`; you can also declare `RestPromise<Void>` in the interface.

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

A body that is not text — `byte[]`, or the parts of a multipart form — is in
`ctx.getRawBody()`, and `ctx.setRawBody(...)` replaces it, for example to sign it (*since 0.3*).
In the browser, a filter can send a `Blob` this way.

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
        .condition((response, error, attempt) -> {
            // custom retry condition
            return response != null && response.getStatusCode() >= 500;
        })
        .build();

RestConfig config = RestConfig.builder()
        .baseUrl("https://api.example.com")
        .retryPolicy(policy)
        .build();
```

By default, retries trigger on network errors, timeouts and HTTP status codes 429, 502, 503, 504.
The delay between retries runs on the transport's scheduler — in the browser, `setTimeout` — unless
you set one with `scheduler(...)`.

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

With `@Consumes("multipart/form-data")` the form is sent as multipart; a `byte[]` parameter is
sent as a file:

```java
@POST
@Path("/upload")
@Consumes("multipart/form-data")
String upload(@FormParam("title") String title, @FormParam("file") byte[] file);
```

Multipart needs a browser transport.

## Files *(since 0.3)*

A file is a `byte[]`, so the interface stays a plain Jakarta REST interface that a server can
implement too:

```java
@Path("/api/files")
public interface FileService {

    @GET
    @Path("/{name}")
    byte[] download(@PathParam("name") String name);

    @POST
    @Path("/{name}")
    void upload(@PathParam("name") String name, byte[] content);
}
```

- A download is read as bytes, never as text. Without `@Produces` it asks for any type
  (`Accept: */*`).
- An error response is still read as text, so the error callback and the exception mapper see
  what the server said.
- An upload is sent as it is, with `Content-Type: application/octet-stream` unless `@Consumes`
  names another type.

The name of a downloaded file, from the `Content-Disposition` header — `filename*` (UTF-8 or
ISO-8859-1) wins over `filename`, as RFC 6266 says:

```java
service.call((FullResponseCallback<byte[]>) (bytes, response) -> {
    String name = ContentDisposition.fileName(response); // null if the server names none
}).download("report");
```

## JSON Serialization

The project integrates with [mapper-json](https://github.com/treblereel/mapper-json) for JSON serialization. The annotation processor automatically:

1. Adds `@JSONMappers({YourType.class})` to the generated `*_RestCaller` class
2. Uses the generated `YourType_JsonMapperImpl.INSTANCE` for serialization/deserialization
3. Handles `List<T>` via `ListMapper`

Your model classes just need to be plain Java beans, with a constructor without arguments and
getters and setters:

```java
public class User {
    private long id;
    private String name;
    private String email;

    // getters and setters
}
```

Make sure the mapper-json annotation processor runs too (see [Maven Setup](#maven-setup)), so that
`User_JsonMapperImpl` is generated.

## Supported Types

A body or a result can be:

- `void`, `Void` or `RestPromise<Void>` — no result
- a primitive or its wrapper, or `String` — sent and read as text
- `byte[]` — sent and read as bytes (*since 0.3*)
- a JSON model class, or a `List` of one — sent and read as JSON

Anything else — `Map`, `Set`, arrays, `List<String>`, `Object`, interfaces, abstract or generic
classes, or classes of the JDK, Jakarta or elemental2 such as `Date`, `InputStream` or `Blob` — is
a compile error on the method (*since 0.3*):

```
Method 'tags': the result java.util.List<java.lang.String> is not supported: it holds
java.lang.String, which is not a JSON model class. The result can be void, a primitive or its
wrapper, String, byte[], a JSON model class, or a List of a JSON model class.
```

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

A request asks for its body as text or as bytes: `request.getResponseType()` is `TEXT` or
`BINARY`. For `BINARY`, pass the bytes as the last argument of the `RestResponse` constructor.
`request.getRawBody()` holds a body that is not text, and `request.getTimeoutMs()` the timeout.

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
  tests/        — Unit and integration tests on the JVM
  tests-j2cl/   — The client compiled by J2CL, tested in Chrome
  tests-gwt2/   — The client compiled by GWT 2, tested in Chrome
```

## Building

```bash
mvn clean install
```

Requires Java 17+. The browser tests need Java 21+ and Chrome (set `CHROME` if the GWT 2 tests
do not find it). To build without them:

```bash
mvn clean install -pl '!tests-j2cl,!tests-gwt2'
```

## License

[Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)
