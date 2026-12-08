// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import UIKit
import XCTest
@testable import AIComponentKit

class CanvasTests: XCTestCase {
  func testAutomaticCanvasHeightIsAvailableAfterLayout() {
    let canvas = Canvas(Form())
    let sprite = ImageSprite(canvas)
    canvas.Height = kLengthFillParent
    canvas.canvasView.frame = CGRect(x: 0, y: 0, width: 200, height: 240)

    canvas.canvasView.layoutSubviews()
    sprite.Y = Double(canvas.Height) / 2

    XCTAssertEqual(canvas.Height, 240)
    XCTAssertEqual(sprite.Y, 120)
  }

  func testLayoutUpdatesFillParentSpriteAfterCanvasResizes() {
    let canvas = Canvas(Form())
    let sprite = ImageSprite(canvas)
    sprite.Width = kLengthFillParent
    canvas.canvasView.frame = CGRect(x: 0, y: 0, width: 100, height: 120)
    canvas.canvasView.layoutSubviews()
    XCTAssertEqual(sprite.Width, 100)

    canvas.canvasView.frame = CGRect(x: 0, y: 0, width: 180, height: 160)
    canvas.canvasView.layoutSubviews()

    XCTAssertEqual(sprite.Width, 180)
  }
}
