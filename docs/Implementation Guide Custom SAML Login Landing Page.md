# Implementation Guide: Custom SAML Login Landing Page

This guide explains how to implement a customized login landing page inside your Legacy Spring Boot application, while continuing to use IIS, Shibboleth SP, and Keycloak for SAML authentication.

The implementation does not require modifying Keycloak's login page or changing your existing SAML Entity ID.

## 1. Architecture and implementation goal

Your current environment:

| Component                       | Configuration                           |
| ------------------------------- | --------------------------------------- |
| IIS website                     | LegacySpringApp                         |
| IIS Site ID                     | `4`                                     |
| Public application URL          | `http://localhost:8089/`                |
| Spring Boot server              | `http://127.0.0.1:9093`                 |
| Spring Boot context path        | `/LegacySpringApp`                      |
| Service Provider                | Shibboleth SP                           |
| Identity Provider               | Keycloak                                |
| Authentication protocol         | SAML 2.0                                |
| Spring Security authentication  | Header-based pre-authentication (`uid`) |
| Custom login page               | `/login.html`                           |
| Post-authentication destination | `/`                                     |

### Expected authentication flow

User's browser

[http://localhost:8089/login.html](http://localhost:8089/login.html?utm_source=chatgpt.com)

IIS + Shibboleth SP

Allow anonymous access to login.htmlReverse proxy to Spring Boot

ENTERPRISE PORTAL

# Legacy Spring Application

Welcome! Please sign in using your organizational account.

Sign in with SSO →

Powered by Shibboleth & SAML 2.0

Custom landing page hosted by Spring Boot

User clicks Sign in with SSO

Shibboleth Login Handler

/Shibboleth.sso/Login?target=...

SAML AuthnRequest

Keycloak

Authenticate username and password

SAML Response

Shibboleth ACS

/Shibboleth.sso/SAML2/POSTValidate assertion and establish session

Redirect to target URL

Authenticated Spring Boot application

[http://localhost:8089/](http://localhost:8089/?utm_source=chatgpt.com)

Spring Security authenticates the uid headerApplication controller displays the home page

## Step 1 — Create the login landing page

### File location

Create `login.html` under your Spring Boot project's static resources directory.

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

pom.xml

Spring Boot automatically serves static HTML files from `src/main/resources/static/` when its default static resource handling is enabled.

You do not need to create a Java controller for this page.

### Complete login.html

```
<!DOCTYPE html>
<html lang="en">

<head>

    <meta charset="UTF-8">

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0">

    <title>Legacy Spring Application | Login</title>

    <style>

        /* Global page settings */
        * {
            box-sizing: border-box;
        }

        body {
            margin: 0;
            min-height: 100vh;
            font-family: "Segoe UI", Arial, sans-serif;

            background: linear-gradient(
                135deg,
                #0f172a,
                #1e3a5f,
                #2563a0
            );

            display: flex;
            flex-direction: column;
            justify-content: center;
            align-items: center;
            padding: 24px;
        }

        /* Main login card */
        .login-card {
            background-color: white;
            width: 100%;
            max-width: 400px;
            padding: 40px 32px;
            border-radius: 16px;
            box-shadow: 0 20px 60px rgba(0, 0, 0, 0.2);
            text-align: center;
        }

        /* Security icon */
        .logo {
            width: 72px;
            height: 72px;
            margin: 0 auto 24px;
            background-color: #eaf1fb;
            border-radius: 18px;
            display: flex;
            justify-content: center;
            align-items: center;
        }

        .portal-label {
            font-size: 11px;
            font-weight: 600;
            letter-spacing: 2px;
            color: #64748b;
        }

        h1 {
            font-size: 26px;
            line-height: 1.3;
            color: #172b49;
            margin: 12px 0;
        }

        .description {
            font-size: 15px;
            line-height: 1.6;
            color: #64748b;
            margin: 16px 0 30px;
        }

        /* SSO login button */
        .login-button {
            display: block;
            width: 100%;
            padding: 15px 20px;
            background-color: #1e40af;
            color: white;
            border-radius: 8px;
            text-decoration: none;
            font-size: 16px;
            font-weight: 600;
            transition: background-color 0.2s,
                        transform 0.2s,
                        box-shadow 0.2s;
        }

        .login-button:hover {
            background-color: #1e3a8a;
            transform: translateY(-2px);
            box-shadow: 0 6px 16px rgba(30, 64, 175, 0.25);
        }

        .login-button:focus-visible {
            outline: 3px solid #60a5fa;
            outline-offset: 4px;
        }

        .login-button:active {
            transform: translateY(0);
        }

        .security-info {
            margin-top: 30px;
            padding-top: 20px;
            border-top: 1px solid #e2e8f0;
            font-size: 13px;
            color: #64748b;
        }

        .technology {
            font-size: 11px;
        }

        .footer {
            margin-top: 24px;
            color: #cbd5e1;
            font-size: 12px;
            text-align: center;
        }

        /* Responsive mobile layout */
        @media (max-width: 480px) {
            .login-card {
                padding: 32px 24px;
            }

            h1 {
                font-size: 23px;
            }
        }

    </style>

</head>

<body>

    <main class="login-card">

        <!-- Security shield icon -->
        <div class="logo">

            <svg width="38"
                 height="38"
                 viewBox="0 0 24 24"
                 fill="none"
                 stroke="#1e40af"
                 stroke-width="1.7"
                 stroke-linecap="round"
                 stroke-linejoin="round"
                 aria-hidden="true">

                <path d="M12 22s8-4 8-11V5l-8-3-8 3v6c0 7 8 11 8 11z"/>
                <path d="m9 12 2 2 4-4"/>

            </svg>

        </div>

        <div class="portal-label">
            ENTERPRISE PORTAL
        </div>

        <h1>Legacy Spring Application</h1>

        <p class="description">
            Welcome! Please sign in using your
            organizational account to continue.
        </p>

        <!-- Initiate Shibboleth SAML authentication -->
        <a id="ssoLogin"
           class="login-button"
           href="/Shibboleth.sso/Login">

            Sign in with SSO   →

        </a>

        <div class="security-info">

            <p>Secure Single Sign-On</p>

            <p class="technology">
                Powered by Shibboleth & SAML 2.0
            </p>

        </div>

    </main>

    <footer class="footer">
        Legacy Spring Application | Enterprise Services
    </footer>

    <script>

        /*
         * Retrieve the public IIS website origin.
         *
         * Example:
         * http://localhost:8089
         *
         * No hard-coded hostname or port is required.
         */
        const baseUrl = window.location.origin;

        /*
         * Specify the destination after successful
         * SAML authentication.
         *
         * "/" represents the public application root.
         */
        const targetUrl = baseUrl + "/";

        /*
         * Generate the Shibboleth login handler URL.
         *
         * Encode the target URL so that it can safely
         * be passed as a query parameter.
         */
        const loginUrl =
            "/Shibboleth.sso/Login?target=" +
            encodeURIComponent(targetUrl);

        /*
         * Assign the generated URL to the login button.
         */
        document.getElementById("ssoLogin").href = loginUrl;

    </script>

</body>

</html>
```

All CSS, JavaScript, and graphics are embedded in the HTML file. This avoids having to configure additional anonymous-access exceptions for external CSS, JavaScript, or image files.

### How the SSO button works

### Login URL generator

Public IIS website origin

Post-authentication destination

//user/home/dashboard

Generated target URL

http://localhost:8089/

Generated SSO login URL

http://localhost:8089/Shibboleth.sso/Login?target=http%3A%2F%2Flocalhost%3A8089%2F

Copy URL

The hostname, port, and scheme are retrieved dynamically from the browser.

## Step 2 — Modify Spring Security configuration

### File: `security-context.xml`

Your existing Spring Security configuration requires authentication for almost all requests:

```
<security:intercept-url
    pattern="/**"
    access="isAuthenticated()"/>
```

However, users must be able to access `login.html` before authentication.

Add the following exception:

```
<!--
    Allow unauthenticated users to access the
    custom SAML login landing page.
-->
<security:intercept-url
    pattern="/login.html"
    access="permitAll"/>
```

### Updated security:http configuration

```
<security:http
    use-expressions="true"
    entry-point-ref="forbiddenEntryPoint"
    create-session="stateless">

    <!--
        Allow anonymous access to the custom
        login landing page.
    -->
    <security:intercept-url
        pattern="/login.html"
        access="permitAll"/>

    <!-- Allow access to the access-denied page -->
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

    <!--
        All other application resources
        require authentication.
    -->
    <security:intercept-url
        pattern="/**"
        access="isAuthenticated()"/>

    <!--
        Authenticate users using the uid header
        supplied by the Shibboleth Service Provider.
    -->
    <security:custom-filter
        ref="shibbolethHeaderFilter"
        position="PRE_AUTH_FILTER"/>

    <security:access-denied-handler
        error-page="/access-denied"/>

</security:http>
```

### Verify the pre-authentication filter

Your existing filter should have the following property:

```
<bean id="shibbolethHeaderFilter"
      class="org.springframework.security.web.authentication.preauth.RequestHeaderAuthenticationFilter">

    <!-- Read the authenticated username from the uid header -->
    <property name="principalRequestHeader"
              value="uid"/>

    <!--
        Do not throw an exception when the uid header
        is missing.

        Anonymous users must be able to access login.html.
    -->
    <property name="exceptionIfHeaderMissing"
              value="false"/>

    <property name="authenticationManager"
              ref="authenticationManager"/>

</bean>
```

There are two important requirements:

- The `/login.html` rule must appear before the `/**` rule.

- `exceptionIfHeaderMissing` must be `false` for this shared filter chain to accommodate anonymous requests.

You do not need to add `/LegacySpringApp` to the Spring Security pattern because Spring Security matches the path relative to the application's context path.

## Step 3 — Modify Shibboleth configuration

### File: `shibboleth2.xml`

Spring Security is not the only security layer. Your Shibboleth SP also requires authentication before allowing users to access the website.

Currently, you have a host-level configuration similar to:

```
<Host name="localhost"
      scheme="http"
      port="8089"
      authType="shibboleth"
      requireSession="true"/>
```

This requires a Shibboleth session for every application path.

You need to create an exception for the custom login landing page.

### Updated RequestMapper

```
<RequestMapper type="Native">

    <RequestMap>

        <!--
            Existing IIS website: ShibbolethDemo
            All application requests require authentication.
        -->
        <Host
            name="localhost"
            scheme="http"
            port="8088"
            authType="shibboleth"
            requireSession="true"/>

        <!--
            IIS website: LegacySpringApp
            Require authentication by default.
        -->
        <Host
            name="localhost"
            scheme="http"
            port="8089"
            authType="shibboleth"
            requireSession="true">

            <!--
                Allow unauthenticated users to access
                the custom login landing page.

                Override the inherited requireSession=true
                setting for this path.
            -->
            <Path
                name="login.html"
                requireSession="false"/>

        </Host>

    </RequestMap>

</RequestMapper>
```

### Verify IIS site mappings

Also verify that your existing `<ISAPI>` configuration contains the correct IIS Site IDs and ports.

```
<InProcess>

    <ISAPI
        normalizeRequest="true"
        safeHeaderNames="true"
        useVariables="true"
        useHeaders="true">

        <!-- Existing ShibbolethDemo website -->
        <Site
            id="2"
            name="localhost"
            scheme="http"
            port="8088"/>

        <!-- LegacySpringApp website -->
        <Site
            id="4"
            name="localhost"
            scheme="http"
            port="8089"/>

    </ISAPI>

</InProcess>
```

Preserve any other existing site mappings in your configuration.

### Why both security configurations must be modified

Anonymous request

/login.html

Security Layer 1 — Shibboleth

requireSession="false"

Allow request without a SAML session

IIS ARR Reverse Proxy

Forward request to Spring Boot

Security Layer 2 — Spring Security

access="permitAll"

Allow request without Spring authentication

Display login.html

If either security layer blocks the request, the login landing page will not be displayed.

## Step 4 — Verify IIS URL Rewrite configuration

### File: `web.config`

Your existing two-rule reverse proxy configuration already supports a Spring Boot-hosted login page.

You do not need to create a special rewrite rule for `login.html`.

For completeness, here is the recommended configuration with explanatory comments.

```
<?xml version="1.0" encoding="UTF-8"?>

<configuration>

    <system.webServer>

        <rewrite>

            <rules>

                <!--
                    Rule 1:

                    If the request URL already starts with
                    the application context path
                    (LegacySpringApp), preserve the entire
                    request path.

                    This prevents duplicating the context path.
                -->
                <rule name="LegacySpringApp Existing Context"
                      stopProcessing="true">

                    <match
                        url="^LegacySpringApp(?:/.*)?$"
                        ignoreCase="true"/>

                    <!--
                        {R:0} represents the entire URL path
                        matched by the regular expression.
                    -->
                    <action
                        type="Rewrite"
                        url="http://127.0.0.1:9093/{R:0}"
                        appendQueryString="true"/>

                </rule>

                <!--
                    Rule 2:

                    If the request URL does not start with
                    the application context path, prepend
                    LegacySpringApp to the original request path.

                    Preserve the original path and query string.

                    Exclude Shibboleth handler requests.
                -->
                <rule name="Spring Boot Reverse Proxy"
                      stopProcessing="true">

                    <!-- Capture the original request path -->
                    <match url="^(.*)$"/>

                    <conditions>

                        <!--
                            Do not forward Shibboleth handler
                            requests to Spring Boot.

                            Shibboleth must process these
                            requests directly.
                        -->
                        <add
                            input="{URL}"
                            pattern="^/Shibboleth\.sso(?:/|$)"
                            negate="true"/>

                    </conditions>

                    <!--
                        {R:1} represents the original request
                        path captured by the first capturing
                        group (.*).
                    -->
                    <action
                        type="Rewrite"
                        url="http://127.0.0.1:9093/LegacySpringApp/{R:1}"
                        appendQueryString="true"/>

                </rule>

            </rules>

        </rewrite>

    </system.webServer>

</configuration>
```

### How IIS handles the login page

| Incoming IIS request         | Destination                               |
| ---------------------------- | ----------------------------------------- |
| `/login.html`                | Spring Boot `/LegacySpringApp/login.html` |
| `/user`                      | Spring Boot `/LegacySpringApp/user`       |
| `/LegacySpringApp/user`      | Spring Boot `/LegacySpringApp/user`       |
| `/`                          | Spring Boot `/LegacySpringApp/`           |
| `/Shibboleth.sso/Login`      | Shibboleth SP                             |
| `/Shibboleth.sso/SAML2/POST` | Shibboleth SP                             |
| `/Shibboleth.sso/Session`    | Shibboleth SP                             |

The most important requirement is that `/Shibboleth.sso` requests must not be forwarded to Spring Boot.

## Step 5 — Verify Spring Boot application properties

### File: `application.properties`

Your existing configuration should contain:

```
# Internal Spring Boot server port
server.port=9093

# Spring Boot application context path
server.servlet.context-path=/LegacySpringApp
```

I also recommend adding the following if IIS and Spring Boot run on the same machine and no other systems need direct access:

```
# Only accept connections from the local machine
server.address=127.0.0.1
```

This restricts direct network access to the Spring Boot server.

It is particularly important because your application trusts authentication information supplied through the `uid` HTTP header.

Loopback binding alone is not complete protection against header spoofing. You must also ensure that untrusted client-supplied identity headers are cleared or rejected at the trusted proxy boundary and that only trusted processes can access the backend.

## Step 6 — Verify Keycloak configuration

You do not need to create a new Keycloak client or modify the Keycloak login theme for this implementation.

Navigate to:

```
Keycloak Admin Console
    → MySecurityRealm
        → Clients
            → Your existing SAML client
                → Settings
```

Verify the following settings:

| Setting              | Expected value                                    |
| -------------------- | ------------------------------------------------- |
| Client protocol      | SAML                                              |
| Client ID            | Matches Shibboleth's `entityID`                   |
| Client Name          | Your preferred display name                       |
| Valid redirect URI 1 | `http://localhost:8088/Shibboleth.sso/SAML2/POST` |
| Valid redirect URI 2 | `http://localhost:8089/Shibboleth.sso/SAML2/POST` |

The login landing page itself does not need to be registered as a SAML ACS URL.

Do not add:

```
http://localhost:8089/login.html
```

as a SAML response destination.

Keycloak sends the SAML response to Shibboleth, not to your custom landing page.

If the existing SAML client has a Master SAML Processing URL or a fine-grained ACS URL configured for port `8088`, verify that it does not cause authentication initiated from port `8089` to return to the wrong website.

## Step 7 — Validate the configuration and restart services

### 7.1 Validate Shibboleth configuration

Open a Windows Command Prompt as Administrator.

Navigate to your Shibboleth installation's executable directory and run:

```
shibd.exe -check
```

Resolve any reported configuration errors before restarting the service. Depending on your installation, you may need to specify the configuration file location.

### 7.2 Restart Shibboleth

Open Windows Services:

```
services.msc
```

Locate the Shibboleth daemon service and restart it.

### 7.3 Restart IIS

You can recycle the LegacySpringApp application pool using IIS Manager.

If necessary, restart IIS from an Administrator Command Prompt:

```
iisreset
```

Note that `iisreset` affects other IIS websites on the same server.

### 7.4 Rebuild and restart Spring Boot

If you are using Maven:

```
mvn clean package
```

Then start your generated application JAR:

```
java -jar target\LegacySpringApp.jar
```

Replace the JAR filename with your actual generated filename.

If you run the application from your IDE, restarting it with the updated resources and configuration may be sufficient.

## Step 8 — Test the implementation

Use a new private or incognito browser window to avoid reusing existing Keycloak or Shibboleth sessions.

### Test 1 — Access the custom login page

Open:

[http://localhost:8089/login.html](http://localhost:8089/login.html?utm_source=chatgpt.com)

Expected result: your custom login landing page is displayed without requiring authentication.

### Test 2 — Click Sign in with SSO

The browser should request a URL similar to:

```
http://localhost:8089/Shibboleth.sso/Login?target=http%3A%2F%2Flocalhost%3A8089%2F
```

Expected result: Shibboleth initiates SAML authentication and redirects the browser to Keycloak.

### Test 3 — Authenticate with Keycloak

Enter your username and password.

Expected result: Keycloak returns the SAML response to:

```
http://localhost:8089/Shibboleth.sso/SAML2/POST
```

Shibboleth validates the response and establishes a session.

### Test 4 — Verify the application landing page

After successful authentication, Shibboleth redirects the browser to:

```
http://localhost:8089/
```

IIS forwards the request to:

```
http://127.0.0.1:9093/LegacySpringApp/
```

Your existing Spring Boot controller determines which page is displayed.

### Test 5 — Verify the Shibboleth session

Visit:

[http://localhost:8089/Shibboleth.sso/Session](http://localhost:8089/Shibboleth.sso/Session?utm_source=chatgpt.com)

Verify that a session exists and that the expected `uid` attribute is present, assuming your Session handler is enabled.

### Test 6 — Verify application authorization

Test your existing `/user` and `/admin` pages to confirm that Spring Security continues to enforce the correct roles.

## Step 9 — Understand the default website behavior

After completing the preceding steps, your application will behave as follows:

| URL                     | Unauthenticated user                | Authenticated user        |
| ----------------------- | ----------------------------------- | ------------------------- |
| `/login.html`           | Custom login page                   | Custom login page         |
| `/`                     | Automatically redirects to Keycloak | Application home page     |
| `/user`                 | Automatically redirects to Keycloak | User page, if authorized  |
| `/admin`                | Automatically redirects to Keycloak | Admin page, if authorized |
| `/Shibboleth.sso/Login` | Initiates SAML login                | Processes login request   |

Important: At this stage, visiting `http://localhost:8089/` does not automatically display your custom login landing page.

This is because your Shibboleth RequestMapper still requires a session at the website root.

### Optional next phase: make the custom login page the default entry point

If you want the following behavior:

You will need additional changes to implement session-aware navigation at the root URL, potentially involving lazy Shibboleth sessions and a Spring Boot controller or authentication entry point.

I recommend implementing and testing the explicit `/login.html` page first. Do not simply disable authentication for the entire website to achieve this behavior.

## Step 10 — Troubleshooting

| Problem                                      | Possible cause                                           | Configuration to check                        |
| -------------------------------------------- | -------------------------------------------------------- | --------------------------------------------- |
| Login page immediately redirects to Keycloak | Shibboleth still requires a session                      | `shibboleth2.xml`                             |
| Login page returns HTTP 403                  | Spring Security blocks anonymous access                  | `security-context.xml`                        |
| Login page returns HTTP 404                  | HTML file missing or incorrect resource location         | Spring Boot static resources                  |
| IIS returns HTTP 502.3                       | Spring Boot is not reachable                             | `application.properties`, `web.config`        |
| SSO button returns HTTP 404                  | Shibboleth handler is not processing the request         | IIS modules, site mappings, rewrite exclusion |
| Keycloak reports invalid redirect URI        | Port 8089 ACS is not permitted                           | Keycloak SAML client                          |
| Authentication returns to port 8088          | Incorrect ACS or SAML processing URL                     | Keycloak and Shibboleth                       |
| Login succeeds but application returns 403   | Missing `uid` header or incorrect user authorization     | Attribute mapping and Spring Security         |
| Repeated authentication redirects            | Shibboleth session cookie or session configuration issue | `shibboleth2.xml`, browser cookies            |
| Duplicate `/LegacySpringApp` context path    | Incorrect reverse proxy rule                             | `web.config`                                  |

For your local HTTP environment, also check whether the Shibboleth session cookie configuration is compatible with HTTP. Production deployments should use HTTPS.

## Final implementation checklist

## Implementation progress

0/22

### Spring Boot

Create src/main/resources/static/login.html

Add permitAll for /login.html in security-context.xml

Verify exceptionIfHeaderMissing=false

Verify backend port 9093 and context path /LegacySpringApp

### Shibboleth

Add requireSession=false for login.html

Verify IIS Site ID 4 maps to port 8089

Validate shibboleth2.xml configuration

Restart Shibboleth service

### IIS and Keycloak

Verify both URL rewrite rules

Verify Shibboleth.sso requests are excluded from reverse proxy

Verify ARR proxy functionality is enabled

Verify Keycloak accepts the port 8089 ACS URL

Verify Shibboleth Entity ID matches Keycloak Client ID

### Testing

Rebuild and restart Spring Boot

Recycle IIS application pool if needed

Open login.html in a private browser window

Click Sign in with SSO

Authenticate with Keycloak

Verify post-login destination

Verify Shibboleth session and uid attribute

Verify user and administrator authorization

Verify backend and authentication-header security

Copy checklist

## Summary of configuration changes

| File or component        | Action                                             |
| ------------------------ | -------------------------------------------------- |
| `login.html`             | Create                                             |
| `security-context.xml`   | Modify — allow anonymous access                    |
| `shibboleth2.xml`        | Modify — allow anonymous access to login page      |
| IIS `web.config`         | Verify existing configuration                      |
| `application.properties` | Verify; optionally restrict backend network access |
| Keycloak SAML client     | Verify existing configuration                      |
| `attribute-map.xml`      | No changes required                                |
| `attribute-policy.xml`   | No changes required                                |
| Java controller          | No changes required for the static login page      |
| `pom.xml`                | No changes required                                |
| SAML Entity ID           | No changes required                                |

The minimum implementation requires changes to only three files:

```
1. login.html
2. security-context.xml
3. shibboleth2.xml
```

This guide assumes your existing SAML authentication and IIS reverse proxy are functioning correctly. I chose a self-contained static HTML implementation, retained your existing SAML architecture, and set the post-authentication destination to the public website root. The configuration has not been executed against your running servers, and automatic redirection from the website root to the custom login page is intentionally reserved for the next implementation phase.
