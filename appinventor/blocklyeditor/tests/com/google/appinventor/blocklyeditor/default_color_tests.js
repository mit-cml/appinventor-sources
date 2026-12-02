// -*- mode: javascript; js-indent-level: 2; -*-
// Copyright © 2026 Massachusetts Institute of Technology, All rights reserved.
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

/**
 * Tests for the "default color" block (color_default), which generates the
 * designer default of the color property it is plugged into (#1104).
 */
suite('Default Color Block Tests', function() {
  var workspace;

  setup(function() {
    workspace = Blockly.BlocklyEditor.create(document.body, '', /*useDarkTheme*/ false,
        /*readonly*/ false, /*rtl*/ false);
    Blockly.common.setMainWorkspace(workspace);
    initComponentTypes();
    var formJson = '{"YaVersion":"240","Source":"Form","Properties":{"$Name":"Screen1",' +
        '"$Type":"Form","$Version":"31","Uuid":"0","$Components":[{"$Name":"Label1",' +
        '"$Type":"Label","$Version":"6","Uuid":"1"}]}}';
    processForm(formJson);
  });

  function setterWithDefaultColor(propertyName) {
    var xml = '<xml xmlns="http://www.w3.org/1999/xhtml">' +
        '<block type="component_set_get">' +
        '<mutation component_type="Label" set_or_get="set" property_name="' + propertyName +
        '" is_generic="false" instance_name="Label1"></mutation>' +
        '<field name="COMPONENT_SELECTOR">Label1</field>' +
        '<field name="PROP">' + propertyName + '</field>' +
        '<value name="VALUE"><block type="color_default"></block></value>' +
        '</block></xml>';
    Blockly.Xml.domToWorkspace(Blockly.utils.xml.textToDom(xml), workspace);
    var setter = workspace.getTopBlocks(false).filter(function(block) {
      return block.type === 'component_set_get' && block.propertyName === propertyName;
    })[0];
    return setter.getInputTargetBlock('VALUE');
  }

  function generate(block) {
    return AI.Yail.forBlock['color_default'](block, AI.Yail);
  }

  test('uses the designer default of the property it is plugged into', function() {
    // Label.TextColor defaults to &HFF000000 (black)
    chai.assert.equal(generate(setterWithDefaultColor('TextColor'))[0], 0xFF000000 | 0);
    // Label.BackgroundColor defaults to &H00FFFFFF (None)
    chai.assert.equal(generate(setterWithDefaultColor('BackgroundColor'))[0], 0x00FFFFFF);
  });

  test('is the Default color when not plugged into a color setter', function() {
    var block = workspace.newBlock('color_default');
    var code = generate(block);
    chai.assert.equal(code[0], 0);
    chai.assert.equal(code[1], AI.Yail.ORDER_ATOMIC);
  });
});
