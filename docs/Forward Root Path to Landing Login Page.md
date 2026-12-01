To make `login.html` the default landing page when users visit **[http://localhost:8089/**](http://localhost:8089/**?utm_source=chatgpt.com), you need to coordinate Shibboleth and Spring Security.

Simply configuring `login.html` as a welcome file in `web.xml` is not sufficient because Shibboleth currently intercepts the request and automatically redirects unauthenticated users to Keycloak.

## 1. Desired behavior

I recommend implementing session-aware navigation.

| URL           | Not authenticated   | Authenticated             |
| ------------- | ------------------- | ------------------------- |
| `/`           | Custom login page   | Application home page     |
| `/login.html` | Custom login page   | Custom login page         |
| `/user`       | SAML authentication | User page                 |
| `/admin`      | SAML authentication | Admin page, if authorized |

This approach allows you to preserve your existing application home page and the post-authentication target.

## Step 1 — Modify `shibboleth2.xml`

Currently, your host-level configuration requires a Shibboleth session for every request except `login.html`.

You need to allow requests to the root URL `/` to reach Spring without forcing authentication.

Update your RequestMapper as follows:

```
<RequestMapper type="Native">

    <RequestMap>

        <!-- Existing Shibboleth website -->
        <Host name="localhost"
              scheme="http"
              port="8088"
              authType="shibboleth"
              requireSession="true"/>

        <!-- Legacy Spring application -->
        <Host name="localhost"
              scheme="http"
              port="8089"
              authType="shibboleth"
              requireSession="true">

            <!--
                Allow access to the custom login page
                without requiring a Shibboleth session.
            -->
            <Path name="login.html"
                  requireSession="false"/>

            <!--
                Allow access to the exact website root
                without forcing SAML authentication.
            -->
            <PathRegex regex="^/?$"
                       requireSession="false"/>

        </Host>

    </RequestMap>

</RequestMapper>
```

### What does this configuration do?

| Setting                  | Purpose                                      |
| ------------------------ | -------------------------------------------- |
| `authType="shibboleth"`  | Enables Shibboleth authentication processing |
| `requireSession="true"`  | Requires authentication by default           |
| `requireSession="false"` | Allows requests without an existing session  |
| `PathRegex regex="^/?$"` | Matches only the website root                |

This is commonly referred to as lazy session authentication.

When `requireSession="false"`:

- If a Shibboleth session exists, Shibboleth can still retrieve the user's attributes and supply the `uid` header.

- If no session exists, the request can continue anonymously to Spring Security.

This allows Spring Security to decide what happens next.

Keep the rest of the website protected.

## Step 2 — Create a Spring Security login entry point

Your current Spring Security configuration uses:

```
<bean id="forbiddenEntryPoint"
      class="org.springframework.security.web.authentication.Http403ForbiddenEntryPoint"/>
```

This entry point returns HTTP 403 when an unauthenticated user attempts to access a protected resource.

Instead, you want Spring Security to redirect the unauthenticated user to your custom login page.

Create a Java class named `SamlLoginEntryPoint.java`.

### File location

For example:

```
src/main/java/com/example/security/SamlLoginEntryPoint.java
```

Use your actual application's package name.

### SamlLoginEntryPoint.java

```
package com.example.security;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

public class SamlLoginEntryPoint
        implements AuthenticationEntryPoint {

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException)
            throws IOException, ServletException {

        // Redirect unauthenticated users to the
        // public IIS login landing page.
        response.sendRedirect("/login.html");
    }
}
```

### Why use `/login.html`?

```
response.sendRedirect("/login.html");
```

This refers to the public website root.

It does not hard-code:

- Hostname

- Port

- HTTP or HTTPS scheme

Your existing IIS reverse proxy will forward the request to the legacy application's login page.

## Step 3 — Register the new entry point in `security-context.xml`

Add the following bean:

```
<!--
    Redirect unauthenticated users to the
    custom SAML login landing page.
-->
<bean id="samlLoginEntryPoint"
      class="com.example.security.SamlLoginEntryPoint"/>
```

Replace `com.example.security` with your actual Java package name.

### Before

```
<security:http
    use-expressions="true"
    entry-point-ref="forbiddenEntryPoint"
    create-session="stateless">
```

### After

```
<security:http
    use-expressions="true"
    entry-point-ref="samlLoginEntryPoint"
    create-session="stateless">
```

### Complete updated Spring Security configuration

```
<!-- Custom authentication entry point -->
<bean id="samlLoginEntryPoint"
      class="com.example.security.SamlLoginEntryPoint"/>

<security:http
    use-expressions="true"
    entry-point-ref="samlLoginEntryPoint"
    create-session="stateless">

    <!-- Public login landing page -->
    <security:intercept-url
        pattern="/login.html"
        access="permitAll"/>

    <!-- Public access-denied page -->
    <security:intercept-url
        pattern="/access-denied"
        access="permitAll"/>

    <!-- Administrator-only resources -->
    <security:intercept-url
        pattern="/admin/**"
        access="hasRole('ADMIN')"/>

    <security:intercept-url
        pattern="/admin"
        access="hasRole('ADMIN')"/>

    <!-- All other resources require authentication -->
    <security:intercept-url
        pattern="/**"
        access="isAuthenticated()"/>

    <!-- Shibboleth pre-authentication filter -->
    <security:custom-filter
        ref="shibbolethHeaderFilter"
        position="PRE_AUTH_FILTER"/>

    <!-- Handle authenticated users without permission -->
    <security:access-denied-handler
        error-page="/access-denied"/>

</security:http>
```

Notice that the application root remains protected by Spring Security.

Do not add the following rule:

```
<security:intercept-url
    pattern="/"
    access="permitAll"/>
```

Spring Security needs to detect that the user is unauthenticated so that it can invoke `SamlLoginEntryPoint`.

## Step 4 — Verify your existing pre-authentication filter

Your existing filter should remain unchanged:

```
<bean id="shibbolethHeaderFilter"
      class="org.springframework.security.web.authentication.preauth.RequestHeaderAuthenticationFilter">

    <property name="principalRequestHeader"
              value="uid"/>

    <property name="exceptionIfHeaderMissing"
              value="false"/>

    <property name="authenticationManager"
              ref="authenticationManager"/>

</bean>
```

The important property is:

```
<property name="exceptionIfHeaderMissing"
          value="false"/>
```

This allows Spring Security to continue processing an anonymous request when the Shibboleth `uid` header is absent.

## Step 5 — Keep your existing `login.html`

Your login page's JavaScript does not need to change.

```
<script>

    // Retrieve the public IIS website origin.
    const baseUrl = window.location.origin;

    // Return to the application root after authentication.
    const targetUrl = baseUrl + "/";

    // Generate the Shibboleth login URL.
    const loginUrl =
        "/Shibboleth.sso/Login?target=" +
        encodeURIComponent(targetUrl);

    document.getElementById("ssoLogin").href = loginUrl;

</script>
```

After successful SAML authentication, the user returns to:

```
http://localhost:8089/
```

This time, the Shibboleth session exists, so Spring Security should authenticate the user and allow access to the existing home page.

## Step 6 — Understand how the two scenarios work

Before authentication

Request `/`

Shibboleth

No sessionAllow request

Spring Security

No uid headerNot authenticated

SamlLoginEntryPoint

HTTP redirect

login.html

After authentication

Request `/`

Shibboleth

Session existsSupply uid header

Spring Security

Read uid headerAuthenticate user

Spring MVC

Existing controller

Home page

## Step 7 — Do other configuration files need to change?

| File                       | Action                                |
| -------------------------- | ------------------------------------- |
| `shibboleth2.xml`          | Modify — allow lazy session at root   |
| `SamlLoginEntryPoint.java` | Create                                |
| `security-context.xml`     | Modify — register new entry point     |
| `login.html`               | No change                             |
| `web.xml`                  | No change                             |
| `dispatcher-servlet.xml`   | No change if login.html already works |
| IIS `web.config`           | Normally no change                    |
| Keycloak                   | No change                             |
| Existing home controller   | No change                             |

You do not need to add a welcome-file configuration such as:

```
<welcome-file-list>
    <welcome-file>login.html</welcome-file>
</welcome-file-list>
```

Doing so could interfere with your existing application home page after authentication.

## Step 8 — Restart and test

Validate the Shibboleth configuration, restart the Shibboleth service, recycle the IIS application pool if necessary, and rebuild and redeploy your legacy Spring application.

Testing checklist

0/12

Validate shibboleth2.xml

Restart Shibboleth service

Rebuild and redeploy the legacy Spring application

Open a new incognito browser window

Visit http://localhost:8089/

Verify redirection to /login.html

Click Sign in with SSO

Authenticate through Keycloak

Verify redirection to the application root

Verify the existing home page is displayed

Refresh the root URL and verify no additional login is required

Verify administrator authorization remains enforced

## Important configuration considerations

There are three things to verify in your particular environment:

- Shibboleth path matching: IIS URL Rewrite may affect which path Shibboleth evaluates. If the root still redirects directly to Keycloak, check the Shibboleth native logs to determine whether it is evaluating `/` or `/LegacySpringApp/`.

- Authentication headers: Because your application trusts the `uid` header, ensure client-supplied identity headers cannot bypass authentication, especially now that the root permits lazy sessions.

- Entry point scope: Replacing `forbiddenEntryPoint` affects unauthenticated requests throughout this Spring Security filter chain, not just the root URL. Authenticated users without sufficient permissions will still be handled by your access-denied handler.

I have chosen this approach to preserve your existing home controller, keep Spring Security responsible for application authorization, and avoid hard-coded hostnames and ports. The exact Shibboleth path matching and redirect behavior still need to be verified in your running IIS environment.



-----

***AuthenticationEntryPoint***

## 1. What is `AuthenticationEntryPoint`?

`AuthenticationEntryPoint` is an interface provided by Spring Security.

```
org.springframework.security.web.AuthenticationEntryPoint
```

Its primary responsibility is to determine how Spring Security should respond when an unauthenticated user attempts to access a protected resource.

For example, it can:

- Redirect the user to a login page.

- Initiate an authentication process.

- Return HTTP 401 Unauthorized.

- Return HTTP 403 Forbidden.

- Return a customized authentication error response.

It does not authenticate the user itself. It determines what should happen when authentication is required.

## 2. Where does it fit in Spring Security?

Incoming HTTP request

GET /admin

Spring Security Filter Chain

Authentication Filter

Identify the current userIn your application: read the uid header

Authorization Check

Is the user allowed to access this resource?

Not authenticated

AuthenticationEntryPoint

Redirect to login or return an error

Insufficient permissions

AccessDeniedHandler

HTTP 403 or access-denied page

Access granted

Spring MVC Controller

Display requested page

The important distinction is between authentication and authorization.

| Situation                                     | Component responsible    |
| --------------------------------------------- | ------------------------ |
| Who is this user?                             | AuthenticationFilter     |
| Are the user's credentials or identity valid? | AuthenticationManager    |
| Can this user access the resource?            | Authorization mechanism  |
| User needs to authenticate                    | AuthenticationEntryPoint |
| Authenticated user lacks permission           | AccessDeniedHandler      |

## 3. The `AuthenticationEntryPoint` interface

The interface is very simple. It contains one method:

```
public interface AuthenticationEntryPoint {

    void commence(
        HttpServletRequest request,
        HttpServletResponse response,
        AuthenticationException authException
    ) throws IOException, ServletException;

}
```

### Method parameters

| Parameter       | Purpose                                                         |
| --------------- | --------------------------------------------------------------- |
| `request`       | The original HTTP request from the browser                      |
| `response`      | Allows you to construct the HTTP response                       |
| `authException` | Contains information about the authentication-related exception |
| `commence()`    | Begins the authentication-related response                      |

Spring Security invokes `commence()` when it determines that authentication is required.

You can implement this method differently depending on your application's authentication requirements.

## 4. Common implementations provided by Spring Security

Spring Security already provides several implementations of this interface.

| Implementation                       | Behavior                                                 |
| ------------------------------------ | -------------------------------------------------------- |
| `LoginUrlAuthenticationEntryPoint`   | Redirects users to a login page                          |
| `Http403ForbiddenEntryPoint`         | Returns HTTP 403                                         |
| `BasicAuthenticationEntryPoint`      | Returns HTTP 401 and initiates HTTP Basic authentication |
| `HttpStatusEntryPoint`               | Returns a configured HTTP status                         |
| `DelegatingAuthenticationEntryPoint` | Selects an entry point based on request-matching rules   |

Different implementations of the same interface

## 5. Your current implementation

Your legacy Spring application currently uses:

```
<bean id="forbiddenEntryPoint"
      class="org.springframework.security.web.authentication.Http403ForbiddenEntryPoint"/>
```

And:

```
<security:http
    use-expressions="true"
    entry-point-ref="forbiddenEntryPoint"
    create-session="stateless">

    ...

</security:http>
```

The following property tells Spring Security which implementation to use:

```
entry-point-ref="forbiddenEntryPoint"
```

Conceptually, `Http403ForbiddenEntryPoint` does something like this:

```
@Override
public void commence(
        HttpServletRequest request,
        HttpServletResponse response,
        AuthenticationException authException)
        throws IOException {

    response.sendError(
        HttpServletResponse.SC_FORBIDDEN,
        "Access Denied"
    );
}
```

Therefore, if an unauthenticated request reaches Spring Security and requires authentication, the application returns HTTP 403.

## 6. Your custom `SamlLoginEntryPoint`

Instead of returning HTTP 403, we want to redirect the browser to your custom login page.

```
public class SamlLoginEntryPoint
        implements AuthenticationEntryPoint {

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException)
            throws IOException, ServletException {

        response.sendRedirect("/login.html");
    }
}
```

Compare the two implementations:

Existing implementation

Http403ForbiddenEntryPoint

Anonymous request

# 403

Forbidden

Custom implementation

SamlLoginEntryPoint

Anonymous request

# 302

Redirect to /login.html

The authentication mechanism remains unchanged. Only the response to an unauthenticated request changes.

## 7. Who calls `AuthenticationEntryPoint`?

Another important Spring Security component is:

```
org.springframework.security.web.access.ExceptionTranslationFilter
```

This filter translates authentication and access-denied exceptions into appropriate HTTP responses.

Authorization mechanism

AuthenticationException or AccessDeniedException

ExceptionTranslationFilter

Determine the appropriate response

Authentication required

AuthenticationEntryPoint

commence()

Authenticated but denied

AccessDeniedHandler

handle()

The simplified internal logic is approximately:

```
if (exception instanceof AuthenticationException) {

    authenticationEntryPoint.commence(
        request,
        response,
        authenticationException
    );

} else if (exception instanceof AccessDeniedException) {

    if (userIsAnonymousOrRememberMe) {

        authenticationEntryPoint.commence(
            request,
            response,
            insufficientAuthenticationException
        );

    } else {

        accessDeniedHandler.handle(
            request,
            response,
            accessDeniedException
        );
    }
}
```

This is simplified pseudocode, not the actual Spring Security source code.

## 8. Do you actually need to create a custom Java class?

Not necessarily. Spring Security already provides `LoginUrlAuthenticationEntryPoint`.

For your current requirement, you can try configuring the built-in implementation directly in `security-context.xml`:

```
<bean id="samlLoginEntryPoint"
      class="org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint">

    <constructor-arg value="/login.html"/>

</bean>
```

Then reference it:

```
<security:http
    use-expressions="true"
    entry-point-ref="samlLoginEntryPoint"
    create-session="stateless">

    ...

</security:http>
```

However, there is an important difference in your IIS reverse proxy architecture.

Your internal application context path is:

```
/LegacySpringApp
```

The built-in entry point normally includes the servlet context path when constructing the redirect, potentially producing:

```
http://localhost:8089/LegacySpringApp/login.html
```

Depending on your proxy and forwarded-header configuration, it could also construct a URL using the backend server's address.

Your custom implementation gives you more explicit control over the public redirect path, although servlet-container redirect handling must still be considered.

| Feature                             | Built-in entry point              | Custom entry point |
| ----------------------------------- | --------------------------------- | ------------------ |
| Additional Java class               | No                                | Yes                |
| Redirect to login page              | Yes                               | Yes                |
| Context path handling               | Automatic                         | Customizable       |
| Reverse proxy control               | Configuration dependent           | More flexible      |
| Custom logging                      | Limited                           | Yes                |
| Different behavior for API requests | Requires additional configuration | Customizable       |

## 9. How it works in your SAML architecture

### Simulate an incoming request

Unauthenticated user visits /

Authenticated user visits /

Regular user visits /admin

Unauthenticated user visits /login.html

Shibboleth

No session; lazy session allows request

RequestHeaderAuthenticationFilter

No uid header

Authorization check

Authentication required

ExceptionTranslationFilter

Invoke AuthenticationEntryPoint

SamlLoginEntryPoint

302 redirect to /login.html

## 10. Summary

Think of `AuthenticationEntryPoint` as the starting point for responding to a user who needs to authenticate.

In your application:

```
AuthenticationEntryPoint
    → Redirect user to login.html

login.html
    → Initiate Shibboleth SAML login

Keycloak
    → Authenticate the user

Shibboleth
    → Validate SAML response and establish session

RequestHeaderAuthenticationFilter
    → Authenticate the user inside Spring Security

Spring Security
    → Enforce application permissions
```

The `AuthenticationEntryPoint` does not process SAML assertions, validate passwords, create Shibboleth sessions, or load user roles.

For your legacy Spring application, I would retain the custom `SamlLoginEntryPoint` because you have IIS acting as a reverse proxy and the public URL differs from the internal application context path. The actual redirect URL should be verified in your environment.
