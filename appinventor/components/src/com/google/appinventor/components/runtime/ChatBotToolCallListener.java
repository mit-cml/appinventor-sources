// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import com.google.appinventor.components.runtime.chatbot.ChatBotToken;

import java.util.List;

/**
 * Listener for tool calls returned by a ChatBot.
 */
public interface ChatBotToolCallListener {
  /**
   * Called on the UI thread when the ChatBot receives tool calls.
   */
  void onToolCalls(List<ChatBotToken.toolcall> calls);

  /**
   * Returns the tool definitions available to this listener's Agent.
   */
  List<ChatBotToken.tooldef> getToolDefinitions();
}
