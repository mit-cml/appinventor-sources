// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2017-2020 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.util;

import static android.graphics.PorterDuff.Mode.MULTIPLY;
import static android.graphics.PorterDuff.Mode.SRC_IN;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.widget.ImageViewCompat;
import java.util.LinkedList;
import java.util.Queue;

public final class ImageViewUtil {

  /**
   * We will determine when this class is first referenced whether we can update the color of
   * the menu button. If true, we will attempt to update. Otherwise, the button will get out of
   * sync, but this will only happen in the companion so it shouldn't be too much of a problem.
   */
  private ImageViewUtil() {}

  public static void setMenuButtonColor(Activity activity, int color) {
    // Resource IDs are generated when packaging the app, after this library is compiled.
    int actionBarId = activity.getResources().getIdentifier(
        "action_bar", "id", activity.getPackageName());
    View actionBar = actionBarId == 0 ? null : activity.findViewById(actionBarId);
    if (actionBar instanceof Toolbar) {
      Toolbar toolbar = (Toolbar) actionBar;
      // The overflow button may not be attached when the title or theme is set.
      // Tint its drawable directly instead of searching for an arbitrary image view.
      Drawable icon = toolbar.getOverflowIcon();
      if (icon != null) {
        icon = DrawableCompat.wrap(icon).mutate();
        DrawableCompat.setTintMode(icon, SRC_IN);
        DrawableCompat.setTint(icon, color);
        toolbar.setOverflowIcon(icon);
      }
      return;
    }

    ColorStateList stateList = new ColorStateList(new int[][]{new int[]{}}, new int[]{color});
    ImageView view = findOverflowMenuView(activity);
    if (view != null) {
      ImageViewCompat.setImageTintMode(view, MULTIPLY);
      ImageViewCompat.setImageTintList(view, stateList);
    }
  }

  private static ImageView findOverflowMenuView(Activity activity) {
    ViewGroup vg = (ViewGroup) activity.getWindow().getDecorView();
    Queue<ViewGroup> children = new LinkedList<ViewGroup>();
    children.add(vg);
    while (children.size() > 0) {
      vg = children.poll();
      for (int i = 0; i < vg.getChildCount(); i++) {
        View child = vg.getChildAt(i);
        if (child instanceof ImageView) {
          return (ImageView) child;
        } else if (child instanceof ViewGroup) {
          children.add((ViewGroup) child);
        }
      }
    }
    return null;
  }
}
