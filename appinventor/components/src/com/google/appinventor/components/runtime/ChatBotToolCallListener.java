// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

/**
 * Listener for tool calls returned by a ChatBot.
 */
public interface ChatBotToolCallListener {
  /**
   * Called on the UI thread when the ChatBot receives a tool call.
   */
  void onToolCall(String callID, String toolName, String arguments);
}
