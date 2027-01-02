// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server.util;

import static junit.framework.Assert.*;

import junit.framework.TestCase;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URL;

/**
 * Tests {@link SafeUrlFetcher} destination validation. These tests use IP
 * literals only, so they do not depend on DNS or network access.
 */
public class SafeUrlFetcherTest extends TestCase {

  private static void assertRejected(String url) throws Exception {
    try {
      SafeUrlFetcher.validateUrl(new URL(url));
      fail("Expected rejection for " + url);
    } catch (IOException expected) {
      // expected
    }
  }

  private static void assertAllowed(String url) throws Exception {
    SafeUrlFetcher.validateUrl(new URL(url));
  }

  public void testRejectsNonHttpSchemes() throws Exception {
    assertRejected("file:///tmp/marker.txt");
    assertRejected("ftp://8.8.8.8/file.txt");
    assertRejected("jar:http://8.8.8.8/a.jar!/file.txt");
  }

  public void testRejectsEmbeddedCredentials() throws Exception {
    assertRejected("http://user:pass@8.8.8.8/file.txt");
  }

  public void testRejectsLoopbackAndPrivate() throws Exception {
    assertRejected("http://127.0.0.1/internal.txt");
    assertRejected("http://127.5.0.1/internal.txt");
    assertRejected("http://10.0.0.5/internal.txt");
    assertRejected("http://172.16.0.5/internal.txt");
    assertRejected("http://172.31.255.1/internal.txt");
    assertRejected("http://192.168.1.1/internal.txt");
    assertRejected("http://0.0.0.0/internal.txt");
    assertRejected("http://[::1]/internal.txt");
    assertRejected("http://[fd00::1]/internal.txt");
    assertRejected("http://[fe80::1]/internal.txt");
  }

  public void testRejectsLinkLocalAndMetadata() throws Exception {
    assertRejected("http://169.254.169.254/latest/meta-data/");
    assertRejected("http://169.254.1.1/internal.txt");
  }

  public void testRejectsReservedRanges() throws Exception {
    assertRejected("http://100.64.0.1/internal.txt"); // CGNAT
    assertRejected("http://192.0.2.1/internal.txt"); // TEST-NET-1
    assertRejected("http://198.51.100.1/internal.txt"); // TEST-NET-2
    assertRejected("http://203.0.113.1/internal.txt"); // TEST-NET-3
    assertRejected("http://224.0.0.1/internal.txt"); // multicast
    assertRejected("http://255.255.255.255/internal.txt");
  }

  public void testRejectsIpv4MappedPrivate() throws Exception {
    assertFalse(SafeUrlFetcher.isPublicAddress(
        InetAddress.getByName("::ffff:127.0.0.1")));
    assertFalse(SafeUrlFetcher.isPublicAddress(
        InetAddress.getByName("::ffff:169.254.169.254")));
  }

  public void testAllowsPublicAddresses() throws Exception {
    assertAllowed("http://8.8.8.8/file.txt");
    assertAllowed("https://1.1.1.1/file.txt");
    assertAllowed("https://[2606:4700:4700::1111]/file.txt");
    assertTrue(SafeUrlFetcher.isPublicAddress(InetAddress.getByName("93.184.216.34")));
  }

  public void testFetchRejectsFileUrl() throws Exception {
    try {
      SafeUrlFetcher.fetch("file:///tmp/marker.txt", 1024);
      fail("Expected rejection for file:// fetch");
    } catch (IOException expected) {
      // expected
    }
  }
}
