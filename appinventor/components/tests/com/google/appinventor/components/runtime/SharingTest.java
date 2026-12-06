// -*- mode: java; c-basic-offset: 2; -*-
// Copyright © 2026 Massachusetts Institute of Technology, All rights reserved.
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import com.google.appinventor.components.runtime.shadows.ShadowEventDispatcher;
import com.google.appinventor.components.runtime.util.ErrorMessages;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the Sharing component.
 */
public class SharingTest extends RobolectricTestBase {

  private static final String MISSING_FILE = "/sharing-test-file-that-does-not-exist.png";

  private Sharing sharing;

  @Before
  public void setUp() {
    super.setUp();
    sharing = new Sharing(getForm());
  }

  @Test
  public void testShareFileReportsCorrectMethodName() {
    sharing.ShareFile(MISSING_FILE);

    assertErrorOccurred("ShareFile");
  }

  @Test
  public void testShareFileWithMessageReportsCorrectMethodName() {
    sharing.ShareFileWithMessage(MISSING_FILE, "message");

    assertErrorOccurred("ShareFileWithMessage");
  }

  @Test
  public void testShareFileWithEmptyMessageReportsCorrectMethodName() {
    sharing.ShareFileWithMessage(MISSING_FILE, "");

    assertErrorOccurred("ShareFileWithMessage");
  }

  private void assertErrorOccurred(String methodName) {
    String file = "file://" + MISSING_FILE;
    ShadowEventDispatcher.assertEventFired(getForm(), "ErrorOccurred", sharing, methodName,
        ErrorMessages.ERROR_FILE_NOT_FOUND_FOR_SHARING,
        ErrorMessages.formatMessage(ErrorMessages.ERROR_FILE_NOT_FOUND_FOR_SHARING,
            new Object[] {file}));
  }
}
