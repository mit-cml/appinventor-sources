// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2025 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.buildserver.tasks.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.appinventor.buildserver.Project;
import com.google.appinventor.buildserver.Reporter;
import com.google.appinventor.buildserver.context.AndroidCompilerContext;
import com.google.appinventor.buildserver.context.CompilerContext;
import com.google.appinventor.buildserver.tasks.common.ReadBuildInfo;
import com.google.appinventor.buildserver.util.PermissionConstraint;
import com.google.appinventor.buildserver.util.ProjectUtils;
import com.google.appinventor.common.testutils.TestUtils;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;
import org.apache.commons.io.FileUtils;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

public class CreateManifestTest {
  private static final String HELLO_PURR_TEMPLATE =
      TestUtils.windowsToUnix(TestUtils.APP_INVENTOR_ROOT_DIR)
          + "/appengine/war/templates/HelloPurr/HelloPurr.zip";
  private static final String WRITE_EXTERNAL_STORAGE =
      "android.permission.WRITE_EXTERNAL_STORAGE";

  private static Project project;
  private static File projectRoot;
  private CompilerContext.Builder<?, ?> builder;

  @BeforeClass
  public static void setUpProject() throws IOException {
    projectRoot = ProjectUtils.createNewTempDir();
    ProjectUtils.extractProjectFiles(new ZipFile(HELLO_PURR_TEMPLATE), projectRoot);
    project = ProjectUtils.getProjectProperties(projectRoot);
  }

  @AfterClass
  public static void cleanUpProject() throws IOException {
    FileUtils.deleteQuietly(new File(projectRoot.getCanonicalPath()));
  }

  @Before
  public void setUp() {
    builder = new CompilerContext.Builder<>(project, "apk")
        .withClass(AndroidCompilerContext.class)
        .withBlocks(Collections.<String, Set<String>>emptyMap())
        .withCache(null)
        .withCompanion(false)
        .withDangerousPermissions(false)
        .withEmulator(false)
        .withFormOrientations(Collections.singletonMap("Screen1", "portrait"))
        .withBlockPermissions(Collections.<String>emptySet())
        .withRam(2048)
        .withReporter(new Reporter(null))
        .withKeystore("test.keystore")
        .withTypes(Collections.<String>emptySet());
  }

  @Test
  public void testExtensionMaxSdkVersionIsMerged() throws IOException {
    assertWriteExternalStorageMaxSdkVersion(18, 18);
  }

  @Test
  public void testWriteExternalStorageMaxSdkVersionIsCapped() throws IOException {
    assertWriteExternalStorageMaxSdkVersion(31, 29);
  }

  private void assertWriteExternalStorageMaxSdkVersion(int extensionMax, int expectedMax)
      throws IOException {
    AndroidCompilerContext context = (AndroidCompilerContext) builder.build();
    new ReadBuildInfo().execute(context);
    context.setSimpleCompTypes(Collections.<String>emptySet());
    context.getComponentInfo().getPermissionsNeeded()
        .put("Extension", Sets.newHashSet(WRITE_EXTERNAL_STORAGE));

    Map<String, Set<PermissionConstraint<?>>> extensionConstraints = Maps.newHashMap();
    extensionConstraints.put(WRITE_EXTERNAL_STORAGE, Sets.newHashSet(
        new PermissionConstraint<>(WRITE_EXTERNAL_STORAGE, "maxSdkVersion", extensionMax)));
    context.getComponentInfo().getPermissionConstraintsNeeded()
        .put("Extension", extensionConstraints);

    new CreateManifest().execute(context);

    String manifest = new String(
        Files.readAllBytes(context.getPaths().getManifest().toPath()), StandardCharsets.UTF_8);
    assertEquals(1, countOccurrences(manifest, "android:maxSdkVersion="));
    assertTrue("Expected maxSdkVersion " + expectedMax + " in manifest: " + manifest,
        manifest.contains("android:maxSdkVersion=\"" + expectedMax + "\""));
  }

  private int countOccurrences(String value, String target) {
    int count = 0;
    int index = 0;
    while ((index = value.indexOf(target, index)) != -1) {
      count++;
      index += target.length();
    }
    return count;
  }
}
