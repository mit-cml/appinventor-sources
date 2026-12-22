// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2016-2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import UIKit
import AIComponentKit

@UIApplicationMain
class AppDelegate: UIResponder, UIApplicationDelegate {

  var window: UIWindow?
  private var thumbnailMigrationFailed = false


  func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?) -> Bool {
    // Override point for customization after application launch.
    UserDefaults.standard.register(defaults: ["isNewUser": true])
    UserDefaults.standard.register(defaults: ["isInConnectedApp": false])
    UserDefaults.standard.register(defaults: ["lastOpenedTable" : [String : Date]()])
    UserDefaults.standard.register(defaults: ["sortMode": "mostRecent"])
    do {
      try BundledApp.migrateSavedAppThumbnails()
    } catch {
      thumbnailMigrationFailed = true
    }
    AppInventorRuntime.initialize()
    if #available(iOS 17.0, *) {
      AppInventorShortcuts.updateAppShortcutParameters()
    }
    return true
  }

  func applicationWillResignActive(_ application: UIApplication) {
    // Sent when the application is about to move from active to inactive state. This can occur for certain types of temporary interruptions (such as an incoming phone call or SMS message) or when the user quits the application and it begins the transition to the background state.
    // Use this method to pause ongoing tasks, disable timers, and invalidate graphics rendering callbacks. Games should use this method to pause the game.
    UIApplication.shared.isIdleTimerDisabled = false
    if let form = Form.getActiveForm() {
      form.onPause()
    }
  }

  func applicationDidEnterBackground(_ application: UIApplication) {
    // Use this method to release shared resources, save user data, invalidate timers, and store enough application state information to restore your application to its current state in case it is terminated later.
    // If your application supports background execution, this method is called instead of applicationWillTerminate: when the user quits.
    if let form = Form.getActiveForm() {
      form.onPause()
    }
  }

  func applicationWillEnterForeground(_ application: UIApplication) {
    // Called as part of the transition from the background to the active state; here you can undo many of the changes made on entering the background.
    if let form = Form.getActiveForm() {
      form.onResume()
    }
  }

  func applicationDidBecomeActive(_ application: UIApplication) {
    // Restart any tasks that were paused (or not yet started) while the application was inactive. If the application was previously in the background, optionally refresh the user interface.
    if thumbnailMigrationFailed, let window = application.keyWindow {
      thumbnailMigrationFailed = false
      window.makeToast("Unable to update saved app thumbnails.")
    }
    UIApplication.shared.isIdleTimerDisabled = true
    if let form = Form.getActiveForm() {
      form.onResume()
    }
  }

  func applicationWillTerminate(_ application: UIApplication) {
    // Called when the application is about to terminate. Save data if appropriate. See also applicationDidEnterBackground:.
    if let form = Form.getActiveForm() {
      form.onDestroy()
    }
  }
}

