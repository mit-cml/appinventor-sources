// -* mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2020-2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import Zip
import UIKit

public class BundledApp : Application, UINavigationControllerDelegate {
  let path: String
  public var theme: String = ""
  var _assets = ""

  @objc public convenience init(aiaPath: URL) {
    var name = ""
    var path = ""
    var assets = ""
    do {
      Zip.addCustomFileExtension("aia")
      var docUrl = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
      docUrl.appendPathComponent("apps", isDirectory: true)
      let dirname = aiaPath.lastPathComponent.replace(target: ".\(aiaPath.pathExtension)", withString: "")
      docUrl.appendPathComponent(dirname, isDirectory: true)
      path = docUrl.path
      if FileManager.default.fileExists(atPath: path) {
        try FileManager.default.removeItem(at: docUrl)
      }
      try FileManager.default.createDirectory(at: docUrl, withIntermediateDirectories: true)
      try Zip.unzipFile(aiaPath, destination: docUrl, overwrite: true, password: nil)
      name = aiaPath.lastPathComponent
      if name.hasSuffix(".aia"), let dot = name.firstIndex(of: ".") {
        name = String(name[..<dot])
      }
      assets = docUrl.appendingPathComponent("assets").path
    } catch {
      print(error)
    }
    self.init(named: name, at: path)
    _assets = assets
  }

  private static var documentsDirectory: URL {
    FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
  }

  private static var thumbnailsDirectory: URL {
    documentsDirectory.appendingPathComponent("__thumbnails__", isDirectory: true)
  }

  public static func thumbnailURL(for projectName: String) -> URL {
    thumbnailsDirectory.appendingPathComponent(projectName).appendingPathExtension("png")
  }

  /**
   * Migrates existing app thumbnails from the app directory into a separate thumbnail directory.
   *
   * This fixes an issue where thumbnails were being overwritten when reloading the app would cause
   * the unpacked app directory to be deleted, also deleting the thumbnail. This should only be
   * run once when the __thumbnails__ folder does not exist.
   */
  public static func migrateSavedAppThumbnails() throws {
    let files = FileManager.default
    guard !files.fileExists(atPath: thumbnailsDirectory.path) else { return }
    let samples = documentsDirectory.appendingPathComponent("samples", isDirectory: true)
    guard files.fileExists(atPath: samples.path) else {
      try files.createDirectory(at: thumbnailsDirectory, withIntermediateDirectories: true)
      return
    }

    // Publish the directory only after migration completes so a failed migration can retry.
    let staging = documentsDirectory.appendingPathComponent(UUID().uuidString, isDirectory: true)
    try files.createDirectory(at: staging, withIntermediateDirectories: false)
    defer { try? files.removeItem(at: staging) }

    for archive in try files.contentsOfDirectory(at: samples, includingPropertiesForKeys: nil)
        where archive.pathExtension == "aia" {
      let projectName = archive.deletingPathExtension().lastPathComponent
      let extracted = documentsDirectory.appendingPathComponent("apps/\(projectName)", isDirectory: true)
      let destination = staging.appendingPathComponent(projectName).appendingPathExtension("png")
      let legacy = extracted.appendingPathComponent("thumbnail.png")
      try writeThumbnail(from: extracted, legacy: legacy, to: destination)
    }
    try files.moveItem(at: staging, to: thumbnailsDirectory)
  }

  static func saveThumbnail(for projectName: String, from extracted: URL) throws {
    try FileManager.default.createDirectory(at: thumbnailsDirectory, withIntermediateDirectories: true)
    try writeThumbnail(from: extracted, legacy: nil, to: thumbnailURL(for: projectName))
  }

  private static func writeThumbnail(from extracted: URL, legacy: URL?, to destination: URL) throws {
    let properties = extracted.appendingPathComponent("youngandroidproject/project.properties")
    if let content = try? String(contentsOf: properties),
       let line = content.split(whereSeparator: \.isNewline).first(where: { $0.hasPrefix("icon=") }) {
      let icon = String(line.dropFirst("icon=".count))
      let assets = extracted.appendingPathComponent("assets", isDirectory: true)
      if !icon.isEmpty, let image = UIImage(contentsOfFile: assets.appendingPathComponent(icon).path) {
        let size = CGSize(width: 1024, height: 1024)
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        let thumbnail = image.size == size ? image : UIGraphicsImageRenderer(size: size, format: format).image { _ in
          image.draw(in: CGRect(origin: .zero, size: size))
        }
        if let data = thumbnail.pngData() {
          try data.write(to: destination, options: .atomic)
          return
        }
      }
    }
    let image = legacy.flatMap { UIImage(contentsOfFile: $0.path) } ?? UIImage(named: "ya.png")
    if let data = image?.pngData() {
      try data.write(to: destination, options: .atomic)
    }
  }

  @objc open override var assetPath: String? {
    return _assets
  }

  @objc public init(named name: String, at path: String) {
    self.path = path
    super.init(named: name)
  }

  @objc open override func pushScreen(named name: String, with startValue: NSObject? = nil) {
    guard let navigationController = ReplForm.activeForm?.navigationController else {
      // Technically this should always be true, but stranger things have happened.
      print("No navigation stack available for pushing forms")
      return
    }
    guard let screen = locateScreen(named: name) else {
      print("Unable to find screen \(name) in project")
      return
    }
    guard let yail = try? String(contentsOfFile: screen)  else {
      print("Unable to load YAIL for screen \(name)")
      return
    }
    DispatchQueue.main.async {
      let newForm = ReplForm(application: self)
      newForm.formName = name
      newForm.Theme = self.theme
      if let startValue = startValue {
        newForm.startValue = startValue
      }
      let interpreter = SCMInterpreter.shared
      ReplForm.activeForm = newForm
      interpreter.setCurrentForm(newForm)
      interpreter.evalForm(yail)
      if let exception = interpreter.exception {
        print("\(exception)")
      }
      interpreter.evalForm("(ios$start-form)")
      navigationController.pushViewController(newForm, animated: true)
    }
  }

  @objc open override func popScreen(with closeValue: String) {
    guard let navigationController = ReplForm.activeForm?.navigationController else {
      // Technically this should always be true, but stranger things have happened.
      print("No navigation stack available for pushing forms")
      return
    }
    guard let oldForm = navigationController.viewControllers.last as? Form else {
      // We are closing the top-most form, so quit the app instead.
      exit(0)
    }
    DispatchQueue.main.async {
      oldForm.OtherScreenClosed(oldForm.lastFormName, oldForm.formResult ?? ("" as AnyObject))
    }
  }

  @objc open func loadScreen1(_ form: Form) {
    self.makeCurrent()
    guard let screen = locateScreen(named: "Screen1") else {
      print("Unable to find screen Screen1 in project")
      return
    }
    guard let yail = try? String(contentsOfFile: screen) else {
      print("Unable to load YAIL for screen Screen1")
      return
    }
    form.navigationController?.delegate = self
    form.application = self
    form.formName = "Screen1"
    form.clear()
    let interpreter = SCMInterpreter.shared
    interpreter.setCurrentForm(form)
    interpreter.evalForm(yail)
    if let exception = interpreter.exception {
      print("\(exception)")
    }
    theme = form.Theme
    interpreter.evalForm("(ios$start-form)")
  }

  @objc open func loadScheme(for screenName: String) -> String? {
    guard let screen = locateScreen(named: screenName) else {
      if screenName == "Screen1" {
        fatalError("Unable to load Screen1")
      } else {
        print("Unable to load \(screenName)")
      }
      return nil
    }
    return try? String(contentsOfFile: screen)
  }

  private func locateScreen(named name: String) -> String? {
    if FileManager.default.fileExists(atPath: "\(path)/src") {
      do {
        var paths = try FileManager.default.contentsOfDirectory(atPath: "\(path)/src/appinventor")
        let userdir = paths[0]  // paths[0] will be the ai_username directory
        paths = try FileManager.default.contentsOfDirectory(atPath: "\(path)/src/appinventor/\(userdir)")
        let projectdir = paths[0]  // paths[0] will be the project name
        let finalPath = "\(path)/src/appinventor/\(userdir)/\(projectdir)/\(name).yail"
        if FileManager.default.fileExists(atPath: finalPath) {
          return finalPath
        }
        return nil
      } catch {
        return nil
      }
    } else {
      return Bundle.main.path(forResource: name, ofType: "yail", inDirectory: path)
    }
  }

  open func navigationController(_ navigationController: UINavigationController, didShow viewController: UIViewController, animated: Bool) {
    if let form = viewController as? ReplForm, !form.initialized {
      form.Initialize()
    }
  }
}
