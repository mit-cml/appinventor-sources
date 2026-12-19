// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 Massachusetts Institute of Technology, All rights reserved.
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.riq.MockHttpServletRequest;
import com.riq.MockHttpServletResponse;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests that preflights bypass authentication and actual responses keep their CORS headers.
 */
public class DownloadCorsFilterTest {
  private static final String ORIGIN = "https://webemu.example.com";
  private String originalUrl;
  private MockHttpServletRequest request;
  private MockHttpServletResponse response;
  private final DownloadCorsFilter filter = new DownloadCorsFilter();

  @Before
  public void setUp() throws Exception {
    originalUrl = System.getProperty("web.emulator.url");
    DownloadCorsFilter.webEmulatorUrl.setForTest(ORIGIN);
    request = new MockHttpServletRequest("https://ai2a.example.com/ode/download/file/123/assets/a.png")
        .setMethod("OPTIONS").setHeader("Origin", ORIGIN)
        .setHeader("Access-Control-Request-Method", "GET")
        .setHeader("Access-Control-Request-Headers", "authorization");
    response = new MockHttpServletResponse();
  }

  @After
  public void tearDown() {
    DownloadCorsFilter.webEmulatorUrl.setForTest(originalUrl == null ? ORIGIN : originalUrl);
    if (originalUrl == null) {
      System.clearProperty("web.emulator.url");
    }
  }

  private void preflight() throws Exception {
    filter.doFilter(request, response, (req, resp) -> fail("Preflight reached authentication"));
  }

  private void assertHeader(String name, String value) {
    assertTrue(response.getHeaders(name).contains(value));
  }

  @Test
  public void authorizationPreflightDoesNotRequireCredentials() throws Exception {
    preflight();
    assertEquals(204, response.getStatus());
    assertHeader("Access-Control-Allow-Origin", ORIGIN);
    assertHeader("Access-Control-Allow-Methods", "GET");
    assertHeader("Access-Control-Allow-Headers", "Authorization");
    assertHeader("Vary", "Origin");
    assertHeader("Vary", "Access-Control-Request-Method");
    assertHeader("Vary", "Access-Control-Request-Headers");
  }

  @Test
  public void untrustedOriginIsRejected() throws Exception {
    request.setHeader("Origin", "https://webemu.evil.example.net");
    preflight();
    assertEquals(403, response.getStatus());
    assertFalse(response.containsHeader("Access-Control-Allow-Origin"));
  }

  @Test
  public void unsupportedMethodIsRejected() throws Exception {
    request.setHeader("Access-Control-Request-Method", "POST");
    preflight();
    assertEquals(403, response.getStatus());
  }

  @Test
  public void unsupportedHeaderIsRejected() throws Exception {
    request.setHeader("Access-Control-Request-Headers", "Authorization, X-Other");
    preflight();
    assertEquals(403, response.getStatus());
  }

  @Test
  public void actualAuthenticationFailureRetainsCorsHeaders() throws Exception {
    request.setMethod("GET");
    filter.doFilter(request, response, (req, resp) -> response.setStatus(412));
    assertEquals(412, response.getStatus());
    assertHeader("Access-Control-Allow-Origin", ORIGIN);
    assertHeader("Access-Control-Allow-Credentials", "true");
  }

  @Test
  public void requestsWithoutOriginStillReachAuthentication() throws Exception {
    MockHttpServletRequest sameOrigin = new MockHttpServletRequest().setMethod("GET");
    filter.doFilter(sameOrigin, response, (req, resp) -> response.setStatus(200));
    assertEquals(200, response.getStatus());
    assertFalse(response.containsHeader("Access-Control-Allow-Origin"));
  }

  @Test
  public void configuredUrlUsesItsOriginIncludingNonDefaultPort() throws Exception {
    DownloadCorsFilter.webEmulatorUrl.setForTest("http://localhost:9000/emulator/index.html");
    request.setHeader("Origin", "http://localhost:9000");
    preflight();
    assertEquals(204, response.getStatus());
    assertHeader("Access-Control-Allow-Origin", "http://localhost:9000");
  }

  @Test
  public void configuredDefaultPortIsNormalized() throws Exception {
    DownloadCorsFilter.webEmulatorUrl.setForTest(ORIGIN + ":443/emulator/");
    preflight();
    assertEquals(204, response.getStatus());
  }

  @Test
  public void invalidOrDisabledConfigurationDoesNotAllowCors() throws Exception {
    for (String url : new String[] {"", "not a URL", "file:///tmp/emulator", "null"}) {
      DownloadCorsFilter.webEmulatorUrl.setForTest(url);
      preflight();
      assertEquals(403, response.getStatus());
      assertFalse(response.containsHeader("Access-Control-Allow-Origin"));
    }
  }
}
