suite('Dictionaries', function() {
  let workspace;

  setup(function() {
    Blockly.common.setMainWorkspace(Blockly.BlocklyEditor.create(document.body, '', /*useDarkTheme*/ false, /*readonly*/ false, /*rtl*/ false));
    workspace = Blockly.common.getMainWorkspace();
    initComponentTypes();
    ['Button1', 'Button2'].forEach(function(name) {
      workspace.addComponent(name + '-uuid', name, 'Button');
    });
    // The tests run the checks themselves, so stop the delayed check that events request.
    workspace.requestErrorChecking = function() {};
  });

  const text = function(value) {
    return { type: 'text', fields: { TEXT: value } };
  };
  const variable = function(name) {
    return { type: 'lexical_variable_get', fields: { VAR: 'global ' + name } };
  };
  const button = function(name) {
    return {
      type: 'component_component_block',
      extraState: '<mutation component_type="Button" instance_name="' + name + '"></mutation>'
    };
  };
  const pair = function(key) {
    return { type: 'pair', inputs: { KEY: { block: key }, VALUE: { block: text('value') } } };
  };

  // Puts the items into a block with ADD0, ADD1, ... inputs. The default is "make a dictionary".
  function create(items, type) {
    const inputs = {};
    items.forEach(function(item, i) {
      inputs['ADD' + i] = { block: item };
    });
    return Blockly.serialization.blocks.append({
      type: type || 'dictionaries_create_with',
      extraState: '<mutation items="' + items.length + '"></mutation>',
      inputs: inputs
    }, workspace);
  }

  // Runs the checks on every block and returns, for each item, whether it has the
  // duplicate key warning.
  function duplicates(block) {
    workspace.getWarningHandler().checkAllBlocksForWarningsAndErrors();
    return block.getChildren(true).map(function(item) {
      const icon = item.getIcon(Blockly.icons.WarningIcon.TYPE);
      return !!icon && icon.getText().includes(Blockly.Msg.DUPLICATE_KEY_BLOCK_WARNINGS);
    });
  }

  test('warns about a repeated text key', function() {
    const block = create([pair(text('a')), pair(text('b')), pair(text('a'))]);
    chai.assert.deepEqual(duplicates(block), [true, false, false]);
  });

  test('accepts variables as keys', function() {
    const block = create([
      pair(variable('x')), pair(text('a')), pair(variable('y')), pair(text('a'))
    ]);
    chai.assert.deepEqual(duplicates(block), [false, true, false, false]);
  });

  test('accepts a variable in place of a pair', function() {
    const block = create([pair(text('a')), variable('x'), pair(text('a'))]);
    chai.assert.deepEqual(duplicates(block), [true, false, false]);
  });

  test('still checks the blocks after a dictionary with a variable key', function() {
    create([pair(variable('x'))]);
    const undeclared = Blockly.serialization.blocks.append(variable('missing'), workspace);
    workspace.getWarningHandler().checkAllBlocksForWarningsAndErrors();
    chai.assert.isTrue(undeclared.hasError);
  });

  test('does not warn about different components as keys', function() {
    const block = create([pair(button('Button1')), pair(button('Button2'))]);
    chai.assert.deepEqual(duplicates(block), [false, false]);
  });

  test('warns about a repeated component key', function() {
    const block = create([pair(button('Button1')), pair(button('Button1'))]);
    chai.assert.deepEqual(duplicates(block), [true, false]);
  });

  test('warns about a repeated key in a list that also holds other blocks', function() {
    const block = create([pair(text('a')), text('b'), pair(text('a'))], 'lists_create_with');
    chai.assert.deepEqual(duplicates(block), [true, false, false]);
  });

  test('collapses with a variable in place of a pair', function() {
    const block = create([pair(text('a')), variable('x'), pair(text('b'))]);
    const variableText = block.getInputTargetBlock('ADD1').toString();
    block.setCollapsed(true);
    chai.assert.isTrue(block.isCollapsed());
    chai.assert.include(block.toString(), ',' + variableText + ',');
  });
});
