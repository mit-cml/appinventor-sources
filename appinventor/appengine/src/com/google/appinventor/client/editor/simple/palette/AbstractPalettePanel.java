// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2017 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.simple.palette;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.editor.designer.DesignerEditor;
import com.google.appinventor.client.editor.simple.components.MockComponent;
import com.google.appinventor.client.editor.simple.components.i18n.ComponentTranslationTable;
import com.google.appinventor.client.editor.simple.components.utils.PropertiesUtil;
import com.google.appinventor.client.editor.youngandroid.DesignToolbar;
import com.google.appinventor.client.json.JsArray;
import com.google.appinventor.common.version.AppInventorFeatures;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.shared.simple.ComponentDatabaseChangeListener;
import com.google.appinventor.shared.simple.ComponentDatabaseInterface;
import com.google.gwt.core.client.JsArrayString;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.dom.client.Element;
import com.google.gwt.event.dom.client.BlurEvent;
import com.google.gwt.event.dom.client.BlurHandler;
import com.google.gwt.event.dom.client.ChangeEvent;
import com.google.gwt.event.dom.client.ChangeHandler;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.dom.client.KeyDownEvent;
import com.google.gwt.event.dom.client.KeyDownHandler;
import com.google.gwt.event.dom.client.KeyPressEvent;
import com.google.gwt.event.dom.client.KeyPressHandler;
import com.google.gwt.event.dom.client.KeyUpEvent;
import com.google.gwt.event.dom.client.KeyUpHandler;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.RootPanel;
import com.google.gwt.user.client.ui.TextBox;
import com.google.gwt.user.client.ui.Widget;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import static com.google.appinventor.client.Ode.MESSAGES;

/**
 * Base implementation for the palette panel.
 *
 * @author ewpatton@mit.edu (Evan W. Patton)
 */
public abstract class AbstractPalettePanel<
    T extends ComponentDatabaseInterface,
    U extends DesignerEditor<?, ?, ?, T, ?>>
    extends Composite implements SimplePalettePanel, ComponentDatabaseChangeListener {
  private static final Logger LOG = Logger.getLogger(AbstractPalettePanel.class.getName());
  // Component database: information about components (including their properties and events)
  private T componentDatabase;

  // Associated editor
  protected U editor;

  protected final Map<ComponentCategory, PaletteHelper> paletteHelpers;

  protected final CollapsablePanel stackPalette;

  // store Component Type along with SimplePaleteItem to enable removal of components
  private final Map<String, SimplePaletteItem> simplePaletteItems;

  // Currently active filter
  protected Filter filter = IDENTITY;

  private final ComponentFactory factory;

  private final ComponentCategory[] categories;

  private DropTargetProvider dropTargetProvider;

  // panel that holds all palette items
  private final FlowPanel panel;

  // Map translated component names to English names
  private final Map<String, String> translationMap;

  private final TextBox searchText;
  private final FlowPanel searchResults;
  private Element previousFocus;
  private JsArrayString arrayString = (JsArrayString) JsArrayString.createArray();
  private String lastSearch = "";
  private Map<String, SimplePaletteItem> searchSimplePaletteItems = new HashMap<String, SimplePaletteItem>();
  private Scheduler.ScheduledCommand rebuild = null;

  /**
   * The Filter interface is used by the palette panel to determine what components
   * to show. By default, an identity filter is used (everything is shown). Other
   * implementations may override the filter by calling {@link #setFilter(Filter, boolean)}.
   *
   * @author ewpatton@mit.edu (Evan W. Patton)
   */
  public interface Filter {
    /**
     * Tests whether the given component type should be shown in the palette.
     * @param componentTypeName The component type to check.
     * @return True if the component should be shown, otherwise false.
     */
    boolean shouldShowComponent(String componentTypeName);

    /**
     * Tests whether the extensions panel should be shown.
     * @return True if extensions are allowed, otherwise false.
     */
    boolean shouldShowExtensions();
  }

  // Identity filter implementation
  protected static final Filter IDENTITY = new Filter() {
    @Override
    public boolean shouldShowComponent(String componentTypeName) {
      return true;
    }

    @Override
    public boolean shouldShowExtensions() {
      return true;
    }
  };

  protected AbstractPalettePanel(U editor, ComponentFactory componentFactory) {
    this(editor, componentFactory, ComponentCategory.values());
  }

  protected AbstractPalettePanel(U editor, ComponentFactory componentFactory,
      ComponentCategory... categories) {
    this.editor = editor;
    this.categories = categories;
    componentDatabase = editor.getComponentDatabase();
    factory = componentFactory;

    stackPalette = new CollapsablePanel();
    stackPalette.setStylePrimaryName("ode-CollapsablePanel");

    paletteHelpers = new HashMap<ComponentCategory, PaletteHelper>();

    simplePaletteItems = new HashMap<String, SimplePaletteItem>();

    translationMap = new HashMap<String, String>();
    panel = new FlowPanel();
    panel.setWidth("100%");

    for (String component : componentDatabase.getComponentNames()) {
      String translationName = ComponentTranslationTable.getComponentName(component).toLowerCase();
      arrayString.push(translationName);
      translationMap.put(translationName, component);
    }

    searchText = new TextBox();
    searchText.setWidth("100%");
    searchText.getElement().setPropertyString("placeholder", MESSAGES.searchComponents());
    searchText.getElement().setAttribute("style",
        "display: block; width: 100%; box-sizing: border-box; height: 48px; "
            + "padding: 12px 14px; font-size: 14px; margin: 0;");
    searchText.getElement().setAttribute("aria-label", MESSAGES.paletteSearchAriaLabel());

    searchText.addKeyUpHandler(new SearchKeyUpHandler());
    searchText.addKeyPressHandler(new ReturnKeyHandler());
    searchText.addKeyDownHandler(new EscapeKeyDownHandler());
    searchText.addBlurHandler(new BlurHandler() {
      @Override
      public void onBlur(BlurEvent event) {
        doSearch();
      }
    });
    searchText.addChangeHandler(new ChangeHandler() {
      @Override
      public void onChange(ChangeEvent event) {
        doSearch();
      }
    });

    /* User presses the slash key, the search text box is focused */
    RootPanel.get().addDomHandler(new KeyDownHandler() {
      @Override
      public void onKeyDown(KeyDownEvent event) {
        DesignToolbar designToolbar = Ode.getInstance().getDesignToolbar();
        if (designToolbar.currentView == DesignToolbar.View.DESIGNER && event.getNativeKeyCode() == 191
                && !shouldSuppressShortcuts() && !event.isAltKeyDown()) {
          {
            event.preventDefault();
            previousFocus = getActiveElement();
            searchText.setFocus(true);
          }
        }
      }
    }, KeyDownEvent.getType());

    panel.add(searchText);
    panel.setWidth("100%");

    searchResults = new FlowPanel();
    searchResults.setWidth("100%");
    searchResults.getElement().setAttribute("role", "list");
    searchResults.getElement().setAttribute("aria-label", MESSAGES.paletteSearchResultsAriaLabel());
    stackPalette.setWidth("100%");

    initWidget(panel);
    panel.getElement().setAttribute("role", "region");
    panel.getElement().setAttribute("aria-label", MESSAGES.paletteAriaLabel());
    panel.add(searchResults);
    panel.add(stackPalette);

    for (ComponentCategory category : categories) {
      if (showCategory(category)) {
        addComponentCategory(category);
      }
    }
    stackPalette.show(0);
  }

  /**
   * Set the filter (if any) for filtering components in the palette. If null
   * is provided for {@code filter}, all components will be shown (identity filter).
   * @param filter A filter instance used for filtering.
   * @param selectFirst If true, selects the first valid stack after applying the filter.
   */
  public void setFilter(Filter filter, boolean selectFirst) {
    this.filter = filter == null ? IDENTITY : filter;
    reloadComponents();
    if (selectFirst) {
      stackPalette.show(0);
    }
  }

  /**
   * Set the active editor that will receive palette items dragged from the panel.
   * @param editor The active form editor.
   */
  public void setActiveEditor(U editor) {
    if (this.editor.equals(editor)) {
      return;  // already the current editor.
    }
    this.editor = editor;
    componentDatabase = editor.getComponentDatabase();
    reloadComponents();
  }

  /**
   *  Automatic search and list results as users input the string
   */
  private class SearchKeyUpHandler implements KeyUpHandler {
    @Override
    public void onKeyUp(KeyUpEvent event) {
      doSearch();
    }
  }

  /**
   *  Users press escapte button, results and searchText will be cleared
   */
  private class EscapeKeyDownHandler implements KeyDownHandler {
    @Override
    public void onKeyDown(KeyDownEvent event) {
      if (event.getNativeKeyCode() == KeyCodes.KEY_ESCAPE) {
        event.preventDefault();
        event.stopPropagation();
        searchResults.clear();
        searchText.setText("");
        lastSearch = "";
        doSearch();
        if (previousFocus != null && canReceiveFocus(previousFocus)) {
          previousFocus.focus();
        } else {
          searchText.getElement().blur();
        }
      }
    }
  }

  /**
   *  Users press enter button, results will be added to searchResults panel
   */
  private class ReturnKeyHandler implements KeyPressHandler {
     @Override
      public void onKeyPress(KeyPressEvent event) {
        switch (event.getCharCode()) {
          case KeyCodes.KEY_END:
          case KeyCodes.KEY_DELETE:
          case KeyCodes.KEY_BACKSPACE:
            doSearch();
            break;
        }
      }
  }

  private void doSearch() {
    doSearch(false);
  }

  /**
   *  User clicks on searchButton and results will be added to searchResults panel
   */
  private void doSearch(boolean force) {
    String search_str = searchText.getText().trim().toLowerCase();
    if (search_str.equals(lastSearch) && !force) {
      // nothing to do here.
      return;
    }
    // Empty strings will return nothing
    if (search_str.length() != 0) {
      long start = System.currentTimeMillis();
      // Remove previous search results
      searchResults.clear();
      Iterable<String> allComponents = filter(search_str);
      for (String name : allComponents) {
        if (translationMap.containsKey(name)) {
          final String codeName = translationMap.get(name);
          if (simplePaletteItems.containsKey(codeName)) {
            searchResults.add(searchSimplePaletteItems.get(codeName));
          }
        }
      }
    } else {
      searchResults.clear();
    }
    lastSearch = search_str;
  }

  private static boolean showCategory(ComponentCategory category) {
    if (category == ComponentCategory.UNINITIALIZED) {
      return false;
    }
    // We should only show FUTURE components if the future feature flag is enabled...
    if (category == ComponentCategory.FUTURE &&
        !AppInventorFeatures.enableFutureFeatures()) {
      return false;
    }
    if (category == ComponentCategory.INTERNAL &&
        !AppInventorFeatures.showInternalComponentsCategory()) {
      return false;
    }
    return true;
  }

  /**
   * Loads all components to be shown on this palette.  Specifically, for
   * each component (except for those whose category is UNINITIALIZED, or
   * whose category is INTERNAL and we're running on a production server,
   * or who are specifically marked as not to be shown on the palette),
   * this creates a corresponding {@link SimplePaletteItem} with the passed
   * {@link DropTargetProvider} and adds it to the panel corresponding to
   * its category.
   *
   * @param dropTargetProvider provider of targets that palette items can be
   *                           dropped on
   */
  public void loadComponents() {
    for (ComponentCategory category : ComponentCategory.values()) {
      if (showCategory(category)) {
        addComponentCategory(category);
      }
    }
    for (String component : componentDatabase.getComponentNames()) {
      addComponent(component);
    }
    stackPalette.show(0);
  }

  public void reloadComponentsFromSet(Set<String> set) {
    clearComponents();
    for (String component : set) {
      addComponent(component);
    }
    stackPalette.show(0);
  }

  @Override
  public void configureComponent(MockComponent mockComponent) {
    String componentType = mockComponent.getType();
    PropertiesUtil.populateProperties(mockComponent,
        componentDatabase.getPropertyDefinitions(componentType), editor);
  }

  /**
   *  Loads a single Component to Palette. Used for adding Components.
   */
  @Override
  public void addComponent(String componentTypeName) {
    if (simplePaletteItems.containsKey(componentTypeName)) { // We are upgrading
      removeComponent(componentTypeName);
    }
    int version = componentDatabase.getComponentVersion(componentTypeName);
    String versionName = componentDatabase.getComponentVersionName(componentTypeName);
    String dateBuilt = componentDatabase.getComponentBuildDate(componentTypeName);
    String helpString = componentDatabase.getHelpString(componentTypeName);
    String helpUrl = componentDatabase.getHelpUrl(componentTypeName);
    String categoryDocUrlString = componentDatabase.getCategoryDocUrlString(componentTypeName);
    String categoryString = componentDatabase.getCategoryString(componentTypeName);
    boolean showOnPalette = componentDatabase.getShowOnPalette(componentTypeName);
    boolean nonVisible = componentDatabase.getNonVisible(componentTypeName);
    boolean external = componentDatabase.getComponentExternal(componentTypeName);
    String license = factory.getLicense(componentTypeName,
        componentDatabase.getComponentType(componentTypeName));
    ComponentCategory category = ComponentCategory.valueOf(categoryString);
    if (showOnPalette && showCategory(category)) {
      SimplePaletteItem item = new SimplePaletteItem(
          new SimpleComponentDescriptor(componentTypeName, version, versionName, dateBuilt, license,
              helpString, helpUrl, categoryDocUrlString, showOnPalette, nonVisible, external,
              factory));
      item.setActiveEditor(editor);
      simplePaletteItems.put(componentTypeName, item);
      addPaletteItem(item, category);

      // Make a second copy for the search mechanism
      item = new SimplePaletteItem(
          new SimpleComponentDescriptor(componentTypeName, version, versionName, dateBuilt, license,
              helpString, helpUrl, categoryDocUrlString, showOnPalette, nonVisible, external,
              factory));
      item.setActiveEditor(editor);
      // Handle extensions
      if (external) {
        translationMap.put(componentTypeName.toLowerCase(), componentTypeName);
        requestRebuildList();
      }
      searchSimplePaletteItems.put(componentTypeName, item);
    }
  }

  public void resetOpenCategories() {
    for(int i = 1; i < stackPalette.getCategories().size(); i++) {
      stackPalette.close(i);
    }
    stackPalette.show(0);
  }

  public void removeComponent(String componentTypeName) {
    String categoryString = componentDatabase.getCategoryString(componentTypeName);
    ComponentCategory category = ComponentCategory.valueOf(categoryString);
    if (simplePaletteItems.containsKey(componentTypeName)) {
      removePaletteItem(simplePaletteItems.get(componentTypeName), category);
      simplePaletteItems.remove(componentTypeName);
    }
    if (category == ComponentCategory.EXTENSION) {
      searchSimplePaletteItems.remove(componentTypeName);
      translationMap.remove(componentTypeName);
      requestRebuildList();
    }
  }

  /*
   * Adds a component entry to the palette.
   */
  private void addPaletteItem(SimplePaletteItem component, ComponentCategory category) {
    FlowPanel panel = stackPalette.getCategoryPanel(category);
    if (panel == null) {
      panel = addComponentCategory(category);
    }
    PaletteHelper paletteHelper = paletteHelpers.get(category);
    if (paletteHelper != null) {
      paletteHelper.addPaletteItem(panel, component);
    } else {
      panel.add(component);
    }
  }

  protected FlowPanel addComponentCategory(ComponentCategory category) {
    FlowPanel panel = new FlowPanel();
    panel.setWidth("100%");
    String title = "";
    if (ComponentCategory.EXTENSION.equals(category)) {
      title = MESSAGES.extensionComponentPallette();
    } else {
      title = ComponentTranslationTable.getCategoryName(category.getName());
    }
    stackPalette.add(panel, category, title);
    // When the categories are loaded, we want the first one open, which will almost always be User Interface
    return panel;
  }

  private void removePaletteItem(SimplePaletteItem component, ComponentCategory category) {
    FlowPanel panel = stackPalette.getCategoryPanel(category);
    panel.remove(component);
    if (panel.getWidgetCount() < 1) {
      stackPalette.remove(panel, category);
    }
  }

  @Override
  public void onComponentTypeAdded(List<String> componentTypes) {
    for (String componentType : componentTypes) {
      this.addComponent(componentType);
    }
  }

  @Override
  public boolean beforeComponentTypeRemoved(List<String> componentTypes) {
    boolean result = true;
    for (String componentType : componentTypes) {
      this.removeComponent(componentType);
    }
    return result;
  }

  @Override
  public void onComponentTypeRemoved(Map<String, String> componentTypes) {

  }

  @Override
  public void onResetDatabase() {
    reloadComponents();
  }

  @Override
  public void clearComponents() {
    stackPalette.clear();
    for (PaletteHelper pal : paletteHelpers.values()) {
      pal.clear();
    }
    paletteHelpers.clear();
    simplePaletteItems.clear();
  }

  @Override
  public void reloadComponents() {
    clearComponents();
    loadComponents();
    stackPalette.show(0);
  }

  @Override
  public Widget getWidget() {
    return this;
  }

  @Override
  public MockComponent createMockComponent(String name, String type) {
    return factory.createMockComponent(name, type);
  }

  @SuppressWarnings("checkstyle:LineLength")
  private native JsArray<String> filter(String match)/*-{
    return this.@com.google.appinventor.client.editor.simple.palette.AbstractPalettePanel::arrayString.filter(function(x) { return x.indexOf(match) >= 0 });
  }-*/;

  @SuppressWarnings("checkstyle:LineLength")
  private native void sort()/*-{
    this.@com.google.appinventor.client.editor.simple.palette.AbstractPalettePanel::arrayString.sort();
  }-*/;

  public native boolean isTextboxFocused()/*-{
    var element = $doc.activeElement;
    return element.tagName === 'INPUT' && element.type === 'text' || element.tagName === 'TEXTAREA';
  }-*/;

  public native boolean isMenuOpen()/*-{
    return $doc.querySelector('[aria-haspopup="menu"][aria-expanded="true"]') !== null;
  }-*/;

  public boolean shouldSuppressShortcuts() {
    return isTextboxFocused() || isMenuOpen();
  }

  private native boolean canReceiveFocus(Element el)/*-{
    return $doc.body.contains(el) && el.offsetParent != null;
  }-*/;

  private native Element getActiveElement()/*-{
    return $doc.activeElement;
  }-*/;

  private void requestRebuildList() {
    if (rebuild != null) {
      return;
    }

    rebuild = new Scheduler.ScheduledCommand() {
      @Override
      public void execute() {
        arrayString.setLength(0);
        for (String s : translationMap.keySet()) {
          arrayString.push(s);
        }
        sort();
        // Refresh the list by repeating the search
        doSearch(true);
        rebuild = null;
      }
    };
    Scheduler.get().scheduleDeferred(rebuild);
  }
}
