// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2016-2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import UIKit
import AIComponentKit
import AVKit
import Zip

private enum CompanionPalette {
  // Instruction header on the home screen.
  static let headerBackground = CompanionPalette.rgb(0x505050)
  static let headerText = UIColor.white

  // Home buttons.
  static let connectBackground = CompanionPalette.rgb(0xC78500)
  static let connectText = UIColor.white
  static let scanBackground = CompanionPalette.rgb(0x0E7490)
  static let scanText = UIColor.white
  static let libraryBackground = CompanionPalette.rgb(0x92257B)
  static let libraryText = UIColor.white

  static let bodyText = CompanionPalette.dynamic(
    light: UIColor.black, dark: UIColor.white)
  static let link = CompanionPalette.dynamic(
    light: CompanionPalette.rgb(0x0A3A8C), dark: CompanionPalette.rgb(0x8AB4F8))

  static let placeholder = CompanionPalette.dynamic(
    light: CompanionPalette.rgb(0x595959), dark: CompanionPalette.rgb(0xB3B3B3))

  static func rgb(_ hex: UInt32) -> UIColor {
    return UIColor(red: CGFloat((hex >> 16) & 0xFF) / 255.0,
                   green: CGFloat((hex >> 8) & 0xFF) / 255.0,
                   blue: CGFloat(hex & 0xFF) / 255.0,
                   alpha: 1.0)
  }

  /// Returns a colour that is `dark` in dark mode (iOS 13 and later) and `light` otherwise.
  static func dynamic(light: UIColor, dark: UIColor) -> UIColor {
    if #available(iOS 13.0, *) {
      return UIColor { traits in
        return traits.userInterfaceStyle == .dark ? dark : light
      }
    }
    return light
  }
}

/**
 * Menu for the iPad REPL.
 */
class MenuViewController: UITableViewController {

  weak var delegate: ViewController?

  public override func tableView(_ tableView: UITableView, numberOfRowsInSection section: Int) -> Int {
    return SystemVariables.inConnectedApp ? 2 : 1
  }

  public override func tableView(_ tableView: UITableView, cellForRowAt indexPath: IndexPath) -> UITableViewCell {
    let cell = UITableViewCell()
    if indexPath.row == 0 {
      cell.textLabel?.text = "Close Project"
      cell.textLabel?.textColor = UIColor.red
    } else {
      cell.textLabel?.text = "Download Project"
      cell.textLabel?.textColor = UIColor.blue
    }
    return cell
  }

  public override func tableView(_ tableView: UITableView, didSelectRowAt indexPath: IndexPath) {
    if indexPath.row == 0 {
      delegate?.reset()
    } else {
      RetValManager.shared().startCache()
      dismiss(animated: true)
    }
  }
}

/**
 * Root view controller for the MIT AI Companion for iOS. Eventually this will go away
 * once we have the capability to build apps from YAIL files, in which case we will be
 * able to build the app from the aiplayapp sources.
 *
 * @author ewpatton@mit.edu (Evan W. Patton)
 */
public class ViewController: UINavigationController, UITextFieldDelegate {
  @objc public var Height: Int32 = 0
  @objc public var Width: Int32 = 0
  private static var controller: ViewController?
  private var connectProgressDialog: UIAlertController?
  private var connectProgressView: UIProgressView?

  @objc public func setChildHeight(of component: ViewComponent, height: Int32) {
    
  }

  @objc public func setChildWidth(of component: ViewComponent, width: Int32) {
    
  }

  @IBOutlet public var form: ReplForm!

  @IBOutlet weak var connectCode: UITextField?
  @IBOutlet weak var connectButton: UIButton?
  @IBOutlet weak var barcodeButton: UIButton?
  @IBOutlet weak var libraryButton: UIButton?
  // Retain the same checkbox while navigating between Home and Settings.
  private let legacyCheckbox = CheckBoxView()
  private lazy var companionSettings = CompanionSettingsViewController(legacyCheckbox: legacyCheckbox)
  @objc var barcodeScanner: BarcodeScanner?
  @objc var phoneStatus: PhoneStatus!
  @objc var notifier1: Notifier!
  private var onboardingScreen: OnboardViewController? = nil
  private var didWifiCheck = false
  private var menuButton: UIBarButtonItem?

  private static var _interpreterInitialized = false

  public override func viewDidLoad() {
    super.viewDidLoad()
    // Do any additional setup after loading the view, typically from a nib.
    SCMInterpreter.shared.protect(self)
    ViewController.controller = self
    NotificationCenter.default.addObserver(self, selector: #selector(settingsChanged(_:)), name: UserDefaults.didChangeNotification, object: nil)
    self.delegate = self
    SystemVariables.inConnectedApp = false
    menuButton = viewControllers.first?.navigationItem.rightBarButtonItem
    menuButton?.target = self
    menuButton?.action = #selector(openMenu(caller:))
    showHelpButton()
  }

  @objc func settingsChanged(_ sender: AnyObject?) {
    maybeShowOnboardingScreen()
  }

  public override func viewDidAppear(_ animated: Bool) {
    super.viewDidAppear(animated)
    maybeShowOnboardingScreen()
  }

  // We override this function to handle the Form's ScreenOrientation setting.
  open override var supportedInterfaceOrientations: UIInterfaceOrientationMask {
    guard form != nil else {
      return .all
    }
    switch form.ScreenOrientation {
    case "portrait":
      return .portrait
    case "landscape":
      return .landscape
    default:
      return .all
    }
  }

  open override var shouldAutorotate: Bool {
    return true
  }

  private func initializeInterpreter() -> SCMInterpreter {
    guard !ViewController._interpreterInitialized else {
      return SCMInterpreter.shared
    }
    let interpreter = SCMInterpreter.shared
    do {
      if let url = Bundle(for: ReplForm.self).path(forResource: "runtime", ofType: "scm") {
        let runtime = try! String(contentsOfFile: url)
        interpreter.evalForm(runtime)
        if interpreter.exception != nil {
          let title = "Error"
          let message = "Unable to initialize runtime: \(interpreter.exception!)"
          let alertController = UIAlertController(title: title, message: message, preferredStyle: .alert)
          let okAction = UIAlertAction(title: "OK", style: .default, handler: nil)
          alertController.addAction(okAction)
          if let topController = UIApplication.shared.keyWindow?.rootViewController {
            topController.present(alertController, animated: true, completion: nil)
          }
          return interpreter
        }
        ViewController._interpreterInitialized = true
      }
    }
    return interpreter
  }

  public override func pushViewController(_ viewController: UIViewController, animated: Bool) {
    super.pushViewController(viewController, animated: animated)
    if let menuButton = viewController.navigationItem.rightBarButtonItem {
      menuButton.action = #selector(openMenu(caller:))
      menuButton.target = self
      if #available(iOS 13.0, *) {
        menuButton.image = UIImage(systemName: "book")
      }
    }
  }

  public override func viewWillAppear(_ animated: Bool) {
    super.viewWillAppear(animated)
    if (form == nil) {
      let interpreter = initializeInterpreter()
      form = self.viewControllers[self.viewControllers.count - 1] as? ReplForm
      form.makeTopForm()
      interpreter.setCurrentForm(form!)
      form.AccentColor = Int32(bitPattern: 0xFF128BA8)
      if let mooning = UIImage(named: "Mooning") {
        form.view.backgroundColor = UIColor(patternImage: mooning)
      }
      form.PrimaryColor = Int32(bitPattern: 0xFFA5CF47)
      form.PrimaryColorDark = Int32(bitPattern: 0xFF516623)
      form.title = "MIT App Inventor Companion"
      interpreter.evalForm("(add-component Screen1 AIComponentKit.BarcodeScanner BarcodeScanner1)")
      interpreter.evalForm("(define-event BarcodeScanner1 AfterScan(result) (yail:invoke AICompanionApp.ViewController 'gotText result))")
      if let exception = interpreter.exception {
        NSLog("Exception: \(exception.name) (\(exception))")
      }
      interpreter.evalForm("(add-component Screen1 AIComponentKit.PhoneStatus PhoneStatus1)")
      interpreter.evalForm("(add-component Screen1 AIComponentKit.Notifier Notifier1)")
      interpreter.evalForm("""
        (define-event Notifier1 AfterChoosing($choice)(set-this-form)
          (if (call-yail-primitive yail-equal? (*list-for-runtime* (lexical-value $choice) "Exit") '(any any) "=") (begin   (call-component-method 'PhoneStatus1 'shutdown (*list-for-runtime*) '()))))
        """)
      phoneStatus = form.environment["PhoneStatus1"] as? PhoneStatus
      notifier1 = form.environment["Notifier1"] as? Notifier
      connectCode = form.view.viewWithTag(3) as! UITextField?
      // Apply rounded corners to the Companion home screen.
      connectCode?.layer.cornerRadius = 8
      connectCode?.clipsToBounds = true
      if let codeField = connectCode {
        codeField.attributedPlaceholder = NSAttributedString(
          string: codeField.placeholder ?? "6-Character Code",
          attributes: [.foregroundColor: CompanionPalette.placeholder])
      }

      configureInstructionHeader()
      connectButton = form.view.viewWithTag(4) as! UIButton?
      barcodeButton = form.view.viewWithTag(5) as! UIButton?
      libraryButton = form.view.viewWithTag(7) as! UIButton?
      styleHomeButton(connectButton, title: "Connect with Code",
        background: CompanionPalette.connectBackground, text: CompanionPalette.connectText)
      styleHomeButton(barcodeButton, title: "Scan QR Code",
        background: CompanionPalette.scanBackground, text: CompanionPalette.scanText)
      styleHomeButton(libraryButton, title: "My Saved Apps",
        background: CompanionPalette.libraryBackground, text: CompanionPalette.libraryText)
      legacyCheckbox.Text = "Use Legacy Connection"
      configureHomeTutorial()
      connectCode?.delegate = self
      connectButton?.addTarget(self, action: #selector(connect(_:)), for: UIControl.Event.primaryActionTriggered)
      barcodeButton?.addTarget(self, action: #selector(showBarcodeScanner(_:)), for: UIControl.Event.primaryActionTriggered)
      libraryButton?.addTarget(self, action: #selector(openLibrary), for: .touchUpInside)
      navigationBar.barTintColor = argbToColor(form.PrimaryColor)
      navigationBar.isTranslucent = false
      form.updateNavbar()
      form.Initialize()
      showHelpButton()
    }
  }
  
  @objc func goBackToOnboarding(caller: UIBarButtonItem) {
      NSLog("goBackToOnboarding called")
      let vc = storyboard?.instantiateViewController(withIdentifier: "onboard") as! OnboardViewController
      vc.modalPresentationStyle = .fullScreen
      present(vc, animated: true)
    }
  
  func showHelpButton() {
    guard menuButton != nil, let item = topViewController?.navigationItem else {
      return
    }
    let helpMenuButton: UIBarButtonItem
    if #available(iOS 13, *) {
      helpMenuButton = UIBarButtonItem(image: UIImage(systemName: "questionmark.circle"), style: .plain, target: self, action: #selector(goBackToOnboarding(caller:)))
    } else {
      helpMenuButton = UIBarButtonItem(title: "?", style: .plain, target: self, action: #selector(goBackToOnboarding(caller:)))
    }
    let settingsButton: UIBarButtonItem
    if #available(iOS 13.0, *),
       let icon = UIImage(systemName: "gearshape") ?? UIImage(systemName: "gear") {
      settingsButton = UIBarButtonItem(image: icon,
        style: .plain, target: self, action: #selector(showCompanionSettings))
    } else {
      settingsButton = UIBarButtonItem(title: "Settings", style: .plain,
        target: self, action: #selector(showCompanionSettings))
    }
    settingsButton.accessibilityLabel = "Settings"
    if #available(iOS 16.0, *) {
      item.style = .browser
      let appearance = UINavigationBarAppearance(barAppearance: navigationBar.standardAppearance)
      appearance.titleTextAttributes[.foregroundColor] = UIColor.black
      item.standardAppearance = appearance
      item.scrollEdgeAppearance = appearance
      item.compactAppearance = appearance
      item.compactScrollEdgeAppearance = appearance
    } else {
      let heading = UILabel()
      heading.text = item.title
      heading.textColor = .black
      heading.font = .systemFont(ofSize: 17, weight: .semibold)
      heading.adjustsFontSizeToFitWidth = true
      heading.minimumScaleFactor = 0.75
      heading.accessibilityTraits = .header
      item.titleView = UIView()
      item.leftBarButtonItem = UIBarButtonItem(customView: heading)
    }
    item.rightBarButtonItems = [settingsButton, helpMenuButton]
  }

  @objc private func showCompanionSettings() {
    guard topViewController === form else {
      return
    }
    form.view.endEditing(true)
    pushViewController(companionSettings, animated: true)
  }

  /// Lays out the connection instructions inside the Home header.
  private func configureInstructionHeader() {
    guard let header = form.view.viewWithTag(9), header.subviews.isEmpty else {
      return
    }
    header.backgroundColor = CompanionPalette.headerBackground
    header.isUserInteractionEnabled = false
    let lines = ["Type in the 6-Character Code", "OR", "Scan the QR Code"]
    let labels: [UILabel] = lines.map { line in
      let label = UILabel()
      label.text = line
      label.font = UIFont.systemFont(ofSize: 16)
      label.textColor = CompanionPalette.headerText
      label.textAlignment = .center
      label.numberOfLines = 0
      return label
    }
    labels.first?.accessibilityTraits = .header
    let stack = UIStackView(arrangedSubviews: labels)
    stack.axis = .vertical
    stack.alignment = .fill
    stack.spacing = 4
    stack.translatesAutoresizingMaskIntoConstraints = false
    header.addSubview(stack)
    NSLayoutConstraint.activate([
      stack.topAnchor.constraint(equalTo: header.topAnchor, constant: 12),
      stack.leadingAnchor.constraint(equalTo: header.leadingAnchor, constant: 16),
      stack.trailingAnchor.constraint(equalTo: header.trailingAnchor, constant: -16),
      stack.bottomAnchor.constraint(equalTo: header.bottomAnchor, constant: -12)
    ])
  }

  /// Gives a home button its title and colours. Sizes come from the storyboard.
  private func styleHomeButton(_ button: UIButton?, title: String, background: UIColor, text: UIColor) {
    guard let button = button else {
      return
    }
    button.setImage(nil, for: .normal)
    button.setTitle(title, for: .normal)
    button.setTitleColor(text, for: .normal)
    // The lettering in the original button images was this size. It also has to stay at 24 pt
    // or more, because the Connect button's colours only pass WCAG AA as large text.
    button.titleLabel?.font = UIFont.systemFont(ofSize: 30)
    button.titleLabel?.adjustsFontSizeToFitWidth = true
    button.titleLabel?.minimumScaleFactor = 0.8
    button.contentEdgeInsets = UIEdgeInsets(top: 0, left: 8, bottom: 0, right: 8)
    button.backgroundColor = background
    button.layer.cornerRadius = 4
    button.clipsToBounds = true
  }

  private func configureHomeTutorial() {
    guard let content = form.view.viewWithTag(8), let libraryButton = libraryButton else {
      return
    }
    let address = "https://appinventor.mit.edu/get-started"
    let text = "New to MIT App Inventor?\nTry our beginner tutorials\nby opening\n\(address)\non your computer"
    let paragraph = NSMutableParagraphStyle()
    paragraph.alignment = .center
    let attributedText = NSMutableAttributedString(string: text, attributes: [
      .font: UIFont.systemFont(ofSize: 16),
      .foregroundColor: CompanionPalette.bodyText,
      .paragraphStyle: paragraph
    ])
    // The address is the only bold text on the home screen.
    let addressRange = (text as NSString).range(of: address)
    attributedText.addAttribute(.link, value: address, range: addressRange)
    attributedText.addAttribute(.font, value: UIFont.boldSystemFont(ofSize: 16), range: addressRange)

    let tutorial = UITextView()
    tutorial.translatesAutoresizingMaskIntoConstraints = false
    tutorial.backgroundColor = .clear
    tutorial.isEditable = false
    tutorial.isSelectable = true
    tutorial.isScrollEnabled = false
    tutorial.textContainerInset = .zero
    tutorial.textContainer.lineFragmentPadding = 0
    tutorial.attributedText = attributedText
    tutorial.linkTextAttributes = [
      .foregroundColor: CompanionPalette.link,
      .font: UIFont.boldSystemFont(ofSize: 16),
      .underlineStyle: NSUnderlineStyle.single.rawValue
    ]
    content.addSubview(tutorial)
    NSLayoutConstraint.activate([
      tutorial.topAnchor.constraint(equalTo: libraryButton.bottomAnchor, constant: 32),
      tutorial.leadingAnchor.constraint(equalTo: content.leadingAnchor, constant: 24),
      tutorial.trailingAnchor.constraint(equalTo: content.trailingAnchor, constant: -24),
      tutorial.bottomAnchor.constraint(equalTo: content.bottomAnchor, constant: -20)
    ])
  }

  func showMenuButton() {
    guard let menuButton = menuButton, let item = topViewController?.navigationItem else {
      return
    }
    if #available(iOS 16.0, *) {
      item.style = .navigator
    } else {
      item.titleView = nil
      item.leftBarButtonItem = nil
    }
    item.rightBarButtonItems = [menuButton]
  }

  public override func didReceiveMemoryWarning() {
    super.didReceiveMemoryWarning()
    // Dispose of any resources that can be recreated.
    SCMInterpreter.shared.runGC()
  }

  @objc func canDispatchEvent(of component: Component, called eventName: String) -> Bool {
    return true
  }

  @objc func dispatchEvent(of component: Component, called componentName: String, with eventName: String, having args: [AnyObject]) -> Bool {
    return true
  }

  @objc func add(_ component: ViewComponent) {
    
  }
  
  @objc func connect(_ sender: UIButton?) {
    guard let text = connectCode?.text else {
      return
    }
    if (text.hasPrefix("\u{02}") && text.hasSuffix("\u{03}")) || text.hasPrefix("https:") {
      ViewController.gotText(text)
      return
    }
    guard text.count == 6 else {
      notifier1.ShowAlert("Invalid code: Code must be 6 characters")
      return
    }
    showMenuButton()
    phoneStatus.WebRTC = !legacyCheckbox.Checked
    RetValManager.shared().usingWebRTC = phoneStatus.WebRTC
    form.startHTTPD(false)
    form.application?.makeCurrent()
    let alertView = UIAlertController(title: "Connecting", message: nil, preferredStyle: .alert)
    alertView.addAction(UIAlertAction(title: "Cancel", style: .cancel))
    present(alertView, animated: true) {
      let rect = CGRect(x: 8.0, y: 72.0, width: alertView.view.frame.width - 16.0, height: 2.0)
      let progressView = UIProgressView(frame: rect)
      self.connectProgressView = progressView
      progressView.progress = 0.05
      progressView.tintColor = self.view.tintColor
      alertView.view.addSubview(progressView)
      alertView.message = "Initial Rendezvous"
    }
    self.connectProgressDialog = alertView
    let code = phoneStatus.setHmacSeedReturnCode(text)
    NSLog("Seed = \(text)")
    NSLog("Code = \(code)")
    let url = URL(string: "https://\(kDefaultRendezvousServer)/rendezvous/");
    var request = URLRequest(url: url!)
    let values = [
      "key": code,
      "ipaddr": MAINetworkUtils.getIPAddress(),
      "port": "9987",
      "webrtc": phoneStatus.WebRTC ? "true" : "false",
      "version": phoneStatus.GetVersionName(),
      "api": phoneStatus.SdkLevel(),
      "installer": phoneStatus.GetInstaller(),
      "os": form.Platform,
      "aid": phoneStatus.InstallationId(),
      "r2": "true",
      "extensions": """
      [
      \"edu.mit.appinventor.ble\",
      \"com.bbc.microbit.profile\",
      \"edu.mit.appinventor.ai.personalimageclassifier\",
      \"edu.mit.appinventor.ai.personalaudioclassifier\",
      \"edu.mit.appinventor.ai.posenet\",
      \"edu.mit.appinventor.ai.facemesh\",
      \"edu.mit.appinventor.ai.teachablemachine\",
      \"fun.microblocks.microblocks\"
      ]
      """,
      "useproxy": phoneStatus.UseProxy ? "true" : "false"
    ].map({ (key: String, value: String) -> String in
      return "\(key)=\(value)"
    }).joined(separator: "&")
    NSLog("Values = \(values)")
    request.httpMethod = "POST"
    request.httpBody = values.data(using: String.Encoding.utf8)
    let task = URLSession.shared.dataTask(with: request, completionHandler: { (data, response, error) in
      if self.phoneStatus.WebRTC {
        guard let data = data, let responseContent = String(data: data, encoding: .utf8) else {
          return
        }
        DispatchQueue.main.async {
          self.connectProgressDialog?.message = "Waiting for remote..."
          self.connectProgressView?.progress = 0.15
          self.phoneStatus.startWebRTC(kDefaultRendezvousServer, responseContent, self)
        }
      } else {
        self.connectProgressDialog?.dismiss(animated: true)
        var responseContent = ""
        if let data = data {
          guard let responseContentStr = String(data: data, encoding: .utf8) else {
            return
          }
          responseContent = responseContentStr
        }
        self.setPopup(popup: responseContent)
      }
      SystemVariables.inConnectedApp = true
    }
    )
    task.priority = 1.0
    task.resume()
  }
  
  @objc func showBarcodeScanner(_ sender: UIButton?) {
    let cameraStatus = checkCameraPermission()

    if cameraStatus == .denied || cameraStatus == .restricted {
      showSettingsAlert()
      return
    }

    form.interpreter.evalForm("(call-component-method 'BarcodeScanner1 'DoScan (*list-for-runtime*) '())")
    if let exception = form.interpreter.exception {
      NSLog("Exception: \(exception.name) (\(exception))")
    }
  }

  @objc func openLibrary() {
    guard let libraryVC = storyboard?.instantiateViewController(withIdentifier: "library") as? AppLibraryViewController else {
      return
    }
    libraryVC.form = self.form
    self.pushViewController(libraryVC, animated:true)
  }

  func checkCameraPermission() -> AVAuthorizationStatus {
    return AVCaptureDevice.authorizationStatus(for: .video)
  }

  private func showSettingsAlert() {
    let alert = UIAlertController(
        title: "Camera Permission Required",
        message: "Please enable camera access in Settings to use the barcode scanner.",
        preferredStyle: .alert
    )

    alert.addAction(UIAlertAction(title: "Cancel", style: .cancel))
    alert.addAction(UIAlertAction(title: "Settings", style: .default) { _ in
      if let settingsUrl = URL(string: UIApplication.openSettingsURLString) {
        UIApplication.shared.open(settingsUrl)
      }
    })
    ViewController.controller?.present(alert, animated: true)
  }

  @objc public class func gotText(_ text: String) {
    ViewController.controller?.connectCode?.text = text
    if !text.isEmpty {
      if let first = text.first, Character("a") <= first && first <= Character("z") {
        ViewController.controller?.connect(nil)
      } else if text.hasPrefix("\u{02}") && text.hasSuffix("\u{03}") {
        let code = String(text[text.index(after: text.startIndex)..<text.index(before: text.endIndex)])
        ViewController.controller?.openProject(named: code)
      }
    }
  }
  
  override public var childForStatusBarStyle: UIViewController? {
    return form
  }

  @objc func openMenu(caller: UIBarButtonItem) {
    if UIDevice.current.userInterfaceIdiom == .phone {
      let controller = UIAlertController(title: nil, message: nil, preferredStyle: .actionSheet)
      controller.addAction(UIAlertAction(title: "Close Project", style: .destructive) { [weak self] (UIAlertAction) in
        self?.reset()
        SystemVariables.inConnectedApp = false
        controller.dismiss(animated: false)
      })
      if SystemVariables.inConnectedApp {
        controller.addAction(UIAlertAction(title: "Download Project", style: .default) { (UIAlertAction) in
          RetValManager.shared().startCache()
          controller.dismiss(animated:true)
        })
      }
      controller.addAction(UIAlertAction(title: "Cancel", style: .cancel) { (UIAlertAction) in
        controller.dismiss(animated: true)
      })
      present(controller, animated: true)
    } else {
      let menu = MenuViewController()
      menu.modalPresentationStyle = .popover
      menu.delegate = self
      var size = UITableViewCell().frame.size
      if SystemVariables.inConnectedApp {
        size.height = size.height * 2.0 + 1.0
      }
      menu.preferredContentSize = size
      menu.popoverPresentationController?.barButtonItem = caller
      self.present(menu, animated: true)
    }
  }

  open func textFieldShouldReturn(_ textField: UITextField) -> Bool {
    if textField.text?.count == 6 {
      DispatchQueue.main.async {
        self.connect(nil)
      }
      textField.resignFirstResponder()
      return false
    }
    return true
  }

  @objc func mark() {
    for vc in self.viewControllers {
      if let form = vc as? Form {
        form.mark()
      }
    }
  }

  @objc public func reset() {
    form.stopHTTPD()
    form.clear()
    form.environment.removeAllObjects()
    form.initThunks.removeAllObjects()
    form.stopWebRTC()
    EventDispatcher.removeDispatchDelegate(form)
    form = nil
    self.viewControllers = []
    let storyboard = UIStoryboard(name: "Main", bundle: nil)
    if let newRoot = storyboard.instantiateInitialViewController() {
      if #available(iOS 13, *) {
        UIApplication.shared.connectedScenes.forEach { UIScene in
          if let windowScene = UIScene as? UIWindowScene {
            windowScene.windows.first?.rootViewController = newRoot
          }
        }
      } else {
        UIApplication.shared.delegate?.window??.rootViewController = newRoot
      }
    }
  }

  private func openProject(named name: String) {
    if Bundle.main.path(forResource: "Screen1", ofType: "yail", inDirectory: "samples/\(name)/") != nil {
      let newapp = BundledApp(named: name, at: "samples/\(name)/")
      newapp.makeCurrent()
      newapp.loadScreen1(form)
      showMenuButton()
    } else {
      view.makeToast("Unable to locate project \(name)")
    }
  }

  private func setPopup(popup: String) {
    phoneStatus.setPopup(popup)
  }

  /**
   * Show the onboarding screen when certain conditions are met.
   *
   * The following two conditions must be true.
   *
   * 1. The new user flag is present
   * 2. The onboarding screen isn't already shown
   *
   * If the onboarding screen is already visible but the flag is false, this will hide the
   * onboarding screen as this indicates the user toggled the Show Welcome Screen switch
   * in the Settings app.
   */
  private func maybeShowOnboardingScreen() {
    guard SystemVariables.newUser && onboardingScreen == nil else {
      if !SystemVariables.newUser {
        // Hide the welcome screen if visible
        onboardingScreen?.dismiss(animated: true, completion: {
          self.onboardingScreen = nil
        })
      }
      if !self.didWifiCheck {
        DispatchQueue.main.async {
          self.checkWifi()
        }
      }
      return
    }

    // Show onboarding
    let vc = storyboard?.instantiateViewController(withIdentifier: "onboard") as! OnboardViewController
    vc.modalPresentationStyle = .fullScreen
    present(vc, animated: true)
    onboardingScreen = vc
    vc.onCompletionHandler = {
      if !self.didWifiCheck {
        self.checkWifi()
      }
    }
  }

  // Implemented in Swift based on aiplayapp/src/edu/mit/appinventor/aicompanion3/Screen1.yail
  private func checkWifi() {
    guard !didWifiCheck else {
      return
    }
    didWifiCheck = true
    if PhoneStatus.GetWifiIpAddress().hasPrefix("Error") {
      notifier1.ShowChooseDialog("Your Device does not appear to have a Wifi Connection",
                                 "No WiFi", "Continue without WiFi", "Exit", false)
    }
  }
}

extension ViewController: UINavigationControllerDelegate {
  public func navigationController(_ navigationController: UINavigationController,
      animationControllerFor operation: UINavigationController.Operation,
      from fromVC: UIViewController,
      to toVC: UIViewController) -> UIViewControllerAnimatedTransitioning? {
    guard let oldForm = fromVC as? Form, let newForm = toVC as? Form else {
      return nil
    }
    oldForm.onPause()
    if operation == .pop {
      oldForm.onDestroy()
    }
    newForm.onResume()
    return nil
  }
}

extension ViewController: WebRTCConnectionDelegate {
  public func webRTCDidGetLocalOffer() {
    connectProgressView?.progress = 0.4
    connectProgressDialog?.message = "Generating routes..."
  }

  public func webRTCDidGetRemoteOffer() {
    connectProgressView?.progress = 0.3
    connectProgressDialog?.message = "Sending local answer..."
  }

  public func webRTCDidGenerateICECandidate() {
    guard let progressView = connectProgressView else {
      return
    }
    progressView.progress = min(0.01 + progressView.progress, 0.9)
  }

  public func webRTCDataChannelOpened() {
    connectProgressDialog?.dismiss(animated: true)
    connectProgressView = nil
    connectProgressDialog = nil
  }
}

private final class CompanionSettingsViewController: UIViewController {
  private let legacyCheckbox: CheckBoxView
  private let versionLabel = UILabel()
  private let ipLabel = UILabel()

  init(legacyCheckbox: CheckBoxView) {
    self.legacyCheckbox = legacyCheckbox
    super.init(nibName: nil, bundle: nil)
  }

  required init?(coder: NSCoder) {
    fatalError("init(coder:) has not been implemented")
  }

  override func viewDidLoad() {
    super.viewDidLoad()
    let textColor: UIColor
    if #available(iOS 13.0, *) {
      view.backgroundColor = .systemBackground
      textColor = .label
    } else {
      view.backgroundColor = .white
      textColor = .black
    }
    if let background = UIImage(named: "Mooning") {
      view.backgroundColor = UIColor(patternImage: background)
    }

    // Use the same native Home back button and navigation appearance as Saved Apps.
    navigationItem.hidesBackButton = false

    let heading = UILabel()
    heading.text = "Settings"
    heading.font = .systemFont(ofSize: 20)
    heading.textColor = textColor
    heading.textAlignment = .center
    heading.accessibilityTraits = .header

    let scrollView = UIScrollView()
    scrollView.translatesAutoresizingMaskIntoConstraints = false
    let content = UIStackView(arrangedSubviews: [heading, legacyCheckbox])
    content.axis = .vertical
    content.alignment = .center
    content.spacing = 12
    content.translatesAutoresizingMaskIntoConstraints = false
    scrollView.addSubview(content)
    view.addSubview(scrollView)

    for label in [versionLabel, ipLabel] {
      label.font = .systemFont(ofSize: 14)
      label.textColor = textColor
      label.textAlignment = .center
      label.numberOfLines = 0
    }
    let footer = UIStackView(arrangedSubviews: [versionLabel, ipLabel])
    footer.axis = .vertical
    footer.spacing = 4
    footer.translatesAutoresizingMaskIntoConstraints = false
    view.addSubview(footer)

    NSLayoutConstraint.activate([
      scrollView.topAnchor.constraint(equalTo: view.safeAreaLayoutGuide.topAnchor, constant: 12),
      scrollView.leadingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.leadingAnchor, constant: 16),
      scrollView.trailingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.trailingAnchor, constant: -16),
      scrollView.bottomAnchor.constraint(equalTo: footer.topAnchor, constant: -16),
      content.topAnchor.constraint(equalTo: scrollView.contentLayoutGuide.topAnchor),
      content.leadingAnchor.constraint(equalTo: scrollView.contentLayoutGuide.leadingAnchor),
      content.trailingAnchor.constraint(equalTo: scrollView.contentLayoutGuide.trailingAnchor),
      content.bottomAnchor.constraint(equalTo: scrollView.contentLayoutGuide.bottomAnchor),
      content.widthAnchor.constraint(equalTo: scrollView.frameLayoutGuide.widthAnchor),
      legacyCheckbox.widthAnchor.constraint(lessThanOrEqualTo: content.widthAnchor),
      footer.leadingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.leadingAnchor, constant: 16),
      footer.trailingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.trailingAnchor, constant: -16),
      footer.bottomAnchor.constraint(equalTo: view.safeAreaLayoutGuide.bottomAnchor, constant: -20)
    ])
  }

  override func viewWillAppear(_ animated: Bool) {
    super.viewWillAppear(animated)
    let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "Unknown"
    versionLabel.text = "Version: \(version)"
    ipLabel.text = "Your IP Address Is: \(PhoneStatus.GetWifiIpAddress())"
  }
}
