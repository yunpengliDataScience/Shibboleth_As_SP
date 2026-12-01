Yes. You can put the login landing page inside your Legacy Spring Boot application. You do not have to host it directly in IIS.

For your current architecture, I would recommend keeping the landing page inside Spring Boot if it is specific to the legacy application.

## 1. IIS vs. Spring Boot

| Feature                                | IIS-hosted page                       | Spring Boot-hosted page      |
| -------------------------------------- | ------------------------------------- | ---------------------------- |
| File location                          | IIS physical directory                | Spring Boot resources        |
| Static HTML                            | Yes                                   | Yes                          |
| Dynamic content                        | Limited without additional components | Yes                          |
| Thymeleaf integration                  | No                                    | Yes                          |
| Application-specific branding          | Yes                                   | Yes                          |
| Requires Spring Boot to be running     | No                                    | Yes                          |
| Requires Spring Security configuration | No                                    | Yes                          |
| Requires Shibboleth configuration      | Yes                                   | Yes                          |
| Requires additional URL rewrite rule   | Yes                                   | No, with your existing rules |

If you eventually want to build a common login landing page for multiple legacy applications, IIS may be a better location. If each application has its own login page, Spring Boot is a natural choice.

## 2. Recommended architecture

Browser

[http://localhost:8089/login.html](http://localhost:8089/login.html?utm_source=chatgpt.com)

IIS + Shibboleth SP

Allow unauthenticated access to login.htmlARR forwards request to Spring Boot

Spring Boot — Custom landing page

# Legacy Spring Application

Welcome to the enterprise application portal.

Sign in with SSO

Secure enterprise authentication

User clicks Sign in

Shibboleth Login Handler

/Shibboleth.sso/Login

Keycloak

Authenticate user and return SAML response

Authenticated Legacy Spring App

Shibboleth session establishedSpring Security receives uid header

## 3. Step 1 — Create the landing page in Spring Boot

The simplest approach is to create a static HTML page.

LegacySpringApp

src

main

java

resources

static

login.html New file

templates

application.properties

security-context.xml

Create:

```
src/main/resources/static/login.html
```

Spring Boot can serve this file automatically without a Java controller, assuming its default static resource handling is enabled.

### login.html

```
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Legacy Spring Application Login</title>
</head>

<body>

    <h1>Legacy Spring Application</h1>

    <p>Please sign in to access the application.</p>

    <!--
        Initiate SAML authentication through
        the Shibboleth Service Provider.
    -->
    <a href="/Shibboleth.sso/Login?target=http%3A%2F%2Flocalhost%3A8089%2F">
        Sign in with SSO
    </a>

</body>
</html>
```

Notice that the link points to `/Shibboleth.sso/Login`, not directly to Keycloak.

Shibboleth is responsible for generating the SAML authentication request.

## 4. Step 2 — Modify Spring Security

Your existing `security-context.xml` requires authentication for application requests.

You need to make an exception for `login.html`.

```
<security:http use-expressions="true"
               entry-point-ref="forbiddenEntryPoint"
               create-session="stateless">

    <!-- Allow unauthenticated access to the landing page -->
    <security:intercept-url
        pattern="/login.html"
        access="permitAll"/>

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

    <security:custom-filter
        ref="shibbolethHeaderFilter"
        position="PRE_AUTH_FILTER"/>

    <security:access-denied-handler
        error-page="/access-denied"/>

</security:http>
```

The order is important. The `/login.html` exception must appear before `/**`.

Also, you do not need to include `/LegacySpringApp` in the Spring Security pattern because Spring Security matches paths relative to the application's context path.

## 5. Step 3 — Modify Shibboleth RequestMapper

Even if Spring Security allows anonymous access, Shibboleth currently requires a session for the entire IIS website.

Therefore, you must also make an exception in `shibboleth2.xml`.

```
<RequestMapper type="Native">
    <RequestMap>

        <!-- Existing Shibboleth demo website -->
        <Host name="localhost"
              scheme="http"
              port="8088"
              authType="shibboleth"
              requireSession="true"/>

        <!-- Legacy Spring Boot application -->
        <Host name="localhost"
              scheme="http"
              port="8089"
              authType="shibboleth"
              requireSession="true">

            <!--
                Allow unauthenticated users to access
                the custom login landing page.
            -->
            <Path name="login.html"
                  requireSession="false"/>

        </Host>

    </RequestMap>
</RequestMapper>
```

This creates the following authentication policy:

| External URL path       | Shibboleth session required? |
| ----------------------- | ---------------------------- |
| `/login.html`           | No                           |
| `/`                     | Yes                          |
| `/user`                 | Yes                          |
| `/admin`                | Yes                          |
| `/LegacySpringApp/user` | Yes                          |

If your login page uses separate CSS, JavaScript or image files, you will also need to allow unauthenticated access to those specific resources in both security layers.

## 6. Step 4 — Do you need to modify IIS web.config?

No. Your existing two rewrite rules already support this approach.

Incoming browser request

[http://localhost:8089/login.html](http://localhost:8089/%EE%80%80DIL0%EE%80%81?utm_source=chatgpt.com)

Rule 1 does not match

Rule 2 matches

[http://127.0.0.1:9093/LegacySpringApp/login.html](http://127.0.0.1:9093/%EE%80%80DIL0%EE%80%81%EE%80%80DIL1%EE%80%81?utm_source=chatgpt.com)

Spring Boot static resource

src/main/resources/static/login.html

When the user clicks the SSO button, the request goes to `/Shibboleth.sso/Login`, which your existing rewrite condition excludes from reverse proxying.

## 7. Step 5 — Test the landing page

Restart Spring Boot, reload the Shibboleth configuration as needed, and open a new private browser window.

Visit:

**[http://localhost:8089/login.html**](http://localhost:8089/login.html**?utm_source=chatgpt.com)

You should see your landing page without being redirected to Keycloak.

Click Sign in with SSO. Shibboleth should then initiate the normal SAML authentication process.

## 8. What if you want the root URL to display the landing page?

Currently:

| URL                                | Behavior                                   |
| ---------------------------------- | ------------------------------------------ |
| `http://localhost:8089/login.html` | Display custom landing page                |
| `http://localhost:8089/`           | Automatically initiate SAML authentication |

Eventually, you may want the following behavior:

- Unauthenticated user visits `/` → display your landing page.

- User clicks Sign in → initiate SAML authentication.

- Authenticated user visits `/` → display the application.

That requires additional configuration because Shibboleth currently intercepts the root request before Spring Boot can make that decision.

I recommend getting `/login.html` working first before implementing that behavior.

## 9. Summary of required changes

login.html

Create the static landing page

Change

security-context.xml

Permit anonymous access to login.html

Change

shibboleth2.xml

Do not require a session for login.html

Change

web.config

Existing rewrite rules are sufficient

Unchanged

Keycloak

Keep existing SAML configuration

Unchanged

attribute-map.xml

Keep existing attribute mapping

Unchanged

Java controller

Not required for a static HTML page

Unchanged

I chose a static HTML page rather than Thymeleaf for this first implementation to minimize changes to your existing application. This configuration is based on your current architecture, but has not been tested against your running IIS and Spring Boot instances.
