// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2016-2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import XCTest
@testable import AICompanionApp

class AICompanionTests: XCTestCase {
    
    override func setUp() {
        super.setUp()
        // Put setup code here. This method is called before the invocation of each test method in the class.
    }
    
    override func tearDown() {
        // Put teardown code here. This method is called after the invocation of each test method in the class.
        super.tearDown()
    }
    
    func testSha1Hmac() {
      let seed = "lwearr"
      let code = seed.sha1
      NSLog("Seed = \(seed)")
      NSLog("Code = \(code)")
      XCTAssertEqual("cf81fecc42ff40eacc2e65413d5673ead3ec791b", code)
    }

    func testEnsureFormIsSetUp() {
      // The form and interpreter must be settable up without relying on the view actually
      // appearing, since App Shortcuts can request an app be launched before that happens.
      guard let vc = UIStoryboard(name: "Main", bundle: nil).instantiateInitialViewController()
          as? ViewController else {
        XCTFail("Initial view controller is not a ViewController")
        return
      }
      vc.loadViewIfNeeded()
      XCTAssertNil(vc.form)
      vc.ensureFormIsSetUp()
      XCTAssertNotNil(vc.form)
      // Calling it again should be a no-op, leaving the same form in place.
      let form = vc.form
      vc.ensureFormIsSetUp()
      XCTAssertTrue(vc.form === form)
    }

    func testPendingSavedAppLaunch() {
      // A launch requested through an App Shortcut should be consumed by the shared launch
      // path, updating the last-opened table just as selecting the app from the library does.
      let appName = "TestPendingSavedAppLaunch"
      ViewController.pendingSavedAppLaunch = appName

      guard let vc = UIStoryboard(name: "Main", bundle: nil).instantiateInitialViewController()
          as? ViewController else {
        XCTFail("Initial view controller is not a ViewController")
        return
      }
      vc.loadViewIfNeeded()
      vc.ensureFormIsSetUp()
      vc.launchPendingSavedApp()

      XCTAssertNil(ViewController.pendingSavedAppLaunch)
      XCTAssertNotNil(SystemVariables.lastOpenedTable[appName])

      // Clean up so the recorded launch does not affect other tests.
      var table = SystemVariables.lastOpenedTable
      table.removeValue(forKey: appName)
      SystemVariables.lastOpenedTable = table
      let appsDir = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
          .appendingPathComponent("apps", isDirectory: true)
      try? FileManager.default.removeItem(at: appsDir.appendingPathComponent(appName, isDirectory: true))
    }

    func testPerformanceExample() {
        // This is an example of a performance test case.
        self.measure {
            // Put the code you want to measure the time of here.
        }
    }

}
