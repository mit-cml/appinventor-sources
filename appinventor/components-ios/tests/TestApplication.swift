// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright © 2026 Massachusetts Institute of Technology. All rights reserved.
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0


import Foundation

import XCTest
@testable import AIComponentKit


@objc class TestApplication: Application {
  @objc override open var assetPath: String? {
    let path = Bundle(for: TestApplication.self).resourcePath ?? ""
    if FileManager.default.fileExists(atPath: path) {
      return path
    } else {
      return super.assetPath
    }
  }
}
