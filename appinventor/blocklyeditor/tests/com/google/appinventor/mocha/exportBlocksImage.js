// Copyright © 2026 Massachusetts Institute of Technology. All rights reserved.

/**
 * @license
 * @fileoverview Tests for exporting the blocks workspace as an image (issue #892).
 *
 * Blockly draws comment bubbles in a bubble layer that is separate from the
 * block layer. The workspace image export must include both, otherwise open
 * comments are missing from the PNG.
 */

suite('ExportBlocksImage', function() {
  setup(function() {
    var div = document.getElementById('blocklyDiv');
    div.style.width = '800px';
    div.style.height = '600px';
    this.workspace = Blockly.inject('blocklyDiv', {});

    // Creates a rendered text block at the given workspace coordinates.
    this.createBlock = function(x, y) {
      var block = this.workspace.newBlock('text');
      block.initSvg();
      block.render();
      block.moveBy(x, y);
      return block;
    };

    // Exports the workspace and resolves with the decoded PNG image.
    this.exportImage = function() {
      var workspace = this.workspace;
      return new Promise(function(resolve, reject) {
        AI.Blockly.ExportBlocksImage.getUri(function(uri) {
          if (!uri) {
            reject(new Error('Export produced no image'));
            return;
          }
          var image = new Image();
          image.onload = function() { resolve(image); };
          image.onerror = reject;
          image.src = uri;
        }, workspace);
      });
    };
  });

  teardown(function() {
    this.workspace.dispose();
    var div = document.getElementById('blocklyDiv');
    div.style.width = '';
    div.style.height = '';
  });

  test('includes an open comment bubble in the image', async function() {
    var block = this.createBlock(200, 200);
    block.setCommentText('A comment that should appear in the export');
    await block.getIcon(Blockly.icons.CommentIcon.TYPE).setBubbleVisible(true);
    var bubbleBox = this.workspace.getBubbleCanvas().getBBox();

    var image = await this.exportImage();

    // The bubble is much taller than the block, so the image can only be this
    // large if the bubble layer was exported along with the blocks.
    chai.assert.isAtLeast(image.height, Math.floor(bubbleBox.height));
    chai.assert.isAtLeast(image.width, Math.floor(bubbleBox.width));
  });

  test('ignores the bubble layer when no bubble is open', async function() {
    var block = this.createBlock(300, 300);
    var before = await this.exportImage();

    // A closed comment leaves the bubble layer empty. Its empty bounding box
    // at the origin must not stretch the image towards (0, 0).
    block.setCommentText('A hidden comment');
    var after = await this.exportImage();

    chai.assert.equal(after.width, before.width);
    chai.assert.equal(after.height, before.height);
  });
});
