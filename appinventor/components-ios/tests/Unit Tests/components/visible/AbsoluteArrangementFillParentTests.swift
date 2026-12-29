// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import XCTest
@testable import AIComponentKit

/// A child with Width or Height Fill parent takes up 100% of the arrangement in that dimension,
/// ignoring its Left or Top, as in the designer. The Android runtime has matching tests in
/// AbsoluteArrangementFillParentTest.java.
class AbsoluteArrangementFillParentTests: XCTestCase {

  var testForm = ReplForm()
  var arrangement: AbsoluteArrangement!

  override func setUp() {
    let window = UIWindow()
    window.rootViewController = testForm
    window.addSubview(testForm.view)
    testForm.clear()
    testForm.view.frame = CGRect(x: 0, y: 0, width: 393, height: 852)
    arrangement = AbsoluteArrangement(testForm)
    arrangement.Width = 300
    arrangement.Height = 200
  }

  /// Runs the pending main queue work (children are added asynchronously) and lays out the form.
  private func settle() {
    RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.05))
    testForm.onAttach()
    testForm.view.setNeedsLayout()
    testForm.view.layoutIfNeeded()
  }

  private func frame(of component: ViewComponent) -> CGRect {
    return component.view.convert(component.view.bounds, to: arrangement.view)
  }

  func testHeightFillParentSetBeforePosition() {
    let button = Button(arrangement)
    button.Height = kLengthFillParent
    button.Left = 10
    button.Top = 100
    settle()
    XCTAssertEqual(CGPoint(x: 10, y: 0), frame(of: button).origin)
    XCTAssertEqual(200, frame(of: button).height)
  }

  func testHeightFillParentSetAfterPosition() {
    let button = Button(arrangement)
    button.Left = 10
    button.Top = 100
    settle()
    button.Height = kLengthFillParent
    settle()
    XCTAssertEqual(CGPoint(x: 10, y: 0), frame(of: button).origin)
    XCTAssertEqual(200, frame(of: button).height)
  }

  func testWidthFillParentSetBeforePosition() {
    let button = Button(arrangement)
    button.Width = kLengthFillParent
    button.Left = 60
    button.Top = 20
    settle()
    XCTAssertEqual(CGPoint(x: 0, y: 20), frame(of: button).origin)
    XCTAssertEqual(300, frame(of: button).width)
  }

  func testWidthFillParentSetAfterPosition() {
    let button = Button(arrangement)
    button.Left = 60
    button.Top = 20
    settle()
    button.Width = kLengthFillParent
    settle()
    XCTAssertEqual(CGPoint(x: 0, y: 20), frame(of: button).origin)
    XCTAssertEqual(300, frame(of: button).width)
  }

  /// The companion sets designer properties alphabetically: Height, Left, Top, Width.
  func testCompanionPropertyOrder() {
    let button = Button(arrangement)
    button.Height = kLengthFillParent
    button.Left = 60
    button.Top = 100
    button.Width = kLengthFillParent
    settle()
    XCTAssertEqual(CGRect(x: 0, y: 0, width: 300, height: 200), frame(of: button))
  }

  func testFillParentInAutomaticArrangement() {
    arrangement.Width = kLengthPreferred
    arrangement.Height = kLengthPreferred
    let fixed = Button(arrangement)
    fixed.Width = 50
    fixed.Height = 30
    fixed.Left = 200
    fixed.Top = 0
    let fill = Button(arrangement)
    fill.Height = 20
    fill.Left = 10
    fill.Top = 50
    fill.Width = kLengthFillParent
    settle()
    XCTAssertEqual(250, arrangement.view.bounds.width)
    XCTAssertEqual(CGRect(x: 0, y: 50, width: 250, height: 20), frame(of: fill))
    fixed.Left = 100
    settle()
    XCTAssertEqual(150, arrangement.view.bounds.width)
    XCTAssertEqual(CGRect(x: 0, y: 50, width: 150, height: 20), frame(of: fill))
  }

  func testFillParentAtOriginFillsArrangement() {
    let button = Button(arrangement)
    button.Width = kLengthFillParent
    button.Height = kLengthFillParent
    button.Left = 0
    button.Top = 0
    settle()
    XCTAssertEqual(CGRect(x: 0, y: 0, width: 300, height: 200), frame(of: button))
  }

  func testFillParentIgnoresNegativeOffset() {
    let button = Button(arrangement)
    button.Height = kLengthFillParent
    button.Left = -60
    button.Top = -40
    button.Width = kLengthFillParent
    settle()
    XCTAssertEqual(CGRect(x: 0, y: 0, width: 300, height: 200), frame(of: button))
  }

  func testOffsetAppliesOnceNotFillParent() {
    let button = Button(arrangement)
    button.Height = kLengthFillParent
    button.Left = 60
    button.Top = 100
    button.Width = kLengthFillParent
    settle()
    button.Width = 80
    button.Height = 40
    settle()
    XCTAssertEqual(CGRect(x: 60, y: 100, width: 80, height: 40), frame(of: button))
  }

  func testFillParentStaysOnMove() {
    let button = Button(arrangement)
    button.Width = kLengthFillParent
    button.Height = kLengthFillParent
    button.Left = 60
    button.Top = 100
    settle()
    button.Left = 100
    button.Top = 50
    settle()
    XCTAssertEqual(CGRect(x: 0, y: 0, width: 300, height: 200), frame(of: button))
  }

  func testFillParentFollowsArrangementResize() {
    let button = Button(arrangement)
    button.Height = kLengthFillParent
    button.Left = 10
    button.Top = 100
    settle()
    arrangement.Height = 250
    settle()
    XCTAssertEqual(250, frame(of: button).height)
  }

  func testFixedHeightSetBeforePosition() {
    let button = Button(arrangement)
    button.Height = 60
    button.Left = 150
    button.Top = 100
    button.Width = 120
    settle()
    XCTAssertEqual(CGRect(x: 150, y: 100, width: 120, height: 60), frame(of: button))
  }

  func testFixedSizeIsUnchanged() {
    let button = Button(arrangement)
    button.Width = 80
    button.Height = 40
    button.Left = 60
    button.Top = 100
    settle()
    XCTAssertEqual(CGRect(x: 60, y: 100, width: 80, height: 40), frame(of: button))
  }
}
