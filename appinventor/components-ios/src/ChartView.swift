// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright © 2022 Massachusetts Institute of Technology. All rights reserved.
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import DGCharts

open class ChartView {
  unowned let _chartComponent: Chart
  private let _workQueue = DispatchQueue(label: "Chart", qos: .userInitiated)
  private var _valueType: Int = 0
  
  var form: Form {
    return _chartComponent.form!
  }
  var chart: DGCharts.ChartViewBase?

  var data: DGCharts.ChartData?
  
  /*
  Chart value types
   */
  public static var CHART_VALUE_DECIMAL: Int = 0
  public static var CHART_VALUE_INTEGER: Int = 1
  public static var CHART_VALUE_DATE: Int = 2
  public static var CHART_VALUE_TIME: Int = 3

  public init(_ chartComponent: Chart) {
    _chartComponent = chartComponent
  }

  public var backgroundColor: UIColor? {
    get {
      return chart?.backgroundColor
    }
    set {
      chart?.backgroundColor = newValue
    }
  }

  public var cDescription: String? {
    get {
      return chart?.chartDescription.text
    }
    set {
      chart?.chartDescription.text = newValue
    }
  }

  public var legendEnabled: Bool? {
    get {
      return chart?.legend.enabled
    }
    set {
      chart?.legend.enabled = newValue!
    }
  }

  // Legend entries specified by the user, or nil to use the default Legend
  private var _customLegendEntries: [LegendEntry]? = nil

  /// Replaces the automatically generated Legend entries with the given entries.
  /// An empty array restores the default Legend.
  public func setCustomLegend(_ entries: [LegendEntry]) {
    _customLegendEntries = entries.isEmpty ? nil : entries
    updateLegend()
    chart?.notifyDataSetChanged()
  }

  /// Applies the custom Legend entries if specified, otherwise the default Legend.
  public func updateLegend() {
    if let entries = _customLegendEntries {
      chart?.legend.setCustom(entries: entries)
    } else {
      setDefaultLegend()
    }
  }

  /// Sets the default Legend of the chart type, computed from the data series.
  public func setDefaultLegend() {
    chart?.legend.resetCustom()
  }

  public func createChartModel() -> ChartDataModel {
    preconditionFailure("This method must be overridden")

  }

  public func getView() -> UIView {
    preconditionFailure("This method must be overridden")

  }

  public func initializeDefaultSettings() {
    // Center the Legend
    chart?.legend.horizontalAlignment = Legend.HorizontalAlignment.center
    chart?.legend.wordWrapEnabled = true // Wrap Legend entries in case of many entries
  }

  /*
   Refreshes the Chart View to react to styling changes
   */

  public func refresh() {
    self.chart?.data?.calcMinMax()
    self.chart?.notifyDataSetChanged()
  }

  public func refresh(model: ChartDataModel) {
    let refreshTask : RefreshTask = RefreshTask(self, model.chartEntries)
    let dataset : ChartDataSet = model.dataset ?? ChartDataSet()
    dataset.drawValuesEnabled = true
    refreshTask.onPostExecute(result: model) // how to do execute
  }

  public func refresh(model: ChartDataModel, entries: Array<DGCharts.ChartDataEntry>) {
    let dataset : ChartDataSet = model.dataset ?? ChartDataSet()
    dataset.replaceEntries(entries)
    dataset.drawValuesEnabled = true
    self.chart?.data?.notifyDataChanged()
    self.chart?.notifyDataSetChanged()
    self.chart?.setNeedsDisplay()
  }

  
  public var ValueType: Int {
    get {
      return _valueType
    }
    set(valueType) {
      _valueType = valueType
    }
  }
  
  // make RefreshTask
  private class RefreshTask {
    var _entries: Array<DGCharts.ChartDataEntry> = []
    unowned var _chartView: ChartView
    public init(_ owner: ChartView, _ entries: Array<DGCharts.ChartDataEntry>) {
      _entries = entries
      _chartView = owner
    }
    public func doInBackGround(chartDataModels: Array<ChartDataModel>) -> ChartDataModel{
      return chartDataModels[0]
    }

    public func onPostExecute(result: ChartDataModel) {
      self._chartView.refresh(model: result, entries: self._entries)
    }
  }
}
