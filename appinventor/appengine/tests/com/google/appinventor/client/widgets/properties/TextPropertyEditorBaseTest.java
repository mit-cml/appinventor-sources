// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.widgets.properties;

import com.google.gwt.dom.client.Element;
import com.google.gwt.junit.client.GWTTestCase;
import com.google.gwt.user.client.ui.RootPanel;

/** Tests committing focused property edits without requiring a blur event. */
public class TextPropertyEditorBaseTest extends GWTTestCase {
  private final EditableProperties properties = new EditableProperties(false);
  private int changes;

  private static native Element getActiveElement() /*-{
    return $doc.activeElement;
  }-*/;

  @Override
  public String getModuleName() {
    return "com.google.appinventor.PropertyEditorsTest";
  }

  @Override
  protected void gwtSetUp() {
    properties.addPropertyChangeListener((name, value) -> changes++);
  }

  @Override
  protected void gwtTearDown() {
    // Restore valid text before detaching so invalid-input tests cannot open an alert.
    for (EditableProperty property : properties) {
      property.getEditor().refresh();
    }
    RootPanel.get().clear();
    properties.clear();
  }

  private EditableProperty attach(TextPropertyEditorBase editor, String name, String value) {
    properties.addProperty(name, value, name, "", "", editor,
        EditableProperty.TYPE_NORMAL, "", null);
    RootPanel.get().add(editor);
    editor.textEdit.setFocus(true);
    return properties.getProperty(name);
  }

  /** A draft becomes a property change without moving focus. */
  public void testFocusedTextIsCommittedWithoutBlur() {
    TextPropertyEditor editor = new TextPropertyEditor();
    EditableProperty property = attach(editor, "Text", "old");
    editor.textEdit.setText("new text");
    assertEquals("old", property.getValue());
    assertEquals(0, changes);

    TextPropertyEditorBase.commitActiveEditor();

    assertEquals("new text", property.getValue());
    assertEquals(1, changes);
    assertEquals(editor.textEdit.getElement(), getActiveElement());
  }

  /** Saving must not move the caret or collapse a selection. */
  public void testCommitPreservesSelection() {
    TextPropertyEditor editor = new TextPropertyEditor();
    attach(editor, "Text", "old");
    editor.textEdit.setText("new text");
    editor.textEdit.setSelectionRange(1, 3);

    TextPropertyEditorBase.commitActiveEditor();

    assertEquals(1, editor.textEdit.getCursorPos());
    assertEquals(3, editor.textEdit.getSelectionLength());
  }

  /** Later commits and blur must not schedule the same change again. */
  public void testRepeatedCommitAndLaterBlurDoNotRepeatChanges() {
    TextPropertyEditor editor = new TextPropertyEditor();
    attach(editor, "Text", "old");
    editor.textEdit.setText("new");

    TextPropertyEditorBase.commitActiveEditor();
    TextPropertyEditorBase.commitActiveEditor();
    editor.textEdit.setFocus(false);

    assertEquals(1, changes);
  }

  /** Multiline editors use the same commit path. */
  public void testTextAreaIsCommitted() {
    TextAreaPropertyEditor editor = new TextAreaPropertyEditor();
    EditableProperty property = attach(editor, "Text", "old");
    editor.textEdit.setText("first line\nsecond line");

    TextPropertyEditorBase.commitActiveEditor();

    assertEquals("first line\nsecond line", property.getValue());
  }

  /** An unfinished numeric input is preserved for correction, without an alert. */
  public void testInvalidNumberIsNotCommittedOrDiscarded() {
    IntegerPropertyEditor editor = new IntegerPropertyEditor();
    EditableProperty property = attach(editor, "Number", "42");
    editor.textEdit.setText("-");

    TextPropertyEditorBase.commitActiveEditor();

    assertEquals("42", property.getValue());
    assertEquals("-", editor.textEdit.getText());
    assertEquals(0, changes);
    assertEquals(editor.textEdit.getElement(), getActiveElement());
  }

  /** Saving must not commit a draft from an inactive editor. */
  public void testOnlyFocusedEditorIsCommitted() {
    TextPropertyEditor first = new TextPropertyEditor();
    final EditableProperty firstProperty = attach(first, "First", "first");
    TextPropertyEditor second = new TextPropertyEditor();
    final EditableProperty secondProperty = attach(second, "Second", "second");
    first.textEdit.setText("inactive draft");
    second.textEdit.setText("active draft");

    TextPropertyEditorBase.commitActiveEditor();

    assertEquals("first", firstProperty.getValue());
    assertEquals("active draft", secondProperty.getValue());
  }

  /** A removed component must not remain the target of a later save. */
  public void testDetachedEditorIsNotCommitted() {
    TextPropertyEditor editor = new TextPropertyEditor();
    final EditableProperty property = attach(editor, "Text", "old");
    RootPanel.get().remove(editor);
    editor.textEdit.setText("detached draft");

    TextPropertyEditorBase.commitActiveEditor();

    assertEquals("old", property.getValue());
    assertEquals(0, changes);
  }

  /** An orphaned property must not remain the target of a later save. */
  public void testOrphanedEditorIsNotCommitted() {
    TextPropertyEditor editor = new TextPropertyEditor();
    final EditableProperty property = attach(editor, "Text", "old");
    editor.orphan();
    editor.textEdit.setText("orphaned draft");

    TextPropertyEditorBase.commitActiveEditor();

    assertEquals("old", property.getValue());
    assertEquals(0, changes);
  }
}
