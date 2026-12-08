// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import static com.google.appinventor.components.runtime.shadows.ShadowEventDispatcher.assertErrorOccurred;
import static com.google.appinventor.components.runtime.shadows.ShadowEventDispatcher.getArgumentsForEventFired;
import static org.junit.Assert.assertEquals;

import com.google.appinventor.components.runtime.util.ErrorMessages;
import org.junit.Before;
import org.junit.Test;

public class SharingTest extends RobolectricTestBase {
  private static final String MISSING_FILE = "file:///missing-share-file-for-test.txt";
  private Sharing sharing;

  @Before
  public void setUp() {
    super.setUp();
    sharing = new Sharing(getForm());
  }

  @Test
  public void testShareFileReportsItsMethodName() {
    sharing.ShareFile(MISSING_FILE);

    assertErrorOccurred(ErrorMessages.ERROR_FILE_NOT_FOUND_FOR_SHARING);
    assertEquals("ShareFile", getArgumentsForEventFired(getForm(), "ErrorOccurred")[1]);
  }

  @Test
  public void testShareFileWithMessageReportsItsMethodName() {
    sharing.ShareFileWithMessage(MISSING_FILE, "message");

    assertErrorOccurred(ErrorMessages.ERROR_FILE_NOT_FOUND_FOR_SHARING);
    assertEquals("ShareFileWithMessage",
        getArgumentsForEventFired(getForm(), "ErrorOccurred")[1]);
  }

  @Test
  public void testShareFileWithEmptyMessageReportsItsMethodName() {
    sharing.ShareFileWithMessage(MISSING_FILE, "");

    assertErrorOccurred(ErrorMessages.ERROR_FILE_NOT_FOUND_FOR_SHARING);
    assertEquals("ShareFileWithMessage",
        getArgumentsForEventFired(getForm(), "ErrorOccurred")[1]);
  }
}
