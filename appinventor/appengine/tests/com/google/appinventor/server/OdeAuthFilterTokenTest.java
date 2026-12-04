// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 Massachusetts Institute of Technology, All rights reserved.
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.appinventor.server.cookieauth.CookieAuth;
import com.riq.MockHttpServletRequest;
import java.lang.reflect.Field;
import javax.servlet.http.Cookie;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.keyczar.Crypter;
import org.keyczar.MockKeyczarReader;
import org.keyczar.enums.KeyPurpose;
import org.keyczar.enums.KeyStatus;
import org.keyczar.enums.KeyType;
import org.keyczar.util.Base64Coder;

/**
 * Exercises both authentication transports with real encrypted session tokens.
 */
public class OdeAuthFilterTokenTest {
  private Crypter crypter;
  private Object originalCrypter;
  private Field crypterField;
  private MockHttpServletRequest request;

  @Before
  public void setUp() throws Exception {
    MockKeyczarReader reader = new MockKeyczarReader("test", KeyPurpose.DECRYPT_AND_ENCRYPT,
        KeyType.AES);
    reader.addKey(1, KeyStatus.PRIMARY);
    crypter = new Crypter(reader);
    crypterField = OdeAuthFilter.class.getDeclaredField("crypter");
    crypterField.setAccessible(true);
    originalCrypter = crypterField.get(null);
    crypterField.set(null, crypter);
    request = new MockHttpServletRequest("", "/ode/download/file/123/assets/a.png", null)
        .setMethod("GET");
  }

  @After
  public void tearDown() throws Exception {
    crypterField.set(null, originalCrypter);
  }

  private String token(long timestamp) throws Exception {
    return Base64Coder.encode(crypter.encrypt(CookieAuth.cookie.newBuilder()
        .setUuid("user1").setTs(timestamp).setIsAdmin(true).setIsReadOnly(true)
        .setOneProjectId(123).setDisplayprojectname("Project")
        .setDisplayaccountname("Account").build().toByteArray()));
  }

  private String token() throws Exception {
    return token(System.currentTimeMillis());
  }

  @Test
  public void bearerPreservesSessionIdentityAndRestrictions() throws Exception {
    request.setHeader("Authorization", "bEaReR " + token());
    OdeAuthFilter.UserInfo user = OdeAuthFilter.getUserInfo(request);
    assertNotNull(user);
    assertEquals("user1", user.userId);
    assertTrue(user.isAdmin);
    assertTrue(user.isReadOnly);
    assertEquals(123, user.oneProjectId);
    assertEquals("Project", user.fauxProjectName);
    assertEquals("Account", user.fauxAccountName);
  }

  @Test
  public void cookieStillAuthenticatesWithoutAuthorization() throws Exception {
    request.setCookie(new Cookie("AppInventor", token()));
    assertNotNull(OdeAuthFilter.getUserInfo(request));
  }

  @Test
  public void invalidBearerDoesNotFallBackToValidCookie() throws Exception {
    request.setCookie(new Cookie("AppInventor", token()));
    request.setHeader("Authorization", "Bearer invalid!");
    assertNull(OdeAuthFilter.getUserInfo(request));
  }

  @Test
  public void missingCredentialsAreRejected() {
    assertNull(OdeAuthFilter.getUserInfo(request));
  }

  @Test
  public void malformedAuthorizationIsRejected() throws Exception {
    request.setCookie(new Cookie("AppInventor", token()));
    for (String header : new String[] {"", "Basic " + token(), "Bearer", "Bearer "}) {
      request.setHeader("Authorization", header);
      assertNull(OdeAuthFilter.getUserInfo(request));
    }
  }

  @Test
  public void expiredAndFutureTokensAreRejectedByBothTransports() throws Exception {
    long now = System.currentTimeMillis();
    for (long timestamp : new long[] {now - (OdeAuthFilter.idleTimeout.get() + 1L) * 60000,
        now + 120000}) {
      String expired = token(timestamp);
      request.setHeader("Authorization", "Bearer " + expired);
      assertNull(OdeAuthFilter.getUserInfo(request));
      MockHttpServletRequest cookieRequest = new MockHttpServletRequest()
          .setCookie(new Cookie("AppInventor", expired));
      assertNull(OdeAuthFilter.getUserInfo(cookieRequest));
    }
  }

  @Test
  public void bearerAuthenticatesAcrossApiEndpointsAndMethods() throws Exception {
    String authorization = "Bearer " + token();
    for (String path : new String[] {"/ode/download/project-source/123", "/ode/projects",
        "/ode/userinfo", "/ode/upload/file/123", "/ode/accept_tos"}) {
      for (String method : new String[] {"GET", "POST", "PUT", "PATCH", "DELETE"}) {
        MockHttpServletRequest apiRequest = new MockHttpServletRequest("", path, null)
            .setMethod(method).setHeader("Authorization", authorization);
        OdeAuthFilter.UserInfo user = OdeAuthFilter.getUserInfo(apiRequest);
        assertNotNull(method + " " + path, user);
        assertEquals("user1", user.userId);
      }
    }
  }

  @Test
  public void apiCookieAuthenticationStillWorksWithoutAuthorization() throws Exception {
    MockHttpServletRequest apiRequest = new MockHttpServletRequest("", "/ode/projects", null)
        .setMethod("POST").setCookie(new Cookie("AppInventor", token()));
    assertNotNull(OdeAuthFilter.getUserInfo(apiRequest));
  }

  @Test
  public void invalidApiAuthorizationDoesNotFallBackToValidCookie() throws Exception {
    MockHttpServletRequest apiRequest = new MockHttpServletRequest("", "/ode/projects", null)
        .setMethod("POST").setCookie(new Cookie("AppInventor", token()))
        .setHeader("Authorization", "Bearer invalid!");
    assertNull(OdeAuthFilter.getUserInfo(apiRequest));
  }

  @Test
  public void invalidEncryptedPayloadIsRejected() throws Exception {
    request.setHeader("Authorization", "Bearer "
        + Base64Coder.encode(crypter.encrypt(new byte[] {(byte) 0xff})));
    assertNull(OdeAuthFilter.getUserInfo(request));
  }

  @Test
  public void tamperedTokenIsRejected() throws Exception {
    byte[] bytes = Base64Coder.decode(token());
    bytes[bytes.length - 1] ^= 1;
    request.setHeader("Authorization", "Bearer " + Base64Coder.encode(bytes));
    assertNull(OdeAuthFilter.getUserInfo(request));
  }

  @Test
  public void malformedCookieIsRejected() {
    request.setCookie(new Cookie("AppInventor", "invalid!"));
    assertNull(OdeAuthFilter.getUserInfo(request));
  }
}
