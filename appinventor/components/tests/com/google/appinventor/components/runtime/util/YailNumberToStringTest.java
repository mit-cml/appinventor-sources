// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Tests for {@link YailNumberToString}.
 */
public class YailNumberToStringTest {

  @Test
  public void testIntegerValuesInLongRange() {
    assertEquals("0", YailNumberToString.format(0.0));
    assertEquals("0", YailNumberToString.format(-0.0));
    assertEquals("42", YailNumberToString.format(42.0));
    assertEquals("-42", YailNumberToString.format(-42.0));
    assertEquals("1000000", YailNumberToString.format(1e6));
    assertEquals("10000000000", YailNumberToString.format(1e10));
    assertEquals("9223372036854774784", YailNumberToString.format(Math.nextDown(0x1.0p63)));
    assertEquals("-9223372036854775808", YailNumberToString.format(-0x1.0p63));
  }

  @Test
  public void testValuesOutsideLongRangeUseScientificNotation() {
    assertEquals("9.2234E18", YailNumberToString.format(0x1.0p63));
    assertEquals("-9.2234E18", YailNumberToString.format(Math.nextDown(-0x1.0p63)));
    assertEquals("1E20", YailNumberToString.format(1e20));
    assertEquals("-1E20", YailNumberToString.format(-1e20));
    assertEquals("1E30", YailNumberToString.format(1e30));
    assertEquals("1.7977E308", YailNumberToString.format(Double.MAX_VALUE));
    assertEquals("-1.7977E308", YailNumberToString.format(-Double.MAX_VALUE));
  }

  @Test
  public void testDecimalAndSpecialValues() {
    assertEquals("1.5", YailNumberToString.format(1.5));
    assertEquals("1E-7", YailNumberToString.format(1e-7));
    assertEquals("+infinity", YailNumberToString.format(Double.POSITIVE_INFINITY));
    assertEquals("-infinity", YailNumberToString.format(Double.NEGATIVE_INFINITY));
  }
}
