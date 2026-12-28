// Copyright © 2020 Massachusetts Institute of Technology. All rights reserved.

/**
 * @license
 * @fileoverview Block behavior tests. Not related to code generation.
 *
 */

suite('Text Blocks', function() {
  let workspace
  setup(function() {
    workspace = Blockly.inject('blocklyDiv', {
      plugins: {
        [Blockly.registry.Type.CONNECTION_CHECKER]: 'CustomizableConnectionChecker',
      }
    });
  });

  teardown(function() {
    workspace.dispose();
  })

  suite('Text connection check', function() {

    setup(function() {
      workspace.isLoading = false;
    });

    function mockBlock(outputConnection) {
      return {
        outputConnection: outputConnection,
      }
    }

    function check(connection, typeConnection) {
      const block = mockBlock(connection);
      Blockly.Blocks.text.setOutputOnFinishEdit.bind(block)(connection.value);
      return workspace.connectionChecker.doTypeChecks(connection, typeConnection);
    }

    function mockConnection(value, check) {
      return {
        value: value,
        check: check || AI.BlockUtils.YailTypeToBlocklyType("text", AI.BlockUtils.OUTPUT),
        setCheck: function(check) { this.check = check; },
        getCheck: function() { return this.check; }
      };
    }

    function mockConnection2(check) {
      return mockConnection(null, check);
    }

    const number = mockConnection2(['Number']);
    const boolean = mockConnection2(['Boolean']);
    const string = mockConnection2(['String']);
    const key = mockConnection2(['Key']);
    const many = mockConnection2(['Number', 'String']);
    const untyped = mockConnection2( null);
    const invalidNumbers = [
      'cat', '4cat', 'e', '  zero  ', '0x0', '.', '-', '+', '', '-e-', '+e+'
    ];

    test('Should allow String connection', function() {
      chai.assert.isTrue(check(mockConnection(''), string));
    });

    test('Should allow Key connection', function() {
      chai.assert.isTrue(check(mockConnection(''), key));
    });

    test('Should not connect to invalid type', function() {
      chai.assert.isFalse(check(mockConnection(''), boolean));
    });

    test('Should connect to number when integer', function() {
      ['1', '+1', '-1'].forEach(function(value) {
        chai.assert.isTrue(check(mockConnection(value), number));
      });
    });

    test('Should connect to number when floating point', function() {
      ['3.14', '+3.14', '-3.14', '3.', '.14', '1e5', '1e-5', '1.e5', '1.e-5',
        '.1e4', '.1e-4', '.1e+4', '3.14e+3'].forEach(function (value) {
        chai.assert.isTrue(check(mockConnection(value), number));
      });
    });

    test('Should not connect to number when not a number', function() {
      invalidNumbers.forEach(function(value) {
        chai.assert.isFalse(check(mockConnection(value), number));
      })
    });

    test('Should allow invalid numbers during load', function() {
      workspace.isLoading = true;
      invalidNumbers.forEach(function(value) {
        chai.assert.isTrue(check(mockConnection(value), number));
      })
    });

    test('Should connect with many checks', function() {
      chai.assert.isTrue(check(mockConnection('cat'), many));
    });

    test('Should connect to untyped when a number', function() {
      chai.assert.isTrue(check(mockConnection('1'), untyped));
    });

    test('Should connect to untyped when not number', function() {
      chai.assert.isTrue(check(mockConnection('cat'), untyped));
    });
  });

  suite('Text template', function() {
    const template = Blockly.Blocks.text_template;

    function load(xml) {
      return Blockly.Xml.domToBlock(Blockly.utils.xml.textToDom(xml), workspace);
    }

    function createTemplate(text) {
      const block = workspace.newBlock('text_template');
      block.initSvg();
      block.render();
      edit(block, text);
      return block;
    }

    /** Changes the template and delivers the change event as finishing an edit would. */
    function edit(block, text) {
      const oldText = block.getFieldValue('TEMPLATE');
      Blockly.Events.disable();
      block.setFieldValue(text, 'TEMPLATE');
      Blockly.Events.enable();
      block.onchange(new Blockly.Events.BlockChange(block, 'field', 'TEMPLATE', oldText, text));
    }

    function plug(block, name, text) {
      const child = workspace.newBlock('text');
      child.initSvg();
      child.setFieldValue(text, 'TEXT');
      block.getInput('VALUE_' + name).connection.connect(child.outputConnection);
      return child;
    }

    function inputs(block) {
      return block.inputList.filter((input) => input.connection).map((input) => input.name);
    }

    function generate(block) {
      return AI.Yail.blockToCode(block)[0];
    }

    test('Should find distinct names in order', function() {
      chai.assert.deepEqual(template.getPlaceholders('{b} {a} {b} {first name} {TextBox1.Text}'),
          ['b', 'a', 'first name', 'TextBox1.Text']);
    });

    test('Should allow names in other languages', function() {
      chai.assert.deepEqual(template.getPlaceholders('{नाम} {año} {名前}'), ['नाम', 'año', '名前']);
    });

    test('Should leave other braces as text', function() {
      ['', '{}', '{ }', '{1}', '{', '}', '{a', '{"a": {"b": 1}}', '{a: 1}'].forEach((text) => {
        chai.assert.deepEqual(template.getPlaceholders(text), [], text);
        chai.assert.equal(template.parse(text).map((part) => part.text).join(''), text);
      });
    });

    test('Should turn doubled braces into literal braces', function() {
      chai.assert.deepEqual(template.parse('{{a}} {a}'), [{text: '{a} '}, {name: 'a'}]);
    });

    test('Should create an input for each name', function() {
      chai.assert.deepEqual(inputs(createTemplate('{a} and {b} and {a}')), ['VALUE_a', 'VALUE_b']);
    });

    test('Should keep blocks connected when names are added and reordered', function() {
      const block = createTemplate('{a} {b}');
      const a = plug(block, 'a', '1');
      const b = plug(block, 'b', '2');
      edit(block, '{b} {c} {a}');
      chai.assert.deepEqual(inputs(block), ['VALUE_b', 'VALUE_c', 'VALUE_a']);
      chai.assert.equal(block.getInputTargetBlock('VALUE_a'), a);
      chai.assert.equal(block.getInputTargetBlock('VALUE_b'), b);
    });

    test('Should keep the block connected when a name is changed', function() {
      const block = createTemplate('{a} {b}');
      const a = plug(block, 'a', '1');
      edit(block, '{score} {b}');
      chai.assert.deepEqual(inputs(block), ['VALUE_score', 'VALUE_b']);
      chai.assert.equal(block.getInputTargetBlock('VALUE_score'), a);
      chai.assert.equal(block.getInput('VALUE_score').fieldRow[0].getValue(), 'score');
    });

    test('Should disconnect but not delete the block of a removed name', function() {
      const block = createTemplate('{a} {b}');
      const a = plug(block, 'a', '1');
      edit(block, '{b}');
      chai.assert.deepEqual(inputs(block), ['VALUE_b']);
      chai.assert.isNull(a.getParent());
      chai.assert.isFalse(a.isDeadOrDying());
    });

    test('Should undo and redo an edit in one step', async function() {
      // Blockly delivers events after the next animation frame, and handling them can queue more.
      const nextEvents = async () => {
        for (let i = 0; i < 3; i++) {
          await new Promise((resolve) => requestAnimationFrame(() => setTimeout(resolve, 0)));
        }
      };
      const block = createTemplate('{a} {b}');
      const a = plug(block, 'a', '1');
      await nextEvents();
      workspace.clearUndo();

      // The event for text typed by the user does not have a group.
      block.getField('TEMPLATE').setValue('{b} {c}', false);
      Blockly.Events.fire(
          new Blockly.Events.BlockChange(block, 'field', 'TEMPLATE', '{a} {b}', '{b} {c}'));
      await nextEvents();
      chai.assert.deepEqual(inputs(block), ['VALUE_b', 'VALUE_c']);
      chai.assert.isNull(a.getParent());

      workspace.undo(false);
      await nextEvents();
      chai.assert.equal(block.getFieldValue('TEMPLATE'), '{a} {b}');
      chai.assert.deepEqual(inputs(block), ['VALUE_a', 'VALUE_b']);
      chai.assert.equal(block.getInputTargetBlock('VALUE_a'), a);
      chai.assert.isEmpty(workspace.getUndoStack());

      workspace.undo(true);
      await nextEvents();
      chai.assert.equal(block.getFieldValue('TEMPLATE'), '{b} {c}');
      chai.assert.deepEqual(inputs(block), ['VALUE_b', 'VALUE_c']);
      chai.assert.isNull(a.getParent());
    });

    test('Should save and load', function() {
      const block = createTemplate('Hi {first name}\n{b}');
      plug(block, 'first name', 'Ada');
      const copy = load(Blockly.Xml.domToText(Blockly.Xml.blockToDom(block)));
      chai.assert.equal(copy.getFieldValue('TEMPLATE'), 'Hi {first name}\n{b}');
      chai.assert.deepEqual(inputs(copy), ['VALUE_first name', 'VALUE_b']);
      chai.assert.equal(copy.getInputTargetBlock('VALUE_first name').getFieldValue('TEXT'), 'Ada');
      chai.assert.equal(generate(copy), generate(block));
    });

    test('Should generate plain text without names', function() {
      chai.assert.equal(generate(createTemplate('hi {{a}}')), '"hi {a}"');
      chai.assert.equal(generate(createTemplate('')), '""');
    });

    test('Should generate a join of the text and values', function() {
      const block = createTemplate('Hi {a}!{b}');
      plug(block, 'a', 'Ada');
      chai.assert.equal(generate(block), '(call-yail-primitive string-append '
          + '(*list-for-runtime* "Hi " "Ada" "!" "") \'(text text text text) "text template")');
    });

    test('Should evaluate the value of a repeated name once', function() {
      const block = createTemplate('{a}{b}{a}');
      plug(block, 'a', 'Ada');
      plug(block, 'b', '-');
      chai.assert.equal(generate(block), '(let (($placeholder0 "Ada") ($placeholder1 "-")) '
          + '(call-yail-primitive string-append (*list-for-runtime* (lexical-value $placeholder0) '
          + '(lexical-value $placeholder1) (lexical-value $placeholder0)) \'(text text text) "text template"))');
    });
  });
})
