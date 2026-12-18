// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2019-2022 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.simple.components;

import org.pepstock.charba.client.AbstractChart;
import org.pepstock.charba.client.configuration.CartesianLinearAxis;
import org.pepstock.charba.client.configuration.CartesianScaleLabel;
import org.pepstock.charba.client.data.Dataset;

/**
 * Base class for Chart view classes that have an axis.
 * @param <C>  Parameter of the Chart class to use on class extensions
 */
@SuppressWarnings({"MemberName"})
public abstract class MockAxisChartView<
    D extends Dataset,
    C extends AbstractChart<D>,
    V extends MockAxisChartView<D, C, V>> extends MockChartView<D, C, V> {
  protected CartesianLinearAxis xAxis;
  protected CartesianLinearAxis yAxis;

  protected String[] labels = new String[0];

  @Override
  protected void initializeDefaultSettings() {
    super.initializeDefaultSettings();

    // Construct an x and a y axis to be able to modify properties
    // of the two Axis.
    xAxis = new CartesianLinearAxis(chartWidget);
    yAxis = new CartesianLinearAxis(chartWidget);

    // Set fixed step size of the x and y axis to 1.
    xAxis.getTicks().setStepSize(1);
    yAxis.getTicks().setStepSize(1);
  }

  /**
   * Enables or disables the Chart grid.
   *
   * @param enabled Indicates whether the grid should be enabled.
   */
  public void setGridEnabled(boolean enabled) {
    xAxis.getGrideLines().setDisplay(enabled);
    yAxis.getGrideLines().setDisplay(enabled);
  }

  /**
   * Sets the title shown below the X axis. An empty string hides the title.
   *
   * @param text the X axis title
   */
  public void setXAxisLabel(String text) {
    setScaleLabel(getXScaleLabel(), text);
  }

  /**
   * Sets the title shown next to the Y axis. An empty string hides the title.
   *
   * @param text the Y axis title
   */
  public void setYAxisLabel(String text) {
    setScaleLabel(yAxis.getScaleLabel(), text);
  }

  /**
   * Returns the scale label of the axis that is used as the X axis of the Chart.
   *
   * @return the X axis scale label
   */
  protected CartesianScaleLabel getXScaleLabel() {
    return xAxis.getScaleLabel();
  }

  private static void setScaleLabel(CartesianScaleLabel scaleLabel, String text) {
    boolean display = text != null && !text.isEmpty();
    scaleLabel.setDisplay(display);
    scaleLabel.setLabelString(display ? text : "");
  }

  /**
   * Updates the custom X axis Labels of the Chart View.
   *
   * @param labels New Array of custom X Axis labels
   */
  public void updateLabels(String[] labels) {
    this.labels = labels;
  }
}
