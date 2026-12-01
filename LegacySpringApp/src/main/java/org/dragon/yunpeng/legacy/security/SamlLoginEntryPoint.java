package org.dragon.yunpeng.legacy.security;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

public class SamlLoginEntryPoint implements AuthenticationEntryPoint {

	/**
	 * AuthenticationEntryPoint's primary responsibility is to determine how Spring Security should respond when an unauthenticated user attempts to access a protected resource.

		For example, it can:
		- Redirect the user to a login page.
		- Initiate an authentication process.
		- Return HTTP 401 Unauthorized.
		- Return HTTP 403 Forbidden.
		- Return a customized authentication error response.
	 */
	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) throws IOException, ServletException {

		
		// Temporary debugging information
        System.out.println("SamlLoginEntryPoint invoked");
        System.out.println("Request URI: " + request.getRequestURI());
        System.out.println("Context Path: " + request.getContextPath());
        
		// Redirect unauthenticated users to the
		// public IIS login landing page.
		response.sendRedirect("/login.html");

	}

}
