// Copyright © 2026 Massachusetts Institute of Technology. All rights reserved.

suite('Companion version dialog', function() {
  var originalState, originalUrl, originalVersions, originalPreferred;
  var originalDialog, originalMakeQr, dialogs, qrUrls;
  var originalDisconnect, originalHideProgress, originalWebrtc;

  setup(function() {
    originalState = top.ReplState;
    originalUrl = top.COMPANION_UPDATE_URL1;
    originalVersions = top.ACCEPTABLE_COMPANIONS;
    originalPreferred = top.PREFERRED_COMPANION;
    originalDialog = Blockly.Util.Dialog;
    originalMakeQr = Blockly.ReplMgr.makeqrcode;
    originalDisconnect = top.BlocklyPanel_indicateDisconnect;
    originalHideProgress = top.ConnectProgressBar_hide;
    originalWebrtc = top.usewebrtc;
    top.BlocklyPanel_indicateDisconnect = function() {};
    top.ConnectProgressBar_hide = function() {};
    top.COMPANION_UPDATE_URL1 = '';
    top.ACCEPTABLE_COMPANIONS = ['2.82'];
    top.PREFERRED_COMPANION = '2.82';
    qrUrls = [];
    dialogs = [];
    Blockly.ReplMgr.makeqrcode = function(url) {
      qrUrls.push(url);
      return '<img src="qr">';
    };
    Blockly.Util.Dialog = function(title, message, ok, modal, cancel, size, callback) {
      dialogs.push({title: title, message: message, ok: ok, cancel: cancel, callback: callback});
      this.hide = function() {};
    };
  });

  teardown(function() {
    top.ReplState = originalState;
    top.COMPANION_UPDATE_URL1 = originalUrl;
    top.ACCEPTABLE_COMPANIONS = originalVersions;
    top.PREFERRED_COMPANION = originalPreferred;
    Blockly.Util.Dialog = originalDialog;
    Blockly.ReplMgr.makeqrcode = originalMakeQr;
    top.BlocklyPanel_indicateDisconnect = originalDisconnect;
    top.ConnectProgressBar_hide = originalHideProgress;
    top.usewebrtc = originalWebrtc;
  });

  test('Shows both platforms, versions and connection choices', function() {
    top.ReplState = {android: true, version: 'old'};
    Blockly.ReplMgr.rendezvousDone();
    var dialog = dialogs[0];
    chai.assert.equal(dialog.title, Blockly.Msg.REPL_COMPANION_UPDATE_TITLE);
    chai.assert.include(dialog.message, Blockly.Msg.REPL_COMPANION_UPDATE_IOS);
    chai.assert.include(dialog.message, Blockly.Msg.REPL_COMPANION_UPDATE_ANDROID);
    chai.assert.include(dialog.message, 'old');
    chai.assert.include(dialog.message, '2.82');
    chai.assert.equal(dialog.ok, Blockly.Msg.REPL_CANCEL);
    chai.assert.equal(dialog.cancel, Blockly.Msg.REPL_COMPANION_CONNECT_ANYWAY);
    dialog.callback(Blockly.Msg.REPL_CANCEL);
  });

  test('Offers a QR link when an APK URL is configured', function() {
    top.COMPANION_UPDATE_URL1 = '/companion.apk';
    top.ReplState = {android: true, version: 'old'};
    Blockly.ReplMgr.rendezvousDone();
    chai.assert.include(dialogs[0].message, 'companion-update-qr');
    chai.assert.include(dialogs[0].message, 'companion-update-install');
    var link = document.createElement('a');
    link.id = 'companion-update-qr';
    document.body.appendChild(link);
    try {
      link.click();
      chai.assert.deepEqual(qrUrls, [top.location.origin + '/companion.apk']);
      chai.assert.include(dialogs[1].message, top.location.origin + '/companion.apk');
    } finally {
      document.body.removeChild(link);
      dialogs[0].callback(Blockly.Msg.REPL_CANCEL);
    }
  });

  test('The install link opens translated installation guidance', function() {
    top.COMPANION_UPDATE_URL1 = '/companion.apk';
    top.ReplState = {android: true, version: 'old'};
    Blockly.ReplMgr.rendezvousDone();
    var link = document.createElement('a');
    link.id = 'companion-update-install';
    document.body.appendChild(link);
    try {
      link.click();
      chai.assert.equal(dialogs[1].message, Blockly.Msg.REPL_COMPANION_UPDATE_INSTALL_HELP);
    } finally {
      document.body.removeChild(link);
      dialogs[0].callback(Blockly.Msg.REPL_CANCEL);
    }
  });

  test('Does not show an APK link over USB or without a configured URL', function() {
    var message = Blockly.ReplMgr.companionUpdateMessage(null, false, null);
    chai.assert.include(message, Blockly.Msg.REPL_COMPANION_UPDATE_ANDROID_NO_URL);
    chai.assert.notInclude(message, 'companion-update-qr');
    top.COMPANION_UPDATE_URL1 = '/companion.apk';
    top.ReplState = {android: true, version: 'old', isUSB: true};
    Blockly.ReplMgr.rendezvousDone();
    chai.assert.notInclude(dialogs[0].message, 'companion-update-qr');
    dialogs[0].callback(Blockly.Msg.REPL_CANCEL);
  });

  test('Escapes reported version text', function() {
    var message = Blockly.ReplMgr.companionUpdateMessage('<script>', true, null);
    chai.assert.include(message, '&lt;script&gt;');
    chai.assert.notInclude(message, '<script>');
  });

  test('Cancel and Connect Anyway report the selected decision', function() {
    var decisions = [];
    Blockly.ReplMgr.showCompanionUpdateDialog('old', true, '/companion.apk', function(value) {
      decisions.push(value);
    });
    dialogs[0].callback(Blockly.Msg.REPL_CANCEL);
    Blockly.ReplMgr.showCompanionUpdateDialog('old', true, '/companion.apk', function(value) {
      decisions.push(value);
    });
    dialogs[1].callback(Blockly.Msg.REPL_COMPANION_CONNECT_ANYWAY);
    chai.assert.deepEqual(decisions, [false, true]);
  });

  test('Warns for an iOS Companion without a reported version', function() {
    top.ReplState = {android: false};
    Blockly.ReplMgr.rendezvousDone();
    chai.assert.lengthOf(dialogs, 1);
    chai.assert.include(dialogs[0].message, Blockly.Msg.REPL_COMPANION_UPDATE_IOS);
    dialogs[0].callback(Blockly.Msg.REPL_CANCEL);
  });

  test('Connect Anyway continues the pending connection', function(done) {
    top.ReplState = {android: true, version: 'old', webrtc: true};
    var context = {
      rsState: Blockly.ReplMgr.rsState,
      putYail: function() {
        try {
          chai.assert.equal(top.ReplState.state, Blockly.ReplMgr.rsState.ASSET);
          done();
        } catch (error) {
          done(error);
        }
      }
    };
    Blockly.ReplMgr.rendezvousDone.call(context);
    dialogs[0].callback(Blockly.Msg.REPL_COMPANION_CONNECT_ANYWAY);
  });
});
