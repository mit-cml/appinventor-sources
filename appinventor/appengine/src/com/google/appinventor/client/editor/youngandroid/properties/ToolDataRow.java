// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2025 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.youngandroid.properties;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.Scheduler;

import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.dom.client.KeyDownEvent;
import com.google.gwt.event.dom.client.KeyDownHandler;

import com.google.gwt.json.client.JSONObject;
import com.google.gwt.json.client.JSONString;
import com.google.gwt.json.client.JSONValue;
import com.google.gwt.json.client.JSONBoolean;

import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiField;
import com.google.gwt.uibinder.client.UiHandler;

import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.FocusPanel;
import com.google.gwt.user.client.ui.Image;
import com.google.gwt.user.client.ui.InlineLabel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.PopupPanel;
import com.google.gwt.user.client.ui.TextBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gwt.user.client.ui.CheckBox;

/**
 * A single editable row in the ListView ListData editor dialog.
 *
 * <p>Each row is a "thumbnail-forward" card built from real, focusable widgets: an image thumbnail
 * (which opens an asset picker when clicked), a {@link TextBox} for the main text, an optional
 * {@link TextBox} for the detail text and a delete {@link Button}. The detail and image widgets are
 * shown or hidden according to the current ListView layout, mirroring the per-layout column logic the
 * old {@code CellTable} performed.
 *
 * <p>The row owns its backing {@link JSONObject}: {@link #toJsonObject()} writes the current widget
 * values back into it and returns it, preserving any keys that belong to other layouts so the saved
 * JSON stays identical to the previous implementation.
 */
public class ToolDataRow extends Composite {

  interface ToolDataRowUiBinder extends UiBinder<FlowPanel, ToolDataRow> {}

  private static final ToolDataRowUiBinder UI_BINDER =
      GWT.create(ToolDataRowUiBinder.class);

  /** Sentinel value used by the ListData JSON for "no image". */
  private static final String NO_IMAGE = "None";

  /** Column identifiers used for column-preserving Up/Down navigation between rows. */
  static final int COL_THUMB = 0;
  static final int COL_MAIN = 1;
  static final int COL_DETAIL = 2;

  /** Lets the dialog react to per-row keyboard actions (delete, Enter-to-add, Up/Down navigation). */
  interface Callbacks {
    /** The row deleted itself; the dialog should refresh its item count. */
    void onRowDeleted();

    /** Enter was pressed in a text field: append a new row and focus its first field. */
    void onEnterAddRow();

    /** Up/Down was pressed: move focus {@code deltaRows} away from {@code from}, same {@code column}. */
    void onMoveFocus(ToolDataRow from, int deltaRows, int column);
  }

  @UiField FlowPanel container;
  // @UiField FlowPanel thumbColumn;
  // @UiField FocusPanel thumbTile;
  // @UiField Label thumbName;
  // @UiField TextBox mainText;
  // @UiField TextBox detailText;
  @UiField TextBox name;
  @UiField TextBox description;
  @UiField TextBox type;
  @UiField CheckBox required;
  @UiField Button delete;

  private final JSONObject item;
  // private final boolean showDetail;
  // private final boolean showImage;
  // private final List<String> imageChoices;
  // private final Map<String, String> imageUrls;
  private final Callbacks callbacks;

  /** The currently selected image asset name (or {@link #NO_IMAGE}). */
  private String selectedImage = NO_IMAGE;

  /**
   * @param item the backing data for this row (mutated in place by {@link #toJsonObject()})
   * @param showDetail whether the detail text field applies to the current layout
   * @param showImage whether the image picker applies to the current layout
   * @param imageChoices the asset names (including "None") offered by the picker
   * @param imageUrls map from asset name to a previewable URL (no entry for "None")
   * @param callbacks hooks the dialog uses to react to this row's keyboard actions
   */
  ToolDataRow(JSONObject item, Callbacks callbacks) {
    this.item = item;
    // this.showDetail = showDetail;
    // this.showImage = showImage;
    // this.imageChoices = imageChoices;
    // this.imageUrls = imageUrls;
    this.callbacks = callbacks;
    initWidget(UI_BINDER.createAndBindUi(this));

    delete.setText("×");  // multiplication sign, used as a compact close/delete glyph
    // Keep the visible glyph short but expose the real action name to assistive tech.
    delete.getElement().setAttribute("aria-label", MESSAGES.deleteButton());
    delete.setTitle(MESSAGES.deleteButton());

    // mainText.setText(getString("Text1"));
    // addKeyNav(mainText, COL_MAIN);

    name.setText(getString("name"));
    description.setText(getString("description"));
    type.setText(getString("type"));
    required.setValue(getBoolean("required"));

    // if (showDetail) {
    //   detailText.setText(getString("Text2"));
    //   addKeyNav(detailText, COL_DETAIL);
    // } else {
    //   detailText.setVisible(false);
    // }

    // if (showImage) {
    //   selectedImage = normalizeImage(getString("Image"));
    //   updateThumbnail();
    //   thumbTile.getElement().setTabIndex(0);
    //   thumbTile.getElement().setAttribute("aria-label", MESSAGES.listDataImageHeader());
    //   thumbTile.addClickHandler(new ClickHandler() {
    //     @Override
    //     public void onClick(ClickEvent event) {
    //       openImagePicker();
    //     }
    //   });
    //   thumbTile.addKeyDownHandler(new KeyDownHandler() {
    //     @Override
    //     public void onKeyDown(KeyDownEvent event) {
    //       int key = event.getNativeKeyCode();
    //       if (key == KeyCodes.KEY_ENTER || key == KeyCodes.KEY_SPACE) {
    //         event.preventDefault();
    //         openImagePicker();
    //       } else if (key == KeyCodes.KEY_UP) {
    //         event.preventDefault();
    //         callbacks.onMoveFocus(ToolDataRow.this, -1, COL_THUMB);
    //       } else if (key == KeyCodes.KEY_DOWN) {
    //         event.preventDefault();
    //         callbacks.onMoveFocus(ToolDataRow.this, 1, COL_THUMB);
    //       }
    //     }
    //   });
    // } else {
    //   thumbColumn.setVisible(false);
    // }
  }

  /** Writes the current widget values back into the backing item and returns it. */
  JSONObject toJsonObject() {
    item.put("name", new JSONString(name.getText()));
    item.put("description", new JSONString(description.getText()));
    item.put("type", new JSONString(type.getText()));
    item.put("required",JSONBoolean.getInstance(required.getValue()));
  return item;
  }

  /** Returns the string value for {@code key}, or "" if absent or not a string. */
  private String getString(String key) {
    if (item.containsKey(key)) {
      JSONValue value = item.get(key);
      JSONString stringValue = value.isString();
      if (stringValue != null) {
        return stringValue.stringValue();
      }
    }
    return "";
  }

  private boolean getBoolean(String key) {
  if (item.containsKey(key)) {
    JSONValue value = item.get(key);
    JSONBoolean booleanValue = value.isBoolean();
    return booleanValue != null && booleanValue.booleanValue();
  }
  return false;
}

  // /** Maps a stored image value to a valid choice, falling back to "None". */
  // private String normalizeImage(String value) {
  //   return imageChoices.contains(value) ? value : NO_IMAGE;
  // }

  // /** Renders the thumbnail tile and filename label for the current selection. */
  // private void updateThumbnail() {
  //   String url = imageUrls.get(selectedImage);
  //   if (url != null) {
  //     Image image = new Image(url);
  //     thumbTile.setWidget(image);
  //     thumbTile.addStyleName("lie-thumb-filled");
  //     thumbName.setText(selectedImage);
  //     thumbName.setTitle(selectedImage);
  //   } else {
  //     thumbTile.setWidget(new InlineLabel("IMG"));
  //     thumbTile.removeStyleName("lie-thumb-filled");
  //     thumbName.setText(NO_IMAGE);
  //     thumbName.setTitle(NO_IMAGE);
  //   }
  // }

  // /** Opens the asset picker anchored to the thumbnail tile. */
  // private void openImagePicker() {
  //   AssetImagePicker picker = new AssetImagePicker(imageChoices, imageUrls, selectedImage,
  //       new AssetImagePicker.Callback() {
  //         @Override
  //         public void onImageSelected(String name) {
  //           selectedImage = name;
  //           updateThumbnail();
  //           thumbTile.setFocus(true);  // return focus to the tile after choosing
  //         }
  //       });
  //   picker.showRelativeTo(thumbTile);
  //   picker.focusSelected();
  // }

  @UiHandler("delete")
  void onDeleteClicked(ClickEvent event) {
    removeFromParent();
    if (callbacks != null) {
      callbacks.onRowDeleted();
    }
  }

  /**
   * Wires Enter (append a new row) and Up/Down (column-preserving row navigation) on {@code box}, so
   * data can be entered without the mouse. Tab/Shift-Tab still move between fields natively.
   */
  private void addKeyNav(TextBox box, final int column) {
    box.addKeyDownHandler(new KeyDownHandler() {
      @Override
      public void onKeyDown(KeyDownEvent event) {
        switch (event.getNativeKeyCode()) {
          case KeyCodes.KEY_ENTER:
            event.preventDefault();
            callbacks.onEnterAddRow();
            break;
          case KeyCodes.KEY_UP:
            event.preventDefault();
            callbacks.onMoveFocus(ToolDataRow.this, -1, column);
            break;
          case KeyCodes.KEY_DOWN:
            event.preventDefault();
            callbacks.onMoveFocus(ToolDataRow.this, 1, column);
            break;
          default:
            break;
        }
      }
    });
  }

  /** Moves keyboard focus to the given column of this row, falling back to the main text field. */
  // void focusColumn(int column) {
  //   if (column == COL_THUMB && showImage) {
  //     thumbTile.setFocus(true);
  //   } else if (column == COL_DETAIL && showDetail) {
  //     detailText.setFocus(true);
  //   } else {
  //     mainText.setFocus(true);
  //   }
  // }

  void focusColumn(int column) {

  }

  /** Focuses the first cell of the row: the image tile if the layout has one, else the main text. */
  void focusFirstCell() {
    // focusColumn(COL_THUMB);  // COL_THUMB falls back to the main text field when there is no image
  }

  /**
   * A small popup that lists "None" plus every project image asset (with a preview swatch) and
   * reports the chosen asset name back through {@link Callback}. This realizes Susan's preferred
   * interaction: clicking the row thumbnail opens this picker rather than using a dropdown.
   */
  static class AssetImagePicker extends PopupPanel {

    interface Callback {
      void onImageSelected(String name);
    }

    /** The focusable choice tiles, in display order, for arrow-key navigation. */
    private final List<FocusPanel> items = new ArrayList<FocusPanel>();

    /** Index of the tile to focus when the picker opens (the current selection, else the first). */
    private int selectedIndex = 0;

    AssetImagePicker(List<String> choices, Map<String, String> urls, String current,
        final Callback callback) {
      super(true, false);  // autoHide, non-modal
      setAnimationEnabled(true);

      FlowPanel list = new FlowPanel();
      list.setStyleName("lie-picker");

      for (final String name : choices) {
        final FocusPanel item = new FocusPanel();
        item.setStyleName("lie-picker-item");
        if (name.equals(current)) {
          item.addStyleName("lie-picker-selected");
          selectedIndex = items.size();
        }
        item.getElement().setTabIndex(0);

        FlowPanel row = new FlowPanel();
        row.setStyleName("lie-picker-itemrow");

        FlowPanel swatch = new FlowPanel();
        swatch.setStyleName("lie-picker-swatch");
        String url = urls.get(name);
        if (url != null) {
          swatch.add(new Image(url));
        }
        row.add(swatch);

        Label nameLabel = new Label(name);
        nameLabel.setStyleName("lie-picker-name");
        row.add(nameLabel);

        item.setWidget(row);
        item.addClickHandler(new ClickHandler() {
          @Override
          public void onClick(ClickEvent event) {
            callback.onImageSelected(name);
            hide();
          }
        });
        item.addKeyDownHandler(new KeyDownHandler() {
          @Override
          public void onKeyDown(KeyDownEvent event) {
            switch (event.getNativeKeyCode()) {
              case KeyCodes.KEY_ENTER:
              case KeyCodes.KEY_SPACE:
                event.preventDefault();
                callback.onImageSelected(name);
                hide();
                break;
              case KeyCodes.KEY_UP:
                event.preventDefault();
                focusItem(items.indexOf(item) - 1);
                break;
              case KeyCodes.KEY_DOWN:
                event.preventDefault();
                focusItem(items.indexOf(item) + 1);
                break;
              case KeyCodes.KEY_ESCAPE:
                event.preventDefault();
                hide();
                break;
              default:
                break;
            }
          }
        });
        items.add(item);
        list.add(item);
      }

      setWidget(list);
    }

    /** Focuses the choice tile at {@code index}, clamped to the valid range. */
    private void focusItem(int index) {
      if (items.isEmpty()) {
        return;
      }
      int clamped = Math.max(0, Math.min(index, items.size() - 1));
      items.get(clamped).setFocus(true);
    }

    /** Moves keyboard focus into the picker (the current selection). Call after showing. */
    void focusSelected() {
      Scheduler.get().scheduleDeferred(new Scheduler.ScheduledCommand() {
        @Override
        public void execute() {
          focusItem(selectedIndex);
        }
      });
    }
  }
}
