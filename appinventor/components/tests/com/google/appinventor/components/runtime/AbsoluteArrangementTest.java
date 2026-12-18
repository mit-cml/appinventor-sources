// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup.MarginLayoutParams;
import android.widget.RelativeLayout;

import com.google.appinventor.components.common.ComponentConstants;
import com.google.appinventor.components.runtime.util.ViewUtil;

import org.junit.Before;
import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowMessageQueue;

/**
 * Tests positioning of children in an {@link AbsoluteArrangement}. Negative Left/Top values,
 * including -1, are real positions; only {@link ComponentConstants#DEFAULT_X_Y} means unset.
 * The iOS runtime has matching tests in AbsoluteArrangementTests.swift.
 */
@Config(shadows = {ShadowMessageQueue.class})
public class AbsoluteArrangementTest extends RobolectricTestBase {

  private static final int SCREEN_WIDTH = 360;
  private static final int SCREEN_HEIGHT = 800;

  private Label label;
  private AbsoluteArrangement arrangement;
  private Button button;

  private void layOutLabelArrangementButton(int arrangementHeight) {
    label = new Label(getForm());
    label.Text("Text for Label1");
    arrangement = new AbsoluteArrangement(getForm());
    arrangement.Height(arrangementHeight);
    button = new Button(getForm());
    button.Text("Text for Button1");
    runAllEvents();

    ViewGroup screen = (ViewGroup) arrangement.getView().getParent();
    screen.measure(
        View.MeasureSpec.makeMeasureSpec(SCREEN_WIDTH, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(SCREEN_HEIGHT, View.MeasureSpec.EXACTLY));
    screen.layout(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);
  }

  private Button placedButton(int left, int top) {
    // RelativeLayout adds a child from a posted runnable and re-posts while the child's
    // position is unset. Pause the scheduler until Left/Top are set, as the generated app does
    // when it sets designer properties right after creating the component.
    Robolectric.getForegroundThreadScheduler().pause();
    Button button = new Button(arrangement);
    button.Left(left);
    button.Top(top);
    Robolectric.getForegroundThreadScheduler().unPause();
    runAllEvents();
    return button;
  }

  private void assertPosition(Button button, int left, int top) {
    View view = button.getView();
    assertSame(arrangement.getView(), view.getParent());
    RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) view.getLayoutParams();
    assertEquals(ViewUtil.calculatePixels(view, left), params.leftMargin);
    assertEquals(ViewUtil.calculatePixels(view, top), params.topMargin);
  }

  /** The y coordinate where the next stacked view starts: the view's bottom plus its margin. */
  private static int nextTop(View view) {
    MarginLayoutParams params = (MarginLayoutParams) view.getLayoutParams();
    return view.getBottom() + params.bottomMargin;
  }

  /** The y coordinate where the view's box starts, including its top margin. */
  private static int boxTop(View view) {
    MarginLayoutParams params = (MarginLayoutParams) view.getLayoutParams();
    return view.getTop() - params.topMargin;
  }

  @Before
  public void setUp() {
    super.setUp();
    arrangement = new AbsoluteArrangement(getForm());
    arrangement.Width(300);
    arrangement.Height(200);
  }

  @Test
  public void testFillParentHeightFillsScreen() {
    layOutLabelArrangementButton(Component.LENGTH_FILL_PARENT);

    View arrangementView = arrangement.getView();
    View buttonView = button.getView();
    // Components stay stacked in order, with no gaps from the leftover space.
    assertEquals(nextTop(label.getView()), boxTop(arrangementView));
    assertEquals(nextTop(arrangementView), boxTop(buttonView));
    // The arrangement takes the leftover height and the button ends at the bottom of the screen.
    assertEquals(SCREEN_HEIGHT, nextTop(buttonView));
    assertTrue(arrangementView.getHeight() > SCREEN_HEIGHT / 2);
  }

  @Test
  public void testAutomaticHeightKeepsPreferredSize() {
    layOutLabelArrangementButton(Component.LENGTH_PREFERRED);

    View arrangementView = arrangement.getView();
    assertEquals(ComponentConstants.EMPTY_HV_ARRANGEMENT_HEIGHT, arrangementView.getHeight());
    assertEquals(nextTop(label.getView()), boxTop(arrangementView));
    assertEquals(nextTop(arrangementView), boxTop(button.getView()));
  }

  @Test
  public void testPositionIsUnsetByDefault() {
    Robolectric.getForegroundThreadScheduler().pause();
    Button button = new Button(arrangement);
    assertEquals(ComponentConstants.DEFAULT_X_Y, button.Left());
    assertEquals(ComponentConstants.DEFAULT_X_Y, button.Top());
  }

  @Test
  public void testPositivePosition() {
    assertPosition(placedButton(20, 30), 20, 30);
  }

  @Test
  public void testNegativeLeftIsHonored() {
    assertPosition(placedButton(-40, 10), -40, 10);
  }

  @Test
  public void testNegativeTopKeepsLeft() {
    assertPosition(placedButton(150, -15), 150, -15);
  }

  @Test
  public void testMinusOneIsARealPosition() {
    assertPosition(placedButton(-1, 120), -1, 120);
  }

  @Test
  public void testMovingToNegativePosition() {
    Button button = placedButton(20, 30);
    button.Left(-25);
    button.Top(-5);
    runAllEvents();
    assertPosition(button, -25, -5);
  }
}
