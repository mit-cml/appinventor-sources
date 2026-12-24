// -*- mode: java; c-basic-offset: 2; -*-
// Copyright © 2026 Massachusetts Institute of Technology, All rights reserved.
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.content.res.ColorStateList;
import android.widget.ProgressBar;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * Test class for LinearProgress component.
 */
public class LinearProgressTest extends RobolectricTestBase {

  private LinearProgress linearProgress;
  private ProgressBar progressBar;

  @Before
  public void setUp() {
    super.setUp();
    linearProgress = new LinearProgress(getForm());
    progressBar = linearProgress.getView();
  }

  @Test
  public void testProgressColorUsesProgressTintWithoutColorFilter() {
    linearProgress.ProgressColor(Component.COLOR_RED);

    assertEquals(Component.COLOR_RED, linearProgress.ProgressColor());
    ColorStateList tintList = progressBar.getProgressTintList();
    assertNotNull(tintList);
    assertEquals(Component.COLOR_RED, tintList.getDefaultColor());
    assertNull(progressBar.getProgressDrawable().getColorFilter());
  }

  @Test
  public void testIndeterminateColorDoesNotOverwriteProgressTint() {
    linearProgress.ProgressColor(Component.COLOR_RED);
    linearProgress.IndeterminateColor(Component.COLOR_GREEN);

    assertEquals(Component.COLOR_RED, linearProgress.ProgressColor());
    assertEquals(Component.COLOR_GREEN, linearProgress.IndeterminateColor());
    assertEquals(Component.COLOR_RED, progressBar.getProgressTintList().getDefaultColor());
    assertEquals(Component.COLOR_GREEN, progressBar.getIndeterminateTintList().getDefaultColor());
    assertNull(progressBar.getProgressDrawable().getColorFilter());
  }
}
