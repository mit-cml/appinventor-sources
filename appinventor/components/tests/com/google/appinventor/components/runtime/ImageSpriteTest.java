// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import static org.junit.Assert.assertEquals;

import com.google.appinventor.components.runtime.shadows.ShadowEventDispatcher;
import com.google.appinventor.components.runtime.util.ErrorMessages;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests {@link ImageSprite#MarkOrigin(String)}.
 */
public class ImageSpriteTest extends RobolectricTestBase {

  private ImageSprite sprite;

  @Before
  @Override
  public void setUp() {
    super.setUp();
    Canvas canvas = new Canvas(getForm());
    sprite = new ImageSprite(canvas);
  }

  @Test
  public void testMarkOriginStandardFormat() {
    sprite.MarkOrigin("(0.5, 0.5)");
    assertEquals(0.5, sprite.OriginX(), 1e-9);
    assertEquals(0.5, sprite.OriginY(), 1e-9);
  }

  @Test
  public void testMarkOriginWithoutSpaceAfterComma() {
    sprite.MarkOrigin("(0.5,1)");
    assertEquals(0.5, sprite.OriginX(), 1e-9);
    assertEquals(1.0, sprite.OriginY(), 1e-9);

    sprite.MarkOrigin("(0.25,0.75)");
    assertEquals(0.25, sprite.OriginX(), 1e-9);
    assertEquals(0.75, sprite.OriginY(), 1e-9);
  }

  @Test
  public void testMarkOriginWithoutParentheses() {
    sprite.MarkOrigin("0.5, 0.5");
    assertEquals(0.5, sprite.OriginX(), 1e-9);
    assertEquals(0.5, sprite.OriginY(), 1e-9);

    sprite.MarkOrigin("0.2,0.8");
    assertEquals(0.2, sprite.OriginX(), 1e-9);
    assertEquals(0.8, sprite.OriginY(), 1e-9);
  }

  @Test
  public void testMarkOriginInvalidInputsPreservePreviousOriginAndDispatchError() {
    sprite.MarkOrigin("(0.4, 0.6)");

    ShadowEventDispatcher.clearEvents();
    sprite.MarkOrigin("");
    ShadowEventDispatcher.assertErrorOccurred(
        ErrorMessages.ERROR_INVALID_NUMBER_OF_VALUES_IN_POINT);

    ShadowEventDispatcher.clearEvents();
    sprite.MarkOrigin(null);
    ShadowEventDispatcher.assertErrorOccurred(ErrorMessages.ERROR_INVALID_POINT);

    ShadowEventDispatcher.clearEvents();
    sprite.MarkOrigin("abc");
    ShadowEventDispatcher.assertErrorOccurred(
        ErrorMessages.ERROR_INVALID_NUMBER_OF_VALUES_IN_POINT);

    ShadowEventDispatcher.clearEvents();
    sprite.MarkOrigin("(0.5)");
    ShadowEventDispatcher.assertErrorOccurred(
        ErrorMessages.ERROR_INVALID_NUMBER_OF_VALUES_IN_POINT);

    ShadowEventDispatcher.clearEvents();
    sprite.MarkOrigin("(0.5,)");
    ShadowEventDispatcher.assertErrorOccurred(ErrorMessages.ERROR_INVALID_POINT);

    ShadowEventDispatcher.clearEvents();
    sprite.MarkOrigin("(0.5, 0.5, 0.5)");
    ShadowEventDispatcher.assertErrorOccurred(
        ErrorMessages.ERROR_INVALID_NUMBER_OF_VALUES_IN_POINT);

    assertEquals(0.4, sprite.OriginX(), 1e-9);
    assertEquals(0.6, sprite.OriginY(), 1e-9);
  }
}
