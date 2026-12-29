// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.buildserver.tasks.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.appinventor.buildserver.Project;
import com.google.appinventor.buildserver.Reporter;
import com.google.appinventor.buildserver.context.AndroidCompilerContext;
import com.google.appinventor.buildserver.context.AndroidPaths;
import com.google.appinventor.buildserver.context.CompilerContext;
import com.google.appinventor.buildserver.util.PermissionConstraint;
import com.google.common.collect.Sets;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Tests the {@link CreateManifest} class.
 */
public class CreateManifestTest {
  private static final String WRITE_EXTERNAL_STORAGE =
      "android.permission.WRITE_EXTERNAL_STORAGE";
  private static final String EXTENSION = "com.example.TestExtension";
  private static final String OTHER_EXTENSION = "com.example.OtherExtension";

  @Rule
  public TemporaryFolder tempFolder = new TemporaryFolder();

  @Test
  public void testDefaultWriteStorageCap() throws Exception {
    AndroidCompilerContext context = makeContext("App");
    needWriteStorage(context, EXTENSION);
    assertEquals("29", writeStorageMaxSdk(context));
  }

  @Test
  public void testExtensionCapBelowDefault() throws Exception {
    // Other components may still need the permission up to API 29, so the higher cap wins.
    AndroidCompilerContext context = makeContext("App");
    needWriteStorage(context, EXTENSION, 18);
    assertEquals("29", writeStorageMaxSdk(context));
  }

  @Test
  public void testExtensionCapEqualToDefault() throws Exception {
    AndroidCompilerContext context = makeContext("App");
    needWriteStorage(context, EXTENSION, 29);
    assertEquals("29", writeStorageMaxSdk(context));
  }

  @Test
  public void testHighestExtensionCapWins() throws Exception {
    AndroidCompilerContext context = makeContext("App");
    needWriteStorage(context, EXTENSION, 18);
    needWriteStorage(context, OTHER_EXTENSION, 32);
    assertEquals("32", writeStorageMaxSdk(context));
  }

  @Test
  public void testLegacyFileScopeHasNoDefaultCap() throws Exception {
    AndroidCompilerContext context = makeContext("Legacy");
    needWriteStorage(context, EXTENSION);
    assertEquals("", writeStorageMaxSdk(context));
  }

  private AndroidCompilerContext makeContext(String fileScope) throws Exception {
    Properties properties = new Properties();
    properties.setProperty("main", "com.example.app.Screen1");
    properties.setProperty("name", "App");
    properties.setProperty("source", "../src");
    properties.setProperty("build", "../build");
    properties.setProperty("defaultfilescope", fileScope);
    tempFolder.newFolder("src");
    tempFolder.newFolder("build");
    File projectFile = new File(tempFolder.newFolder("youngandroidproject"), "project.properties");
    try (OutputStream out = new FileOutputStream(projectFile)) {
      properties.store(out, null);
    }

    return new CompilerContext.Builder<AndroidPaths, AndroidCompilerContext>(
        new Project(projectFile), "apk")
        .withClass(AndroidCompilerContext.class)
        .withTypes(Collections.<String>emptySet())
        .withBlocks(Collections.<String, Set<String>>emptyMap())
        .withFormOrientations(Collections.<String, String>emptyMap())
        .withReporter(new Reporter(null))
        .withKeystore("test.keystore")
        .build();
  }

  private static void needWriteStorage(AndroidCompilerContext context, String type) {
    context.getComponentInfo().getPermissionsNeeded()
        .put(type, Sets.newHashSet(WRITE_EXTERNAL_STORAGE));
  }

  private static void needWriteStorage(AndroidCompilerContext context, String type, int maxSdk) {
    needWriteStorage(context, type);
    Map<String, Set<PermissionConstraint<?>>> constraints = new HashMap<>();
    constraints.put(WRITE_EXTERNAL_STORAGE, Collections.<PermissionConstraint<?>>singleton(
        new PermissionConstraint<>(WRITE_EXTERNAL_STORAGE, "maxSdkVersion", maxSdk)));
    context.getComponentInfo().getPermissionConstraintsNeeded().put(type, constraints);
  }

  /**
   * Creates the manifest and returns the maxSdkVersion of WRITE_EXTERNAL_STORAGE, or an empty
   * string if it has none. Parsing fails if the manifest is not well-formed XML.
   */
  private static String writeStorageMaxSdk(AndroidCompilerContext context) throws Exception {
    assertTrue(new CreateManifest().execute(context).isSuccess());
    Document manifest = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(context.getPaths().getManifest());
    NodeList permissions = manifest.getElementsByTagName("uses-permission");
    for (int i = 0; i < permissions.getLength(); i++) {
      Element permission = (Element) permissions.item(i);
      if (WRITE_EXTERNAL_STORAGE.equals(permission.getAttribute("android:name"))) {
        return permission.getAttribute("android:maxSdkVersion");
      }
    }
    throw new AssertionError("WRITE_EXTERNAL_STORAGE is missing from the manifest");
  }
}
