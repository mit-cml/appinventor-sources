// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.utils;

/**
 * Helpers for copying text to the system clipboard from client code.
 */
public final class ClipboardUtil {

  private ClipboardUtil() {
  }

  /**
   * Copies {@code text} to the clipboard. Tries the asynchronous Clipboard API first, then
   * {@code document.execCommand('copy')}. If both fail, nothing happens.
   *
   * @param text the text to copy
   */
  public static native void copyText(String text) /*-{
    var fallback = $entry(function() {
      var input = $doc.createElement('textarea');
      input.value = text;
      input.style.position = 'fixed';
      input.style.opacity = '0';
      $doc.body.appendChild(input);
      var previousFocus = $doc.activeElement;
      try {
        input.focus();
        input.select();
        $doc.execCommand('copy');
      } catch (e) {
        // Copying is not available; the code stays visible on screen.
      } finally {
        $doc.body.removeChild(input);
        if (previousFocus) {
          previousFocus.focus();
        }
      }
    });
    if ($wnd.navigator.clipboard && $wnd.navigator.clipboard.writeText) {
      $wnd.navigator.clipboard.writeText(text)['catch'](fallback);
    } else {
      fallback();
    }
  }-*/;

  /**
   * Copies the text that is currently selected on the page to the clipboard. This is meant to be
   * called while handling a Ctrl/Cmd-C key press that a modal popup would otherwise swallow.
   * Does nothing if no text is selected.
   */
  public static native void copySelection() /*-{
    var selection = $wnd.getSelection ? $wnd.getSelection().toString() : '';
    if (!selection) {
      return;
    }
    var copied = false;
    try {
      copied = $doc.execCommand('copy');
    } catch (e) {
      copied = false;
    }
    if (!copied && $wnd.navigator.clipboard && $wnd.navigator.clipboard.writeText) {
      $wnd.navigator.clipboard.writeText(selection)['catch'](function() {});
    }
  }-*/;
}
