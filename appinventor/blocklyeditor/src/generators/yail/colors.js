// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2012 Massachusetts Institute of Technology. All rights reserved.

/**
 * @license
 * @fileoverview Color blocks yail generators for Blockly, modified for MIT App Inventor.
 * @author mckinney@mit.edu (Andrew F. McKinney)
 */

'use strict';

goog.provide('AI.Yail.color');

AI.Yail.color = function(block) {
  // Convert hex value to numeric value
  var code = -1 * (window.Math.pow(16,6) - window.parseInt("0x" + block.getFieldValue('COLOR').substr(1)));
  return [code, AI.Yail.ORDER_ATOMIC];
};

AI.Yail.forBlock['color_black'] = function(block, generator) {
  return AI.Yail.color(block);
};

AI.Yail.forBlock['color_blue'] = function(block, generator) {
  return AI.Yail.color(block);
};

AI.Yail.forBlock['color_cyan'] = function(block, generator) {
  return AI.Yail.color(block);
};

AI.Yail.forBlock['color_dark_gray'] = function(block, generator) {
  return AI.Yail.color(block);
};

AI.Yail.forBlock['color_gray'] = function(block, generator) {
  return AI.Yail.color(block);
};

AI.Yail.forBlock['color_green'] = function(block, generator) {
  return AI.Yail.color(block);
};

AI.Yail.forBlock['color_light_gray'] = function(block, generator) {
  return AI.Yail.color(block);
};

AI.Yail.forBlock['color_magenta'] = function(block, generator) {
  return AI.Yail.color(block);
};

AI.Yail.forBlock['color_pink'] = function(block, generator) {
  return AI.Yail.color(block);
};

AI.Yail.forBlock['color_red'] = function(block, generator) {
  return AI.Yail.color(block);
};

AI.Yail.forBlock['color_white'] = function(block, generator) {
  return AI.Yail.color(block);
};

AI.Yail.forBlock['color_orange'] = function(block, generator) {
  return AI.Yail.color(block);
};

AI.Yail.forBlock['color_yellow'] = function(block, generator) {
  return AI.Yail.color(block);
};

AI.Yail.forBlock['color_make_color'] = function(block, generator) {
  var blackList = "(call-yail-primitive make-yail-list (*list-for-runtime* 0 0 0)  '( any any any)  \"make a list\")";
  var argument0 = generator.valueToCode(block, 'COLORLIST', AI.Yail.ORDER_NONE) || blackList;
  var code = AI.Yail.YAIL_CALL_YAIL_PRIMITIVE + "make-color" + AI.Yail.YAIL_SPACER;
  code += AI.Yail.YAIL_OPEN_COMBINATION
      + AI.Yail.YAIL_LIST_CONSTRUCTOR + AI.Yail.YAIL_SPACER
      + argument0 + AI.Yail.YAIL_CLOSE_COMBINATION;
  code += AI.Yail.YAIL_SPACER + AI.Yail.YAIL_QUOTE
      + AI.Yail.YAIL_OPEN_COMBINATION + "list"
      + AI.Yail.YAIL_CLOSE_COMBINATION + AI.Yail.YAIL_SPACER;
  code += AI.Yail.YAIL_DOUBLE_QUOTE + "make-color"
      + AI.Yail.YAIL_DOUBLE_QUOTE + AI.Yail.YAIL_CLOSE_COMBINATION;
  return [ code, AI.Yail.ORDER_ATOMIC ];
};

AI.Yail.forBlock['color_split_color'] = function(block, generator) {
  var argument0 = generator.valueToCode(block, 'COLOR', AI.Yail.ORDER_NONE) || -1;
  var code = AI.Yail.YAIL_CALL_YAIL_PRIMITIVE + "split-color" + AI.Yail.YAIL_SPACER;
  code += AI.Yail.YAIL_OPEN_COMBINATION
      + AI.Yail.YAIL_LIST_CONSTRUCTOR + AI.Yail.YAIL_SPACER
      + argument0 + AI.Yail.YAIL_CLOSE_COMBINATION;
  code += AI.Yail.YAIL_SPACER + AI.Yail.YAIL_QUOTE
      + AI.Yail.YAIL_OPEN_COMBINATION + "number"
      + AI.Yail.YAIL_CLOSE_COMBINATION + AI.Yail.YAIL_SPACER;
  code += AI.Yail.YAIL_DOUBLE_QUOTE + "split-color"
      + AI.Yail.YAIL_DOUBLE_QUOTE + AI.Yail.YAIL_CLOSE_COMBINATION;
  return [ code, AI.Yail.ORDER_ATOMIC ];
};

/**
 * Returns the default color of the property that the given color_default block
 * is plugged into, as defined by its designer property, or the Default color
 * (Component.COLOR_DEFAULT, 0) when it is not plugged into a color property setter.
 * The value is resolved when the code is generated (see #1104).
 * @param {!Blockly.Block} block the color_default block
 * @return {number} the color as a signed 32-bit ARGB integer
 */
AI.Yail.defaultColorFor = function(block) {
  var parent = block.getParent();
  if (parent && parent.type === 'component_set_get' && parent.setOrGet === 'set') {
    var property = block.workspace.getComponentDatabase()
        .getPropertyForType(parent.typeName, parent.propertyName);
    var defaultValue = property && property['editorType'] === 'color' && property['defaultValue'];
    if (defaultValue && /^&H[0-9A-Fa-f]{8}$/.test(defaultValue)) {
      return window.parseInt(defaultValue.substr(2), 16) | 0;
    }
  }
  return 0;
};

AI.Yail.forBlock['color_default'] = function(block, generator) {
  return [AI.Yail.defaultColorFor(block), AI.Yail.ORDER_ATOMIC];
};
