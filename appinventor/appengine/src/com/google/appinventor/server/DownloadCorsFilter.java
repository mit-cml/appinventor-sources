// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 Massachusetts Institute of Technology, All rights reserved.
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server;

import com.google.appinventor.server.flags.Flag;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Handles download CORS before authentication, including credential-free preflights.
 */
public class DownloadCorsFilter implements Filter {
  // Use the production runtime unless the deployment configures another URL.
  static final Flag<String> webEmulatorUrl = Flag.createFlag("web.emulator.url", "");

  @Override
  public void init(FilterConfig config) {
  }

  @Override
  public void destroy() {
  }

  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    HttpServletRequest req = (HttpServletRequest) request;
    HttpServletResponse resp = (HttpServletResponse) response;
    String origin = req.getHeader("Origin");
    boolean allowedOrigin = origin != null && !origin.isEmpty() && origin.equals(getEmulatorOrigin());
    resp.addHeader("Vary", "Origin");
    if (allowedOrigin) {
      resp.setHeader("Access-Control-Allow-Origin", origin);
      // Preserve cookie-based downloads for existing browser clients.
      resp.setHeader("Access-Control-Allow-Credentials", "true");
    }

    if ("OPTIONS".equals(req.getMethod()) && origin != null
        && req.getHeader("Access-Control-Request-Method") != null) {
      resp.addHeader("Vary", "Access-Control-Request-Method");
      resp.addHeader("Vary", "Access-Control-Request-Headers");
      if (!allowedOrigin || !"GET".equals(req.getHeader("Access-Control-Request-Method"))
          || !allowsHeaders(req.getHeader("Access-Control-Request-Headers"))) {
        resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return;
      }
      resp.setHeader("Access-Control-Allow-Methods", "GET");
      // Authorization must be named explicitly; a wildcard does not cover it.
      resp.setHeader("Access-Control-Allow-Headers", "Authorization");
      resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
      return;
    }
    chain.doFilter(request, response);
  }

  private static boolean allowsHeaders(String headers) {
    if (headers == null || headers.trim().isEmpty()) {
      return true;
    }
    for (String header : headers.split(",")) {
      if (!"Authorization".equalsIgnoreCase(header.trim())) {
        return false;
      }
    }
    return true;
  }

  private static String getEmulatorOrigin() {
    try {
      URI url = new URI(webEmulatorUrl.get());
      String scheme = url.getScheme();
      if ((!"https".equals(scheme) && !"http".equals(scheme)) || url.getHost() == null
          || url.getUserInfo() != null) {
        return null;
      }
      int port = url.getPort();
      if (("https".equals(scheme) && port == 443) || ("http".equals(scheme) && port == 80)) {
        port = -1;
      }
      return new URI(scheme, null, url.getHost(), port, null, null, null).toASCIIString();
    } catch (URISyntaxException e) {
      return null;
    }
  }
}
