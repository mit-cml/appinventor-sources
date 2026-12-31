// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2021 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.buildserver;

import com.google.appinventor.components.common.FileScope;
import com.google.appinventor.components.common.Permission;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.codehaus.jettison.json.JSONArray;
import org.codehaus.jettison.json.JSONException;
import org.codehaus.jettison.json.JSONObject;

/**
 * Methods for analyzing the contents of a Young Android Form file.
 *
 * @author lizlooney@google.com (Liz Looney)
 */
public class FormPropertiesAnalyzer {

  private static final String FORM_PROPERTIES_PREFIX = "#|\n";
  private static final String FORM_PROPERTIES_SUFFIX = "\n|#";
  
  // Logging support
  private static final Logger LOG = Logger.getLogger(FormPropertiesAnalyzer.class.getName());

  private FormPropertiesAnalyzer() {
  }

  /**
   * Parses a complete source file and return the properties as a JSONObject.
   *
   * @param source a complete source file
   * @return the properties as a JSONObject
   */
  public static JSONObject parseSourceFile(String source) {
    source = source.replaceAll("\r\n", "\n");
    // First, locate the beginning of the $JSON section.
    // Older files have a $Properties before the $JSON section and we need to make sure we skip
    // that.
    String jsonSectionPrefix = FORM_PROPERTIES_PREFIX + "$JSON\n";
    int beginningOfJsonSection = source.lastIndexOf(jsonSectionPrefix);
    if (beginningOfJsonSection == -1) {
      throw new IllegalArgumentException(
          "Unable to parse file - cannot locate beginning of $JSON section");
    }
    beginningOfJsonSection += jsonSectionPrefix.length();

    // Then, locate the end of the $JSON section
    String jsonSectionSuffix = FORM_PROPERTIES_SUFFIX;
    int endOfJsonSection = source.lastIndexOf(jsonSectionSuffix);
    if (endOfJsonSection == -1) {
      throw new IllegalArgumentException(
          "Unable to parse file - cannot locate end of $JSON section");
    }

    String jsonPropertiesString = source.substring(beginningOfJsonSection,
        endOfJsonSection);
    try {
      return new JSONObject(jsonPropertiesString);
    } catch (JSONException e) {
      throw new IllegalArgumentException("Unable to parse file - invalid $JSON section syntax");
    }
  }

  /**
   * Returns the Set of component types used in the given form file source.
   */
  public static Set<String> getComponentTypesFromFormFile(String source) {
    Set<String> componentTypes = new HashSet<String>();
    JSONObject propertiesObject = parseSourceFile(source);
    try {
      collectComponentTypes(propertiesObject.getJSONObject("Properties"), componentTypes);
    } catch (JSONException e) {
      throw new IllegalArgumentException("Unable to parse file - invalid $JSON section syntax");
    }
    return componentTypes;
  }

  private static void collectComponentTypes(JSONObject componentProperties,
      Set<String> componentTypes) throws JSONException {
    String componentType = componentProperties.getString("$Type");
    componentTypes.add(componentType);

    // Recursive call to collect nested components.
    if (componentProperties.has("$Components")) {
      JSONArray components = componentProperties.getJSONArray("$Components");
      for (int i = 0; i < components.length(); i++) {
        collectComponentTypes(components.getJSONObject(i), componentTypes);
      }
    }
  }

  /**
   * Extracts a mapping from component to set of blocks used from the Form's
   * Scheme (.scm) file, which is actually a JSON dictionary contained within
   * a block comment. Any property that is expressed in the properties section
   * (i.e., not the default value) is considered used by the function.
   *
   * @param source Source contents of the Scheme file
   * @return A mapping of component type names to sets of blocks used
   */
  public static Map<String, Set<String>> getComponentBlocksFromSchemeFile(String source) {
    Map<String, Set<String>> result = new HashMap<>();
    JSONObject propertiesObject = parseSourceFile(source);
    try {
      Queue<JSONObject> toProcess = new LinkedList<JSONObject>();
      toProcess.add(propertiesObject.getJSONObject("Properties"));
      while ((propertiesObject = toProcess.poll()) != null) {
        String type = propertiesObject.getString("$Type");
        if (!result.containsKey(type)) {
          result.put(type, new HashSet<String>());
        }
        Set<String> typeProps = result.get(type);
        Iterator<String> it = propertiesObject.keys();
        while (it.hasNext()) {
          String key = it.next();
          if (!key.startsWith("$")) {
            typeProps.add(key);
          }
        }
        if (propertiesObject.has("$Components")) {
          JSONArray components = propertiesObject.getJSONArray("$Components");
          for (int i = 0; i < components.length(); i++) {
            toProcess.add(components.getJSONObject(i));
          }
        }
      }
    } catch (JSONException e) {
      throw new IllegalArgumentException("Unable to parse file - invalid $JSON section syntax");
    }
    return result;
  }

  /**
   * The BlockJsonAnalyzer interface can be implemented by classes that need to analyze the Blockly
   * JSON file and produce a result.
   *
   * @param <T> the type of the analysis result
   */
  public interface BlockJsonAnalyzer<T> {

    /**
     * Analyze an enabled block.
     */
    void analyzeBlock(JSONObject block) throws JSONException;

    /**
     * Get the result of the analysis.
     *
     * @return the result, if any
     */
    T getResult();
  }

  /**
   * Constructs a mapping of component types to the blocks of each type used in
   * the project files. Properties specified in the designer are considered
   * blocks for the purposes of this operation.
   */
  public static class ComponentBlocksExtractor
      implements BlockJsonAnalyzer<Map<String, Set<String>>> {
    private final Map<String, Set<String>> result = new HashMap<>();

    @Override
    public void analyzeBlock(JSONObject block) throws JSONException {
      String blockType = block.getString("type");
      JSONObject mutation = block.optJSONObject("extraState");
      if (mutation != null) {
        String blockName = "";
        if ("component_event".equals(blockType)) {
          blockName = mutation.optString("event_name");
        } else if ("component_method".equals(blockType)) {
          blockName = mutation.optString("method_name");
        } else if ("component_set_get".equals(blockType)) {
          blockName = mutation.optString("property_name");
        }
        if (!blockName.isEmpty()) {
          String componentType = mutation.optString("component_type");
          if (!result.containsKey(componentType)) {
            result.put(componentType, new HashSet<String>());
          }
          result.get(componentType).add(blockName);
        }
      }
    }

    @Override
    public Map<String, Set<String>> getResult() {
      return result;
    }
  }

  /**
   * HelperBlockExtractor is an abstract class that identifies helper blocks.
   * Subclasses implement {@link #analyzeOption(String)} to analyze the selected option.
   *
   * @param <T> the type of the analysis result
   */
  abstract static class HelperBlockExtractor<T> implements BlockJsonAnalyzer<T> {
    private final String key;

    /**
     * Create a new HelperBlockExtractor.
     *
     * {@code key} specifies the helper block key that should be matched.
     * Typically, this is the simple class name of an enum implementing the
     * {@link com.google.appinventor.components.common.OptionList} interface.
     *
     * @param key the target helper block key, for example {@code "Permission"}
     */
    HelperBlockExtractor(String key) {
      this.key = key;
    }

    @Override
    public void analyzeBlock(JSONObject block) throws JSONException {
      if ("helpers_dropdown".equals(block.getString("type"))
          && key.equals(block.getJSONObject("extraState").getString("key"))) {
        analyzeOption(block.getJSONObject("fields").getString("OPTION"));
      }
    }

    abstract void analyzeOption(String value);
  }

  /**
   * The PermissionBlockExtractor analyzes the helper blocks for Permission related blocks and
   * aggregates the requested permissions into a {@link java.util.Set}.
   */
  public static class PermissionBlockExtractor extends HelperBlockExtractor<Set<String>> {
    private final Set<String> result = new HashSet<>();

    PermissionBlockExtractor() {
      super("Permission");
    }

    @Override
    void analyzeOption(String permissionValue) {
      try {
        Permission permission = Permission.valueOf(permissionValue);
        result.add("android.permission." + permission.toUnderlyingValue());
      } catch (IllegalArgumentException e) {
        // In theory this shouldn't happen because the block is defined by the enum.
        LOG.log(Level.WARNING, "Missing enum value from blocks", e);
      }
    }

    public Set<String> getResult() {
      return result;
    }
  }

  /**
   * The ScopeBlockExtractor analyzes the helper blocks for FileScope related blocks and
   * aggregates the requested scopes into a {@link java.util.Set}.
   */
  public static class ScopeBlockExtractor extends HelperBlockExtractor<Set<String>> {
    private final Set<String> result = new HashSet<>();

    ScopeBlockExtractor() {
      super("FileScope");
    }

    @Override
    void analyzeOption(String scopeValue) {
      try {
        FileScope scope = FileScope.valueOf(scopeValue);
        result.add(scope.toUnderlyingValue());
      } catch (IllegalArgumentException e) {
        // In theory this shouldn't happen because the block is defined by the enum.
        LOG.log(Level.WARNING, "Missing enum value from blocks", e);
      }
    }

    @Override
    public Set<String> getResult() {
      return result;
    }
  }

  /**
   * Extracts a mapping from component to set of blocks used from the Form's
   * Blocks (.bky) file. This method will <strong>EXCLUDE</strong> any blocks
   * that are marked disabled. This allows a developer to keep the old variation
   * of any blocks that would cause complications in their project for reference.
   *
   * @param source Source contents of the Blockly (JSON) file.
   */
  public static void analyzeBlocks(String source, final BlockJsonAnalyzer<?>... analyzers) {
    if (source == null) {
      throw new NullPointerException("Source must be specified");
    }
    if (source.isEmpty()) {
      return;  // Empty blocks file, so nothing to do.
    }
    try {
      JSONObject workspace = new JSONObject(source);
      if (!workspace.has("blocks")) {
        return;
      }
      JSONArray blocks = workspace.getJSONObject("blocks").getJSONArray("blocks");
      Queue<JSONObject> toProcess = new LinkedList<JSONObject>();
      for (int i = 0; i < blocks.length(); i++) {
        toProcess.add(blocks.getJSONObject(i));
      }

      JSONObject block;
      while ((block = toProcess.poll()) != null) {
        if (block.has("next")) {
          toProcess.add(block.getJSONObject("next").getJSONObject("block"));
        }
        if (block.has("disabledReasons")) {
          continue;
        }
        for (BlockJsonAnalyzer<?> analyzer : analyzers) {
          analyzer.analyzeBlock(block);
        }
        if (block.has("inputs")) {
          JSONObject inputs = block.getJSONObject("inputs");
          Iterator<String> it = inputs.keys();
          while (it.hasNext()) {
            toProcess.add(inputs.getJSONObject(it.next()).getJSONObject("block"));
          }
        }
      }
    } catch (JSONException e) {
      throw new IllegalStateException(e);
    }
  }

  /**
   * Computes a mapping from form name to desired orientation set by the user.
   *
   * @param source the contents of a .scm file
   * @return screen orientation map
   * @throws JSONException if the form's properties field is missing
   */
  public static String getFormOrientation(String source) throws JSONException {
    JSONObject propertiesObject = parseSourceFile(source);
    JSONObject props = propertiesObject.getJSONObject("Properties");
    return props.optString("ScreenOrientation", "unspecified");
  }
}
