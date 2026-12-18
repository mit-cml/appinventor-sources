package com.google.appinventor.components.runtime;

import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;
import android.widget.ImageView;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ImageTest extends RobolectricTestBase {

  @Test
  public void testAutomaticBoundsFitAvailableSpace() {
    Image image = new Image(getForm());
    ImageView imageView = (ImageView) image.getView();
    assertTrue(imageView.getAdjustViewBounds());

    Bitmap bitmap = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888);
    imageView.setImageDrawable(new BitmapDrawable(getForm().getResources(), bitmap));

    imageView.setAdjustViewBounds(false);
    measureWithinBounds(imageView, 100, 100);
    assertEquals(100, imageView.getMeasuredWidth());
    assertEquals(100, imageView.getMeasuredHeight());

    imageView.setAdjustViewBounds(true);
    measureWithinBounds(imageView, 100, 100);
    assertEquals(100, imageView.getMeasuredWidth());
    assertEquals(50, imageView.getMeasuredHeight());
  }

  private void measureWithinBounds(ImageView imageView, int width, int height) {
    imageView.forceLayout();
    imageView.measure(
        View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.AT_MOST),
        View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.AT_MOST));
  }
}