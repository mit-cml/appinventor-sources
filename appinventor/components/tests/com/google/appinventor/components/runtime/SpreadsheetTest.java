// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import static org.junit.Assert.assertEquals;

import com.google.appinventor.components.runtime.util.YailList;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the Spreadsheet component.
 */
public class SpreadsheetTest extends RobolectricTestBase {
  private static final int COLUMN_COUNT = 28;

  private Spreadsheet spreadsheet;

  @Before
  public void setUp() {
    super.setUp();
    spreadsheet = new Spreadsheet(getForm());
    loadSheet();
  }

  /**
   * Fills the component with a sheet of 28 columns (A to AB). Each column
   * holds a header "headerN" and one value "valueN", where N is the 0-based
   * column index.
   */
  private void loadSheet() {
    List<String> headers = new ArrayList<>();
    List<String> values = new ArrayList<>();
    for (int i = 0; i < COLUMN_COUNT; i++) {
      headers.add("header" + i);
      values.add("value" + i);
    }
    YailList rows = YailList.makeList(Arrays.asList(
        YailList.makeList(headers), YailList.makeList(values)));
    try {
      Method updateColumns = Spreadsheet.class.getDeclaredMethod("updateColumns", YailList.class);
      updateColumns.setAccessible(true);
      updateColumns.invoke(spreadsheet, rows);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }

  private YailList getColumn(String reference) {
    YailList result = spreadsheet.getColumns(YailList.makeList(Arrays.asList(reference)), false);
    return (YailList) result.getObject(0);
  }

  private void assertColumn(String reference, int expectedIndex) {
    YailList column = getColumn(reference);
    assertEquals("Column " + reference, "header" + expectedIndex, column.getString(0));
    assertEquals("Column " + reference, "value" + expectedIndex, column.getString(1));
  }

  @Test
  public void testGetColumnsSingleLetter() {
    assertColumn("A", 0);
    assertColumn("B", 1);
    assertColumn("Z", 25);
  }

  @Test
  public void testGetColumnsTwoLetters() {
    assertColumn("AA", 26);
    assertColumn("AB", 27);
  }

  @Test
  public void testGetColumnsPastLastColumn() {
    assertEquals(0, getColumn("AC").size());
    assertEquals(0, getColumn("BA").size());
  }

  @Test
  public void testGetColumnsEmptyReference() {
    assertEquals(0, getColumn("").size());
  }

  @Test
  public void testGetColumnsNotALetter() {
    assertEquals(0, getColumn("1").size());
  }

  @Test
  public void testGetColumnsUseHeaders() {
    YailList column = (YailList) spreadsheet.getColumns(
        YailList.makeList(Arrays.asList("header27")), true).getObject(0);
    assertEquals("value27", column.getString(1));
  }
}
