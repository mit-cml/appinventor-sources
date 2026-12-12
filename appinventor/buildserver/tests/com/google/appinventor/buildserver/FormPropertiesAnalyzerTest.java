// -*- mode: java; c-basic-offset: 2; -*-
// Copyright © 2019 Massachusetts Institute of Technology, All rights reserved.
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.buildserver;

import org.codehaus.jettison.json.JSONObject;
import org.junit.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class FormPropertiesAnalyzerTest {

  private static final String TEST_DATA =
      "#|\n$JSON\n{\"Properties\":{\"$Type\":\"Form\",\"$Components\":[]}}\n|#\n";

  private static final String BLOCKS_TEST_DATA =
        "{"
      +   "\"blocks\": {"
      +     "\"blocks\": ["
      +       "{"
      +         "\"type\": \"component_event\","
      +         "\"extraState\": {"
      +           "\"component_type\": \"Button\","
      +           "\"event_name\": \"Click\""
      +         "},"
      +         "\"inputs\": {"
      +           "\"DO\": {"
      +             "\"block\": {"
      +               "\"type\": \"component_method\","
      +               "\"extraState\": {"
      +                 "\"component_type\": \"Notifier\","
      +                 "\"method_name\": \"ShowAlert\""
      +               "},"
      +               "\"inputs\": {"
      +                 "\"ARG0\": {"
      +                   "\"block\": {"
      +                     "\"type\": \"component_set_get\","
      +                     "\"extraState\": {"
      +                       "\"component_type\": \"Button\","
      +                       "\"property_name\": \"Text\""
      +                     "}"
      +                   "}"
      +                 "}"
      +               "}"
      +             "}"
      +           "}"
      +         "}"
      +       "},"
      +       "{"
      +         "\"type\": \"helpers_dropdown\","
      +         "\"extraState\": {"
      +           "\"key\": \"Permission\""
      +         "},"
      +         "\"fields\": {"
      +           "\"OPTION\": \"Camera\""
      +         "}"
      +       "},"
      +       "{"
      +         "\"type\": \"helpers_dropdown\","
      +         "\"extraState\": {"
      +           "\"key\": \"FileScope\""
      +         "},"
      +         "\"fields\": {"
      +           "\"OPTION\": \"Shared\""
      +         "}"
      +       "}"
      +     "]"
      +   "}"
      + "}";

  @Test
  public void testParseSourceFileValid() {
    JSONObject data = FormPropertiesAnalyzer.parseSourceFile(TEST_DATA);
    assertNotNull(data.optJSONObject("Properties"));
  }

  @Test(expected = IllegalArgumentException.class)
  public void testParseSourceFileMissingHeader() {
    FormPropertiesAnalyzer.parseSourceFile("\n|#\n");
  }

  @Test(expected = IllegalArgumentException.class)
  public void testParseSourceFileMissingFooter() {
    FormPropertiesAnalyzer.parseSourceFile("#|\n$JSON\n");
  }

  @Test(expected = IllegalArgumentException.class)
  public void testParseSourceFileInvalidJSON() {
    FormPropertiesAnalyzer.parseSourceFile("#|\n$JSON\n{]\n|#\n");
  }

  @Test
  public void testParseSourceFileWindowsLineEndings() {
    JSONObject data = FormPropertiesAnalyzer.parseSourceFile(TEST_DATA.replaceAll("\n", "\r\n"));
    assertNotNull(data.optJSONObject("Properties"));
  }

  @Test
  public void testGetComponentTypesFromFormFile() {
    Set<String> result = FormPropertiesAnalyzer.getComponentTypesFromFormFile(TEST_DATA);
    assertEquals(1, result.size());
    assertTrue(result.contains("Form"));
  }

  @Test(expected = IllegalArgumentException.class)
  public void testGetComponentTypesFromFormFileThrows() {
    FormPropertiesAnalyzer.getComponentTypesFromFormFile("#|\n$JSON\n{}\n|$\n");
  }

  @Test
  public void testComponentBlocksExtractor() {
    FormPropertiesAnalyzer.ComponentBlocksExtractor extractor =
        new FormPropertiesAnalyzer.ComponentBlocksExtractor();
    FormPropertiesAnalyzer.analyzeBlocks(BLOCKS_TEST_DATA, extractor);
    Map<String, Set<String>> result = extractor.getResult();
    assertEquals(2, result.size());
    assertEquals(2, result.get("Button").size());
    assertTrue(result.get("Button").contains("Click"));
    assertTrue(result.get("Button").contains("Text"));
    assertEquals(1, result.get("Notifier").size());
    assertTrue(result.get("Notifier").contains("ShowAlert"));
  }

  @Test
  public void testPermissionBlockExtractor() {
    FormPropertiesAnalyzer.PermissionBlockExtractor extractor =
        new FormPropertiesAnalyzer.PermissionBlockExtractor();
    FormPropertiesAnalyzer.analyzeBlocks(BLOCKS_TEST_DATA, extractor);
    Set<String> result = extractor.getResult();
    assertEquals(1, result.size());
    assertTrue(result.contains("android.permission.CAMERA"));
  }

  @Test
  public void testScopeBlockExtractor() {
    FormPropertiesAnalyzer.ScopeBlockExtractor extractor =
        new FormPropertiesAnalyzer.ScopeBlockExtractor();
    FormPropertiesAnalyzer.analyzeBlocks(BLOCKS_TEST_DATA, extractor);
    Set<String> result = extractor.getResult();
    assertEquals(1, result.size());
    assertTrue(result.contains("Shared"));
  }
}
