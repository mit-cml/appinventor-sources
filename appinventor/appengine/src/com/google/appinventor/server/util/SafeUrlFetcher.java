// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.UnknownHostException;

/**
 * Fetches a user-supplied URL on behalf of the server without letting the
 * request reach non-public destinations.
 *
 * <p>Used for "import media/extension from URL" features, where the URL is
 * fully attacker-controlled. Only http and https are allowed, URLs with
 * embedded credentials are rejected, every address the host resolves to
 * must be a public unicast address, and redirects are followed manually so
 * that each hop is validated the same way (https to http downgrades are
 * rejected). Connect/read timeouts and a response size cap are enforced.
 *
 * <p>Known residual risk: DNS rebinding (TOCTOU). We validate the addresses
 * returned by the resolver, but {@link HttpURLConnection} resolves the host
 * again when connecting, so a hostile DNS server with a very short TTL
 * could in principle answer differently the second time. Fully closing
 * that hole requires connecting to a pinned, validated address while
 * preserving Host/SNI/certificate verification, or routing fetches through
 * an egress proxy that enforces the same policy. This class is the
 * application-layer mitigation; deployments that can do so should also
 * block egress to private/link-local ranges at the network layer.
 */
public final class SafeUrlFetcher {

  /** Maximum number of redirects to follow. */
  static final int MAX_REDIRECTS = 5;
  /** Connect timeout in milliseconds. */
  static final int CONNECT_TIMEOUT_MS = 5000;
  /** Read timeout in milliseconds. */
  static final int READ_TIMEOUT_MS = 10000;

  private SafeUrlFetcher() {
  }

  /** Result of a successful fetch. */
  public static final class FetchedResource {
    /** The response body. */
    public final byte[] bytes;
    /** The URL that ultimately served the body, after any redirects. */
    public final URL finalUrl;

    FetchedResource(byte[] bytes, URL finalUrl) {
      this.bytes = bytes;
      this.finalUrl = finalUrl;
    }
  }

  /**
   * Fetches {@code urlString}, rejecting any destination that is not a
   * public http/https URL.
   *
   * @param urlString the user-supplied URL
   * @param maxBytes maximum accepted response size in bytes
   * @return the response body and the final URL after redirects
   * @throws IOException if the URL is malformed, disallowed, unreachable,
   *     returns a non-success status, or exceeds {@code maxBytes}
   */
  public static FetchedResource fetch(String urlString, int maxBytes) throws IOException {
    URL url;
    try {
      url = new URL(urlString);
    } catch (MalformedURLException e) {
      throw new IOException("Unable to import from malformed URL", e);
    }
    for (int redirect = 0; ; redirect++) {
      validateUrl(url);
      HttpURLConnection connection = (HttpURLConnection) url.openConnection();
      connection.setInstanceFollowRedirects(false);
      connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
      connection.setReadTimeout(READ_TIMEOUT_MS);
      connection.setRequestProperty("User-Agent", "MIT App Inventor");
      int status = connection.getResponseCode();
      if (status == HttpURLConnection.HTTP_MOVED_PERM
          || status == HttpURLConnection.HTTP_MOVED_TEMP
          || status == HttpURLConnection.HTTP_SEE_OTHER
          || status == 307 || status == 308) {
        String location = connection.getHeaderField("Location");
        connection.disconnect();
        if (location == null || redirect >= MAX_REDIRECTS) {
          throw new IOException("Too many redirects or missing Location header");
        }
        URL next = new URL(url, location);
        if ("https".equalsIgnoreCase(url.getProtocol())
            && !"https".equalsIgnoreCase(next.getProtocol())) {
          throw new IOException("Refusing https to http redirect downgrade");
        }
        url = next;
        continue;
      }
      if (status < 200 || status >= 300) {
        connection.disconnect();
        throw new IOException("Unable to import from URL: HTTP " + status);
      }
      try (InputStream is = connection.getInputStream()) {
        return new FetchedResource(readBounded(is, maxBytes), url);
      } finally {
        connection.disconnect();
      }
    }
  }

  /**
   * Validates that {@code url} is http/https, carries no embedded
   * credentials, and resolves only to public unicast addresses.
   *
   * @throws IOException if the URL is not allowed
   */
  public static void validateUrl(URL url) throws IOException {
    String protocol = url.getProtocol();
    if (!"http".equalsIgnoreCase(protocol) && !"https".equalsIgnoreCase(protocol)) {
      throw new IOException("Only http and https URLs can be imported");
    }
    if (url.getUserInfo() != null) {
      throw new IOException("URLs with embedded credentials cannot be imported");
    }
    String host = url.getHost();
    if (host == null || host.isEmpty()) {
      throw new IOException("Unable to import from URL without a host");
    }
    InetAddress[] addresses;
    try {
      addresses = InetAddress.getAllByName(host);
    } catch (UnknownHostException e) {
      throw new IOException("Unable to resolve host for import URL", e);
    }
    if (addresses.length == 0) {
      throw new IOException("Unable to resolve host for import URL");
    }
    for (InetAddress address : addresses) {
      if (!isPublicAddress(address)) {
        throw new IOException("Import URL resolves to a non-public address");
      }
    }
  }

  /**
   * Returns true only for public unicast addresses. Loopback, private,
   * link-local (including cloud metadata 169.254.169.254), site-local,
   * multicast, carrier-grade NAT, benchmarking, documentation and other
   * reserved ranges are rejected, for both IPv4 and IPv6 (including
   * IPv4-mapped IPv6 addresses).
   */
  static boolean isPublicAddress(InetAddress address) {
    if (address.isAnyLocalAddress() || address.isLoopbackAddress()
        || address.isLinkLocalAddress() || address.isSiteLocalAddress()
        || address.isMulticastAddress()) {
      return false;
    }
    byte[] bytes = address.getAddress();
    if (bytes.length == 16) {
      // IPv4-mapped IPv6 (::ffff:a.b.c.d): judge the embedded IPv4 address.
      boolean mapped = true;
      for (int i = 0; i < 10; i++) {
        if (bytes[i] != 0) {
          mapped = false;
          break;
        }
      }
      if (mapped && bytes[10] == (byte) 0xff && bytes[11] == (byte) 0xff) {
        byte[] v4 = new byte[4];
        System.arraycopy(bytes, 12, v4, 0, 4);
        try {
          return isPublicAddress(InetAddress.getByAddress(v4));
        } catch (UnknownHostException e) {
          return false;
        }
      }
      int b0 = bytes[0] & 0xff;
      int b1 = bytes[1] & 0xff;
      if (b0 == 0x20 && b1 == 0x01 && (bytes[2] & 0xff) == 0x0d
          && (bytes[3] & 0xff) == 0xb8) {
        return false; // 2001:db8::/32 documentation
      }
      if ((b0 & 0xfe) == 0xfc) {
        return false; // fc00::/7 unique local
      }
      if (b0 == 0xfe && (b1 & 0xc0) == 0x80) {
        return false; // fe80::/10 link local
      }
      return true;
    }
    if (bytes.length != 4) {
      return false;
    }
    int a = bytes[0] & 0xff;
    int b = bytes[1] & 0xff;
    int c = bytes[2] & 0xff;
    if (a == 0 || a == 10 || a == 127) {
      return false; // 0.0.0.0/8, 10.0.0.0/8, 127.0.0.0/8 loopback
    }
    if (a == 100 && b >= 64 && b <= 127) {
      return false; // 100.64.0.0/10 carrier-grade NAT
    }
    if (a == 169 && b == 254) {
      return false; // 169.254.0.0/16 link local / cloud metadata
    }
    if (a == 172 && b >= 16 && b <= 31) {
      return false; // 172.16.0.0/12 private
    }
    if (a == 192 && b == 0 && c == 0) {
      return false; // 192.0.0.0/24 IETF special registry
    }
    if (a == 192 && b == 0 && c == 2) {
      return false; // 192.0.2.0/24 TEST-NET-1
    }
    if (a == 192 && b == 88 && c == 99) {
      return false; // 192.88.99.0/24 deprecated 6to4 relay
    }
    if (a == 192 && b == 168) {
      return false; // 192.168.0.0/16 private
    }
    if (a == 198 && (b == 18 || b == 19)) {
      return false; // 198.18.0.0/15 benchmarking
    }
    if (a == 198 && b == 51 && c == 100) {
      return false; // 198.51.100.0/24 TEST-NET-2
    }
    if (a == 203 && b == 0 && c == 113) {
      return false; // 203.0.113.0/24 TEST-NET-3
    }
    if (a >= 224) {
      return false; // 224.0.0.0/4 multicast and 240.0.0.0/4 reserved
    }
    return true;
  }

  private static byte[] readBounded(InputStream is, int maxBytes) throws IOException {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    byte[] buffer = new byte[4096];
    int read;
    while ((read = is.read(buffer)) > 0) {
      if (baos.size() + read > maxBytes) {
        throw new IOException("Imported resource exceeds maximum size of "
            + maxBytes + " bytes");
      }
      baos.write(buffer, 0, read);
    }
    return baos.toByteArray();
  }
}
