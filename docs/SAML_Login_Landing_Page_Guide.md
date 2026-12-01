# **Implementation Guide: Custom SAML Login Landing Page**

**Legacy Spring MVC + Spring Security + Shibboleth SP + Keycloak + IIS ARR**

This revised guide incorporates the corrections we discovered during troubleshooting, particularly the use of Shibboleth's **lazy session authentication** (`requireSession="false"`).

The objective is to display your application's custom login landing page when an unauthenticated user visits `http://localhost:8089/`, instead of immediately redirecting to Keycloak.

## **1. Application architecture**

| Component                | Configuration                            |
| ------------------------ | ---------------------------------------- |
| Application              | LegacySpringApp                          |
| Public application URL   | `http://localhost:8089/`                 |
| Internal application URL | `http://127.0.0.1:9093/LegacySpringApp/` |
| IIS website ID           | 4                                        |
| Identity Provider (IdP)  | Keycloak                                 |
| Service Provider (SP)    | Shibboleth Native SP                     |
| Reverse proxy            | IIS URL Rewrite + ARR                    |
| Application security     | Spring Security XML configuration        |
| Authentication mechanism | SAML 2.0 + trusted HTTP header           |
| Identity header          | `uid`                                    |
| User and role management | Application database                     |
| Session enforcement      | Spring Security                          |
| SAML session management  | Shibboleth                               |

### **1.1 Desired authentication workflow**

### **1.2 Files involved**

| File                        | Action                                               |
| --------------------------- | ---------------------------------------------------- |
| `login.html`                | Create                                               |
| `SamlLoginEntryPoint.java`  | Create                                               |
| `security-context.xml`      | Modify                                               |
| `shibboleth2.xml`           | Modify                                               |
| `application.properties`    | Verify and secure                                    |
| IIS `web.config`            | Verify                                               |
| Keycloak SAML client        | Verify existing configuration                        |
| `HomeController.java`       | No change required if existing root controller works |
| `MyUserDetailsService.java` | No change required                                   |

The existing SAML integration, authentication provider, database and role management can be reused.

## **Step 1 — Understand the project structure**

I reopened your uploaded `LegacySpringApp(1).zip` to verify the actual package names, configuration files, controller mappings and login page location.

Your application uses Spring Boot as its runtime launcher, while retaining traditional Spring MVC, XML-based Spring Security, Hibernate and JSP.

The relevant project structure is:

**LegacySpringApp**

pom.xml

web.config

src/main

java/org/dragon/yunpeng/legacy

controller

HomeController.java

security

**SamlLoginEntryPoint.java**

resources

applicationContext.xml

**security-context.xml**

application.properties

webapp

**login.html**

WEB-INF/jsp

home.jsp

user.jsp

admin.jsp

access-denied.jsp

Create

Modify or verify

Existing

The login landing page is hosted inside the Spring application, not inside Keycloak or the IIS physical website directory.

## **Step 2 — Create the custom login landing page**

### **2.1 File location**

Create:

```
src/main/webapp/login.html
```

Do not place it inside `WEB-INF`, because the browser needs to access it directly.

### **2.2 Login page preview**

E N T E R P R I S E　 P O R T A L

# **Legacy Spring Application**

Welcome! Please sign in using your organizational account to continue.

Sign in with SSO　→

Secure Single Sign-On

Powered by Shibboleth & SAML 2.0

Legacy Spring Application | Enterprise Services

Preview of the custom login landing page

### **2.3 Complete source code — login.html**

```
<!DOCTYPE html>
<html lang="en">

<head>

    <meta charset="UTF-8">

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0">

    <title>Legacy Spring Application | Login</title>

    <style>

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

### **2.4 Understand the JavaScript**

The following JavaScript dynamically retrieves the public website's origin:

```
const baseUrl = window.location.origin;
```

For example, when the user accesses:

```
http://localhost:8089/login.html
```

The value of `baseUrl` becomes:

```
http://localhost:8089
```

The following code determines where the user should go after successful authentication:

```
const targetUrl = baseUrl + "/";
```

The Shibboleth login URL is then generated:

```
const loginUrl =
    "/Shibboleth.sso/Login?target=" +
    encodeURIComponent(targetUrl);
```

### **2.5 Interactive URL generator**

Public website origin

Post-authentication destination

targetUrl

http://localhost:8089/

Generated Shibboleth login URL

/Shibboleth.sso/Login?target=http%3A%2F%2Flocalhost%3A8089%2F

Copy generated URL

The advantage is that the login page does not need to change when you move from localhost to a production hostname, assuming the Shibboleth handler remains at `/Shibboleth.sso`.

## **Step 3 — Create the custom AuthenticationEntryPoint**

### **3.1 Purpose**

The `AuthenticationEntryPoint` determines how Spring Security responds when an unauthenticated user requests a protected resource.

Previously, your application used:

```
Http403ForbiddenEntryPoint
```

We replace that behavior with a redirect to the custom login page.

**Before**

Http403ForbiddenEntryPoint

Unauthenticated request

# **403**

Forbidden

**After**

SamlLoginEntryPoint

Unauthenticated request

# **302**

Redirect to login.html

### **3.2 File location**

```
src/main/java/org/dragon/yunpeng/legacy/security/
    SamlLoginEntryPoint.java
```

### **3.3 Complete source code — SamlLoginEntryPoint.java**

```
package org.dragon.yunpeng.legacy.security;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

/**
 * Handles requests from unauthenticated users
 * attempting to access protected resources.
 *
 * This class does not authenticate the user.
 *
 * Instead, it redirects the browser to the custom
 * login landing page, where the user can initiate
 * Shibboleth SAML authentication.
 */
public class SamlLoginEntryPoint
        implements AuthenticationEntryPoint {

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException)
            throws IOException, ServletException {

        // Temporary debugging information.
        System.out.println("SamlLoginEntryPoint invoked");

        System.out.println(
            "Request URI: " + request.getRequestURI());

        System.out.println(
            "Context Path: " + request.getContextPath());

        /*
         * Prevent caching of the authentication redirect.
         */
        response.setHeader("Cache-Control", "no-store");

        /*
         * Return HTTP 302 Found.
         */
        response.setStatus(
            HttpServletResponse.SC_FOUND);

        /*
         * Redirect relative to the public IIS website.
         *
         * Do not include the internal Tomcat context path,
         * hostname, or port.
         */
        response.setHeader("Location", "/login.html");
    }
}
```

### **3.4 Why not use** `response.sendRedirect()`**?**

Your original uploaded implementation uses:

```
response.sendRedirect("/login.html");
```

Although this may work, the servlet container can convert the redirect into an absolute URL.

For a reverse proxy architecture, I prefer:

```
response.setStatus(HttpServletResponse.SC_FOUND);
response.setHeader("Location", "/login.html");
```

This produces an origin-relative redirect:

```
HTTP/1.1 302 Found
Location: /login.html
```

The browser resolves it against the public IIS website:

```
http://localhost:8089/login.html
```

This avoids depending on the backend container to determine the public hostname and port.

### **3.5 Who invokes** `commence()`**?**

Spring Security's `ExceptionTranslationFilter` normally invokes the authentication entry point when authentication is required.

**Authorization check**

Protected resource requested

**ExceptionTranslationFilter**

Unauthenticated

**AuthenticationEntryPoint**  
`commence()`

Redirect to login.html

Authenticated but unauthorized

**AccessDeniedHandler**  
`handle()`

Access-denied page

## **Step 4 — Modify Spring Security configuration**

### **4.1 File location**

```
src/main/resources/security-context.xml
```

There are three essential changes:

| Configuration                 | Change                         |
| ----------------------------- | ------------------------------ |
| AuthenticationEntryPoint bean | Register `SamlLoginEntryPoint` |
| `entry-point-ref`             | Reference the new bean         |
| `/login.html`                 | Allow anonymous access         |

### **4.2 Complete source code — security-context.xml**

The following is a complete replacement for your existing file, preserving the pre-authentication provider, user details service, authentication manager and authorization rules.

```
<?xml version="1.0" encoding="UTF-8"?>

<beans xmlns="http://www.springframework.org/schema/beans"
       xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
       xmlns:security="http://www.springframework.org/schema/security"

       xsi:schemaLocation="
           http://www.springframework.org/schema/beans
           https://www.springframework.org/schema/beans/spring-beans.xsd

           http://www.springframework.org/schema/security
           https://www.springframework.org/schema/security/spring-security.xsd">

    <!--
        STEP 1: USER DETAILS SERVICE WRAPPER

        Adapt the existing MyUserDetailsService to the
        Spring Security pre-authentication API.

        The user details service loads application users
        and roles from the database.
    -->
    <bean id="preAuthUserDetailsService"
          class="org.springframework.security.core.userdetails.UserDetailsByNameServiceWrapper">

        <property name="userDetailsService"
                  ref="myUserDetailsService"/>

    </bean>


    <!--
        STEP 2: PRE-AUTHENTICATION PROVIDER

        Accept the identity already authenticated by
        Shibboleth.

        Load the corresponding application user and roles.

        This provider does not validate the SAML assertion.
        Shibboleth has already performed that operation.
    -->
    <bean id="preAuthProvider"
          class="org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationProvider">

        <property name="preAuthenticatedUserDetailsService"
                  ref="preAuthUserDetailsService"/>

    </bean>


    <!--
        STEP 3: AUTHENTICATION MANAGER

        Register the pre-authentication provider.

        The request-header filter uses this manager
        to authenticate the application user.
    -->
    <security:authentication-manager
        alias="authenticationManager">

        <security:authentication-provider
            ref="preAuthProvider"/>

    </security:authentication-manager>


    <!--
        STEP 4: SHIBBOLETH REQUEST HEADER FILTER

        Retrieve the username from the trusted uid header
        supplied by Shibboleth through IIS ARR.

        IMPORTANT:
        The proxy must prevent clients from supplying
        their own trusted identity headers.
    -->
    <bean id="shibbolethHeaderFilter"
          class="org.springframework.security.web.authentication.preauth.RequestHeaderAuthenticationFilter">

        <!-- HTTP header containing the authenticated username -->
        <property name="principalRequestHeader"
                  value="uid"/>

        <!--
            Allow requests without a uid header to continue.

            This is required for anonymous access to the
            login page and for Spring Security to invoke
            SamlLoginEntryPoint when authentication is needed.
        -->
        <property name="exceptionIfHeaderMissing"
                  value="false"/>

        <!-- Authenticate the user and retrieve roles -->
        <property name="authenticationManager"
                  ref="authenticationManager"/>

    </bean>


    <!--
        STEP 5: CUSTOM AUTHENTICATION ENTRY POINT

        Redirect unauthenticated users to login.html.

        This replaces Http403ForbiddenEntryPoint.
    -->
    <bean id="samlLoginEntryPoint"
          class="org.dragon.yunpeng.legacy.security.SamlLoginEntryPoint"/>


    <!--
        STEP 6: SPRING SECURITY FILTER CHAIN

        Spring Security determines whether the requested
        resource requires authentication.

        Shibboleth manages the SAML session.

        Stateless mode prevents Spring Security from
        persisting its SecurityContext in an HTTP session.
    -->
    <security:http
        use-expressions="true"
        entry-point-ref="samlLoginEntryPoint"
        create-session="stateless">


        <!--
            PUBLIC RESOURCE

            Allow unauthenticated users to access
            the custom login landing page.
        -->
        <security:intercept-url
            pattern="/login.html"
            access="permitAll"/>


        <!--
            PUBLIC RESOURCE

            Allow the access-denied page to render.
        -->
        <security:intercept-url
            pattern="/access-denied"
            access="permitAll"/>


        <!--
            ADMINISTRATOR RESOURCES

            Require ROLE_ADMIN for administrator pages.
        -->
        <security:intercept-url
            pattern="/admin/**"
            access="hasRole('ADMIN')"/>

        <security:intercept-url
            pattern="/admin"
            access="hasRole('ADMIN')"/>


        <!--
            DEFAULT SECURITY RULE

            All other application resources, including
            the root URL "/", require authentication.

            If no authenticated user exists, Spring
            Security invokes SamlLoginEntryPoint.
        -->
        <security:intercept-url
            pattern="/**"
            access="isAuthenticated()"/>


        <!--
            Install the Shibboleth pre-authentication filter
            at Spring Security's PRE_AUTH_FILTER position.
        -->
        <security:custom-filter
            ref="shibbolethHeaderFilter"
            position="PRE_AUTH_FILTER"/>


        <!--
            Handle authenticated users who do not have
            permission to access a protected resource.
        -->
        <security:access-denied-handler
            error-page="/access-denied"/>

    </security:http>

</beans>
```

### **4.3 Important configuration details**

**Do not make the root URL public.**

Do not add:

```
<security:intercept-url
    pattern="/"
    access="permitAll"/>
```

The root URL must remain protected by:

```
<security:intercept-url
    pattern="/**"
    access="isAuthenticated()"/>
```

Otherwise, Spring Security will not invoke the custom authentication entry point when an anonymous user visits the root URL.

Also, preserve:

```
<property name="exceptionIfHeaderMissing"
          value="false"/>
```

An anonymous request does not have an authenticated `uid` header. The filter must allow that request to continue so that Spring Security can evaluate the authorization rules and initiate the login redirect.

## **Step 5 — Modify Shibboleth configuration**

**This is the most important correction from our previous implementation.**

### **5.1 File location**

Modify the deployed `shibboleth2.xml`, normally located under:

```
C:\opt\shibboleth-sp\etc\shibboleth\shibboleth2.xml
```

Use your actual Shibboleth installation directory if it differs.

### **5.2 Verify the IIS site mappings**

Your existing `<InProcess>` configuration can remain unchanged:

```
<InProcess>

    <ISAPI normalizeRequest="true"
           safeHeaderNames="true"
           useVariables="true"
           useHeaders="true">

        <Site id="1"
              name="sp.example.org"/>

        <!-- Existing ShibbolethDemo website -->
        <Site id="2"
              name="localhost"
              scheme="http"
              port="8088"/>

        <!-- LegacySpringApp website -->
        <Site id="4"
              name="localhost"
              scheme="http"
              port="8089"/>

    </ISAPI>

</InProcess>
```

The IIS site ID tells Shibboleth which virtual host configuration applies to the incoming request.

### **5.3 Replace the RequestMapper section**

**Final corrected configuration:**

```
<RequestMapper type="Native">

    <RequestMap>

        <!--
            IIS Website 1: ShibbolethDemo

            Active session authentication.

            Shibboleth automatically initiates SAML
            authentication when no valid session exists.
        -->
        <Host
            name="localhost"
            scheme="http"
            port="8088"
            authType="shibboleth"
            requireSession="true"/>


        <!--
            IIS Website 2: LegacySpringApp

            Lazy session authentication.

            Shibboleth checks for an existing SAML session.

            If a valid session exists:
                Export authenticated identity attributes.

            If no session exists:
                Allow the request to reach Spring Security.

            Spring Security decides whether authentication
            is required and redirects anonymous users to
            the custom login landing page.
        -->
        <Host
            name="localhost"
            scheme="http"
            port="8089"
            authType="shibboleth"
            requireSession="false"/>

    </RequestMap>

</RequestMapper>
```

Do not use the previous configuration:

```
<Host
    name="localhost"
    scheme="http"
    port="8089"
    authType="shibboleth"
    requireSession="true">

    <Path
        name="login.html"
        requireSession="false"/>

    <PathRegex
        regex="^/?$"
        requireSession="false"/>

</Host>
```

We confirmed through your actual testing that this configuration did not exempt the root URL from the mandatory Shibboleth session requirement.

### **5.4 Understand the correction**

**Previous configuration**  
`requireSession="true"`

Request to /

Shibboleth requires session

Keycloak login page

Spring Security never receives the anonymous request.

**Corrected configuration**  
`requireSession="false"`

Request to /

Shibboleth allows request

Spring Security  
`commence()`

Custom login.html

### **5.5 Keep ApplicationDefaults unchanged**

You do not need to change the SP entity ID, metadata provider, attribute extractor, signing certificates or SAML identity provider configuration just to add the landing page.

The relevant existing configuration remains:

```
<ApplicationDefaults
    entityID="http://localhost:8088/shibboleth"
    REMOTE_USER="uid">

    <Sessions lifetime="28800"
              timeout="3600"
              relayState="ss:mem"
              checkAddress="false"
              handlerSSL="false"
              cookieProps="https"
              redirectLimit="exact">

        <SSO entityID="https://localhost:9991/realms/MySecurityRealm">
            SAML2
        </SSO>

        <Logout>SAML2 Local</Logout>

        <Handler type="MetadataGenerator"
                 Location="/Metadata"
                 signing="false"/>

        <Handler type="Session"
                 Location="/Session"
                 showAttributeValues="true"/>

    </Sessions>

    <MetadataProvider
        type="XML"
        path="keycloak-metadata.xml"/>

    <AttributeExtractor
        type="XML"
        validate="true"
        reloadChanges="false"
        path="attribute-map.xml"/>

    <AttributeFilter
        type="XML"
        validate="true"
        path="attribute-policy.xml"/>

    <CredentialResolver
        type="File"
        use="signing"
        key="sp-signing-key.pem"
        certificate="sp-signing-cert.pem"/>

    <CredentialResolver
        type="File"
        use="encryption"
        key="sp-encrypt-key.pem"
        certificate="sp-encrypt-cert.pem"/>

</ApplicationDefaults>
```

This is an excerpt for explanation, not a replacement for your complete `ApplicationDefaults`. Preserve your other existing settings and handlers.

Your existing `cookieProps="https"` setting may require separate attention if session cookies do not persist during local HTTP testing. Since both IIS websites share `ApplicationDefaults`, do not change it unnecessarily.

## **Step 6 — Verify IIS URL Rewrite configuration**

### **6.1 File location**

Your deployed IIS website configuration is located at:

```
C:\Projects\Shibboleth_As_SP\LegacySpringApp\web.config
```

The project also contains a copy of `web.config`. Make sure that the deployed IIS copy contains the correct rules.

### **6.2 Complete source code — web.config**

```
<?xml version="1.0" encoding="UTF-8"?>

<configuration>

    <system.webServer>

        <rewrite>

            <rules>

                <!--
                    RULE 1: PRESERVE EXISTING CONTEXT PATH

                    If the incoming request already contains
                    /LegacySpringApp, do not add it again.

                    Example:

                    Incoming:
                    http://localhost:8089/LegacySpringApp/user

                    Backend:
                    http://127.0.0.1:9093/LegacySpringApp/user
                -->
                <rule name="LegacySpringApp Existing Context"
                      stopProcessing="true">

                    <match url="^LegacySpringApp(?:/.*)?$"
                           ignoreCase="true"/>

                    <action
                        type="Rewrite"
                        url="http://127.0.0.1:9093/{R:0}"
                        appendQueryString="true"/>

                </rule>


                <!--
                    RULE 2: REVERSE PROXY

                    Add the application context path to
                    requests that do not already contain it.

                    Example:

                    Incoming:
                    http://localhost:8089/login.html

                    Backend:
                    http://127.0.0.1:9093/LegacySpringApp/login.html
                -->
                <rule name="LegacySpringApp Reverse Proxy"
                      stopProcessing="true">

                    <match url="^(.*)$"/>

                    <!--
                        Exclude Shibboleth protocol handlers.

                        These requests must be handled by
                        Shibboleth, not the Spring application.
                    -->
                    <conditions>

                        <add input="{URL}"
                             pattern="^/Shibboleth\.sso(?:/|$)"
                             negate="true"/>

                    </conditions>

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

### **6.3 URL mapping examples**

| Public request path (8089)   | Internal request path (9093)  |
| ---------------------------- | ----------------------------- |
| `/`                          | `/LegacySpringApp/`           |
| `/login.html`                | `/LegacySpringApp/login.html` |
| `/user`                      | `/LegacySpringApp/user`       |
| `/admin`                     | `/LegacySpringApp/admin`      |
| `/LegacySpringApp/user`      | `/LegacySpringApp/user`       |
| `/Shibboleth.sso/Login`      | Not forwarded                 |
| `/Shibboleth.sso/SAML2/POST` | Not forwarded                 |
| `/Shibboleth.sso/Session`    | Not forwarded                 |

### **6.4 Why exclude Shibboleth handlers?**

**Incoming IIS request**

Does URL begin with /Shibboleth.sso?

Yes

**Shibboleth SP**

Login, logout, ACS and session handlers

No

**IIS ARR**

**Spring application**

HTML, JSP and controllers

Shibboleth must handle its own SAML protocol endpoints. Forwarding those endpoints to Spring would break authentication.

## **Step 7 — Verify application.properties**

### **7.1 File location**

```
src/main/resources/application.properties
```

### **7.2 Complete source code**

Your uploaded project already contains the recommended loopback binding.

```
spring.application.name=LegacySpringApp

# Restrict the backend to local network connections.
server.address=127.0.0.1

# Internal Tomcat port.
server.port=9093

# Internal application context path.
server.servlet.context-path=/LegacySpringApp

# Use cookies for servlet session tracking.
server.servlet.session.tracking-modes=cookie

# JSP view configuration.
spring.mvc.view.prefix=/WEB-INF/jsp/
spring.mvc.view.suffix=.jsp

# Hibernate configuration.
spring.jpa.open-in-view=false
spring.jpa.hibernate.ddl-auto=none

# Preserve legacy XML-based database configuration.
spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration
```

### **7.3 Why restrict the backend address?**

```
server.address=127.0.0.1
```

Your Spring application trusts the `uid` header supplied by IIS and Shibboleth.

It should not be directly accessible from external computers, because an attacker could otherwise attempt to bypass Shibboleth and supply a forged identity header.

Loopback binding reduces that risk, although other processes running locally can still connect.

## **Step 8 — Verify the existing HomeController**

You do not need to modify the existing controller.

### **Complete existing source code — HomeController.java**

```
package org.dragon.yunpeng.legacy.controller;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String home(
            Principal principal,
            Model model) {

        model.addAttribute(
            "username",
            principal.getName());

        return "home";
    }

    @GetMapping("/user")
    public String user(
            Principal principal,
            Model model) {

        model.addAttribute(
            "username",
            principal.getName());

        return "user";
    }

    @GetMapping("/admin")
    public String admin(
            Principal principal,
            Model model) {

        model.addAttribute(
            "username",
            principal.getName());

        return "admin";
    }

    @GetMapping("/admin/report")
    public String report() {

        return "report";
    }

    @GetMapping("/access-denied")
    public String denied() {

        return "access-denied";
    }
}
```

### **Why is no controller change required?**

The controller is executed only after Spring Security grants access.

When an unauthenticated user visits `/`, Spring Security invokes `SamlLoginEntryPoint` instead of allowing the request to reach `home()`.

After successful authentication, the same URL reaches:

```
@GetMapping("/")
public String home(Principal principal, Model model)
```

Spring MVC resolves the returned view name:

```
return "home";
```

to:

```
/WEB-INF/jsp/home.jsp
```

This is why you should not configure `login.html` as a servlet welcome file. Doing so is unnecessary and could interfere with the existing home page.

## **Step 9 — Verify Keycloak configuration**

You do not need to create a new Keycloak client solely for the custom landing page.

Your existing SAML client should continue to support both IIS websites.

| Keycloak client property | Expected configuration                                |
| ------------------------ | ----------------------------------------------------- |
| Client type              | SAML                                                  |
| Client ID                | `http://localhost:8088/shibboleth`                    |
| Valid redirect URI 1     | `http://localhost:8088/Shibboleth.sso/SAML2/POST`     |
| Valid redirect URI 2     | `http://localhost:8089/Shibboleth.sso/SAML2/POST`     |
| Identity attribute       | `uid`, as expected by your existing attribute mapping |

The assertion consumer service (ACS) for the new IIS website should be:

```
http://localhost:8089/Shibboleth.sso/SAML2/POST
```

If your existing SAML authentication works correctly on port 8089, leave the Keycloak configuration unchanged.

The custom landing page is not a replacement for Keycloak's credential-entry page. It simply gives the user a page from which to initiate SAML authentication.

## **Step 10 — Restart all required components**

### **10.1 Rebuild the Spring application**

From your project directory:

```
mvn clean package
```

You can also restart the application from your existing IDE launcher.

Make sure the application starts successfully and listens on port 9093.

```
netstat -ano | findstr :9093
```

Expected:

```
TCP    127.0.0.1:9093    0.0.0.0:0    LISTENING
```

### **10.2 Validate Shibboleth configuration**

From the Shibboleth executable directory:

```
shibd.exe -check
```

Resolve any configuration validation errors before restarting the service.

### **10.3 Restart the Shibboleth service**

Open Windows Services:

```
services.msc
```

Locate the Shibboleth daemon service and restart it.

### **10.4 Restart IIS**

Open Command Prompt as Administrator:

```
iisreset
```

Alternatively, recycle the relevant IIS application pool to avoid restarting unrelated websites.

## **Step 11 — Test the complete implementation**

### **Test 1: Verify the backend login page**

```
curl.exe -i http://127.0.0.1:9093/LegacySpringApp/login.html
```

Expected:

```
HTTP/1.1 200
Content-Type: text/html
```

This confirms that the login page is deployed correctly.

### **Test 2: Verify the public login page**

```
curl.exe -i http://localhost:8089/login.html
```

Expected:

```
HTTP/1.1 200 OK
Content-Type: text/html
```

This confirms that IIS ARR can retrieve the login page without requiring a Shibboleth session.

### **Test 3: Verify the default landing page**

```
curl.exe -i http://localhost:8089/
```

Expected:

```
HTTP/1.1 302 Found
Location: /login.html
```

Your Spring console should display:

```
SamlLoginEntryPoint invoked
Request URI: /LegacySpringApp/
Context Path: /LegacySpringApp
```

### **Test 4: Verify SAML authentication**

Open a new incognito browser window and navigate to:

[http://localhost:8089/](http://localhost:8089/?utm_source=chatgpt.com)

**Legacy Spring Application**

Please sign in to continue.

Sign in with SSO

1. Custom login landing page

## **Keycloak**

Username

Password

Sign In

2. Authenticate with Keycloak

**Shibboleth SP**

Validate assertion and establish session

**Legacy Spring Application**

Welcome, authenticated user

Home | User | Admin

3. Existing application home page

### **Test 5: Verify the Shibboleth session**

After successful authentication, access:

[http://localhost:8089/Shibboleth.sso/Session](http://localhost:8089/Shibboleth.sso/Session?utm_source=chatgpt.com)

Verify that a valid session exists and that the `uid` attribute is available.

### **Test 6: Verify authorization**

| Test scenario                               | Expected result                              |
| ------------------------------------------- | -------------------------------------------- |
| Anonymous user visits `/`                   | Redirect to login.html                       |
| Anonymous user visits `/login.html`         | Display landing page                         |
| Anonymous user visits `/user`               | Redirect to login.html                       |
| Anonymous user visits `/admin`              | Redirect to login.html                       |
| Authenticated user visits `/`               | Display home.jsp                             |
| Authenticated regular user visits `/user`   | Display user.jsp                             |
| Authenticated regular user visits `/admin`  | Access denied                                |
| Authenticated administrator visits `/admin` | Display admin.jsp                            |
| Expired Shibboleth session                  | Redirect to login.html on protected requests |

## **Step 12 — Understand the complete request sequence**

### **12.1 Before authentication**

Anonymous request sequence

### **12.2 SAML authentication**

SP-initiated SAML authentication sequence

### **12.3 After authentication**

Browser requests /

Includes Shibboleth session cookie

**Shibboleth SP**

Validate existing session and retrieve uid

**IIS ARR**

Forward trusted uid header

**RequestHeaderAuthenticationFilter**

Create PreAuthenticatedAuthenticationToken

**AuthenticationManager**

**PreAuthenticatedAuthenticationProvider**

**UserDetailsByNameServiceWrapper**

**MyUserDetailsService**

Load user and roles

**H2**

**SecurityContextHolder**

Authenticated identity and authorities

**Authorization check**

isAuthenticated() / hasRole('ADMIN')

**HomeController**

Render home.jsp

## **Step 13 — Security considerations**

The corrected architecture uses lazy session authentication. It is secure only when the application enforces authentication and the identity header cannot be forged.

### **13.1 Security responsibilities**

| Component            | Responsibility                                       |
| -------------------- | ---------------------------------------------------- |
| Keycloak             | Authenticate user credentials                        |
| Shibboleth SP        | Validate SAML assertions and manage SAML sessions    |
| IIS ARR              | Securely forward requests and authenticated identity |
| Spring Security      | Enforce application authentication and authorization |
| SamlLoginEntryPoint  | Redirect unauthenticated users to the landing page   |
| MyUserDetailsService | Load application users and authorities               |
| AccessDeniedHandler  | Handle insufficient permissions                      |

### **13.2 Test identity header spoofing**

Against your own local test application, send an anonymous request containing a forged identity header. Use the username of an existing test account to make the test meaningful.

```
curl.exe -i -H "uid: YOUR_TEST_USERNAME" http://localhost:8089/
```

The request must not be authenticated based on the client-supplied header.

It should be rejected or redirected to the login page.

If it successfully displays the protected home page as that user, do not deploy the application until the identity-header trust boundary is corrected.

### **13.3 Production security requirements**

**Security checklist**

0/10

Spring Security protects every nonpublic resource.

The backend is bound to 127.0.0.1 or an appropriately restricted private interface.

IIS/Shibboleth rejects or removes forged identity headers.

Only validated Shibboleth sessions supply trusted identity attributes.

Administrator pages enforce ROLE_ADMIN.

Spring Security uses stateless authentication.

Public production traffic uses HTTPS.

Production Shibboleth session cookies have appropriate security settings.

Session diagnostics and security debug output are restricted.

Both authenticated and anonymous requests have been tested.

## **Step 14 — Troubleshooting reference**

| Symptom                                              | Possible cause                                                             | Solution                                                  |
| ---------------------------------------------------- | -------------------------------------------------------------------------- | --------------------------------------------------------- |
| Root redirects directly to Keycloak                  | Shibboleth requires a session                                              | Set host-level `requireSession="false"`                   |
| `commence()` is not invoked                          | Shibboleth intercepts request, existing session, or incorrect filter chain | Test backend directly and inspect the first HTTP response |
| Login page returns 502.3                             | Spring application is stopped or unreachable                               | Start Spring and verify port 9093                         |
| Login page returns 404                               | Incorrect static resource location                                         | Verify `src/main/webapp/login.html`                       |
| Login page redirects repeatedly                      | Login page is protected                                                    | Add `/login.html` with `permitAll`                        |
| Redirect exposes port 9093                           | Absolute backend redirect                                                  | Use HTTP 302 with origin-relative `Location`              |
| Authentication returns to port 8088                  | Incorrect SAML ACS destination                                             | Verify Keycloak client settings and AuthnRequest          |
| User returns to login page after SAML authentication | Missing session cookie, missing uid or failed user lookup                  | Check Shibboleth session, exported header and database    |
| Regular user can access `/admin`                     | Incorrect authorization rules                                              | Verify `hasRole('ADMIN')`                                 |
| Forged uid grants access                             | Trusted header vulnerability                                               | Correct proxy header protection before deployment         |

## **Step 15 — Final implementation checklist**

**Implementation progress**

## **0****%**

Create login.html

src/main/webapp/login.html

Create SamlLoginEntryPoint.java

org.dragon.yunpeng.legacy.security

Register the new AuthenticationEntryPoint

security-context.xml

Allow anonymous access to /login.html

security-context.xml

Keep all remaining resources protected

security-context.xml

Set requireSession=false for port 8089

shibboleth2.xml

Verify reverse proxy rules

web.config

Verify backend loopback binding

application.properties

Verify existing Keycloak ACS configuration

Keycloak SAML client

Rebuild and start Spring application

Port 9093

Validate and restart Shibboleth

shibd.exe -check

Recycle IIS application pool

LegacySpringApp

Test public root URL

http://localhost:8089/

Test complete SAML authentication

Login → Keycloak → Home

Verify authorization and header spoofing protection

Security tests

## **Final summary**

The entire implementation is based on four essential changes:

| File                       | Essential change                                                       |
| -------------------------- | ---------------------------------------------------------------------- |
| `login.html`               | Provide a custom SSO login button                                      |
| `SamlLoginEntryPoint.java` | Redirect unauthenticated users to `/login.html`                        |
| `security-context.xml`     | Register the entry point and permit anonymous access to the login page |
| `shibboleth2.xml`          | Enable lazy session authentication for port 8089                       |

The most important Shibboleth configuration is:

```
<Host
    name="localhost"
    scheme="http"
    port="8089"
    authType="shibboleth"
    requireSession="false"/>
```

The most important Spring Security configuration is:

```
<security:http
    use-expressions="true"
    entry-point-ref="samlLoginEntryPoint"
    create-session="stateless">
```

Combined with:

```
<security:intercept-url
    pattern="/login.html"
    access="permitAll"/>

<security:intercept-url
    pattern="/**"
    access="isAuthenticated()"/>
```

**Shibboleth remains responsible for SAML authentication, while Spring Security becomes responsible for deciding when the user must authenticate.**

This revised guide is based on your actual uploaded project and the successful host-level lazy-session test you performed. I preserved your existing login page design, database integration and controller structure. I additionally chose an origin-relative HTTP redirect and simplified the IIS rewrite configuration. Those refinements have not been independently executed in your Windows environment, and the production identity-header protections still require verification.
