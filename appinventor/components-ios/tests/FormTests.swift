// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2018-2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import XCTest
@testable import AIComponentKit

class FormTests: AppInventorTestCase {
  func testErrorHandlerInvoked() {
    expectToReceiveEvent(on: form, named: "ErrorOccurred") { (_ arguments: [AnyObject]) in
      XCTAssertEqual(self.form, arguments[0] as? Form)
      XCTAssertEqual("Test", arguments[1] as! String)
      NSLog("Testing passed")
    }
    form.dispatchErrorOccurredEvent(form, "Test", Int32(ErrorMessage.ERROR_IOS_INSTALLING_URLS_NOT_SUPPORTED.rawValue))
    verify()
  }

  func testDispatchErrorEvent() {
    let ble = BluetoothLE(form)
    expectToReceiveEvent(on: form, named: "ErrorOccurred") { arguments in
      XCTAssertEqual(ble, arguments[0] as? BluetoothLE)
      XCTAssertEqual("RegisterForValues", arguments[1] as! String)
    }
    form.dispatchErrorOccurredEvent(ble, "RegisterForValues", .ERROR_EXTENSION_ERROR, 9012, ble, "Test error")
    verify()
  }

  func testDispatchMalformedErrorMessage() {
    let ble = BluetoothLE(form)
    expectToReceiveEvent(on: form, named: "ErrorOccurred") { arguments in
      XCTAssertEqual(ble, arguments[0] as? BluetoothLE)
      XCTAssertEqual("RegisterForValues", arguments[1] as! String)
    }
    form.dispatchErrorOccurredEvent(ble, "RegisterForValues", .ERROR_EXTENSION_ERROR, 9012, "Test error")
    verify()
  }

  func testKeyboardKeepsScreenHeight() {
    let container = UIView(frame: CGRect(x: 0, y: 0, width: 320, height: 480))
    form.view.frame = container.bounds
    container.addSubview(form.view)

    form.keyboardWillShow(keyboardNotification(height: 200))
    XCTAssertEqual(280, form.view.frame.height)

    // Switching to a number field shows a smaller keyboard
    form.keyboardWillShow(keyboardNotification(height: 180))
    XCTAssertEqual(300, form.view.frame.height)

    // The navigation controller sets the full height again when it lays out the form
    form.view.frame = container.bounds
    form.view.layoutIfNeeded()
    XCTAssertEqual(300, form.view.frame.height)

    form.keyboardWillHide(keyboardNotification(height: 180))
    XCTAssertEqual(480, form.view.frame.height)
  }

  private func keyboardNotification(height: CGFloat) -> NSNotification {
    let frame = NSValue(cgRect: CGRect(x: 0, y: 480 - height, width: 320, height: height))
    return NSNotification(name: UIResponder.keyboardWillShowNotification, object: nil, userInfo: [
      UIResponder.keyboardFrameBeginUserInfoKey: frame,
      UIResponder.keyboardFrameEndUserInfoKey: frame
    ])
  }
}
