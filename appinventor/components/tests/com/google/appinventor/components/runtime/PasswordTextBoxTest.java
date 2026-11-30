// -*- mode: java; c-basic-offset: 2; -*-
// Copyright © 2026 Massachusetts Institute of Technology, All rights reserved.
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.widget.EditText;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for {@link PasswordTextBox}.
 */
public class PasswordTextBoxTest extends RobolectricTestBase {

  private PasswordTextBox passwordTextBox;
  private EditText editText;

  @Before
  public void setUp() {
    super.setUp();
    passwordTextBox = new PasswordTextBox(getForm());
    editText = (EditText) passwordTextBox.getView();
  }

  @Test
  public void testDefaultState() {
    assertFalse(passwordTextBox.PasswordVisible());
    assertFalse(passwordTextBox.NumbersOnly());
    assertEquals(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD,
        editText.getInputType());
    assertTrue(editText.getTransformationMethod() instanceof PasswordTransformationMethod);
  }

  @Test
  public void testPasswordVisibleText() {
    passwordTextBox.PasswordVisible(true);
    assertTrue(passwordTextBox.PasswordVisible());
    assertEquals(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
        editText.getInputType());
    assertNull(editText.getTransformationMethod());

    passwordTextBox.PasswordVisible(false);
    assertFalse(passwordTextBox.PasswordVisible());
    assertEquals(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD,
        editText.getInputType());
    assertTrue(editText.getTransformationMethod() instanceof PasswordTransformationMethod);
  }

  @Test
  public void testNumbersOnlyHidden() {
    passwordTextBox.NumbersOnly(true);
    assertTrue(passwordTextBox.NumbersOnly());
    assertFalse(passwordTextBox.PasswordVisible());
    assertEquals(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD,
        editText.getInputType());
    assertTrue(editText.getTransformationMethod() instanceof PasswordTransformationMethod);
  }

  @Test
  public void testNumbersOnlyVisible() {
    passwordTextBox.NumbersOnly(true);
    passwordTextBox.PasswordVisible(true);
    assertTrue(passwordTextBox.NumbersOnly());
    assertTrue(passwordTextBox.PasswordVisible());
    assertEquals(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_NORMAL,
        editText.getInputType());
    assertNull(editText.getTransformationMethod());

    passwordTextBox.PasswordVisible(false);
    assertFalse(passwordTextBox.PasswordVisible());
    assertEquals(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD,
        editText.getInputType());
    assertTrue(editText.getTransformationMethod() instanceof PasswordTransformationMethod);
  }

  @Test
  public void testToggleNumbersOnlyWhileVisible() {
    passwordTextBox.PasswordVisible(true);
    assertNull(editText.getTransformationMethod());

    passwordTextBox.NumbersOnly(true);
    assertEquals(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_NORMAL,
        editText.getInputType());
    assertNull(editText.getTransformationMethod());

    passwordTextBox.NumbersOnly(false);
    assertEquals(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
        editText.getInputType());
    assertNull(editText.getTransformationMethod());
  }
}
