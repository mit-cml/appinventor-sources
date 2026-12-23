// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import com.google.appinventor.components.runtime.errors.YailRuntimeError;
import org.junit.Test;

/**
 * Tests for {@link YailMatrix}.
 */
public class YailMatrixTest {

  private static final double EPS = 1e-9;

  @Test
  public void testInversePermutationMatrix() {
    YailMatrix m = new YailMatrix(2, 2, new double[][] {
      {0.0, 1.0},
      {1.0, 0.0}
    });
    YailMatrix inv = YailMatrix.inverse(m);
    assertEquals(0.0, inv.getCell(1, 1), EPS);
    assertEquals(1.0, inv.getCell(1, 2), EPS);
    assertEquals(1.0, inv.getCell(2, 1), EPS);
    assertEquals(0.0, inv.getCell(2, 2), EPS);
  }

  @Test
  public void testInverseZeroDiagonalScaled() {
    YailMatrix m = new YailMatrix(2, 2, new double[][] {
      {0.0, 2.0},
      {4.0, 0.0}
    });
    YailMatrix inv = YailMatrix.inverse(m);
    assertEquals(0.0, inv.getCell(1, 1), EPS);
    assertEquals(0.25, inv.getCell(1, 2), EPS);
    assertEquals(0.5, inv.getCell(2, 1), EPS);
    assertEquals(0.0, inv.getCell(2, 2), EPS);
  }

  @Test
  public void testInverseZeroPivotMidElimination() {
    // Eliminating column 0 makes aug[1][1] == 0, requiring row swap with row 2.
    YailMatrix m = new YailMatrix(3, 3, new double[][] {
      {1.0, 1.0, 0.0},
      {1.0, 1.0, 1.0},
      {0.0, 1.0, 0.0}
    });
    YailMatrix inv = YailMatrix.inverse(m);
    YailMatrix prod = YailMatrix.multiply(m, inv);
    for (int i = 1; i <= 3; i++) {
      for (int j = 1; j <= 3; j++) {
        assertEquals(i == j ? 1.0 : 0.0, prod.getCell(i, j), EPS);
      }
    }
  }

  @Test
  public void testInverseSingularThrows() {
    YailMatrix singular = new YailMatrix(2, 2, new double[][] {
      {1.0, 2.0},
      {2.0, 4.0}
    });
    try {
      YailMatrix.inverse(singular);
      fail("Expected YailRuntimeError for singular matrix");
    } catch (YailRuntimeError e) {
      assertEquals("Matrix is not invertible", e.getMessage());
    }
  }
}
