// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright © 2026 Massachusetts Institute of Technology. All rights reserved.
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0


import Foundation

import XCTest
@testable import AIComponentKit


class ButtonTests: XCTestCase {
  var oldApp = Application.current
  var form: Form!
  var application = TestApplication()
  var button: Button!

  override func setUp() {
    application.makeCurrent()
    form = Form(application: application, screen: "Screen1")
    form.Scrollable = false
    form.Sizing = "Responsive"
    button = Button(form)
  }

  func testImage() {
    button.Image = "kitty.png"
    button.Text = ""
    XCTAssertEqual("kitty.png", button.Image)
    XCTAssertEqual(270, button.Height)
    XCTAssertEqual(294, button.Width)

    // Fixed a regression where reseting the Image property did not actually clear the path
    button.Image = ""
    // Note that this all typically is deferred with DispatchQueue.main.async, but for the purposes
    // of testing it's replicated here to force a recalcuation.
    button.applyStyle()
    button.view.updateConstraints()
    button.view.layoutIfNeeded()

    // Confirm the button has reset its size
    XCTAssertEqual("", button.Image)
    XCTAssertEqual(48, button.Height)
    XCTAssertEqual(71, button.Width)
  }

  override func tearDown() {
    Application.current = oldApp
  }
}
