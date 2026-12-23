# Advanced Notes
[![Latest release](https://img.shields.io/github/v/release/0304mattidk-source/Advanced-Notes?style=for-the-badge&labelColor=0d1117)](https://github.com/0304mattidk-source/Advanced-Notes/releases)
[![License](https://img.shields.io/github/license/0304mattidk-source/Advanced-Notes?style=for-the-badge&labelColor=0d1117)](https://github.com/0304mattidk-source/Advanced-Notes/blob/main/LICENSE)
[![Downloads](https://img.shields.io/github/downloads/0304mattidk-source/Advanced-Notes/total?style=for-the-badge&labelColor=0d1117)](https://github.com/0304mattidk-source/Advanced-Notes/releases)
[![Build](https://img.shields.io/github/actions/workflow/status/0304mattidk-source/Advanced-Notes/build.yml?style=for-the-badge&labelColor=0d1117)](https://github.com/0304mattidk-source/Advanced-Notes/actions)

A Minecraft 1.21.1 Fabric mod for writable checklists and pixel drawings. No Create dependency.

![Advanced Notes editor](docs/editor.png)

## Install

Use Java 21, Fabric Loader 0.16.14 or newer and Fabric API for 1.21.1. Install Fabric API and the Advanced Notes JAR in the mods folder on the client and the dedicated server. For singleplayer, install both on the client.

Download the JAR directly from [the latest release](https://github.com/0304mattidk-source/Advanced-Notes/releases/latest) under Assets. Each successful push build on main publishes a new release. To build locally, run `./gradlew build` (Windows `gradlew.bat build`). The output goes to `build/libs`.

## Play

Find both items under Tools & Utilities or use these shapeless recipes.

| Item | Ingredients |
| --- | --- |
| Noteblock | Book, paper, iron nugget |
| Advanced Noteblock | Book, diamond, feather |

Collect paper to unlock the Noteblock recipe or a book to unlock Advanced Noteblock. To **copy** a note, craft a written note and an unused blank of the same type together. Take the copy from the output and retrieve the original from the grid. This special recipe depends on the note contents and may be hidden in recipe viewers.

Both notes use their original flat icons in the hotbar and inventory and appear in 3D when held. Right-click in the air to edit a held note. Use it on a surface to place it. Right-click a placed note to edit it. Breaking it returns the note with its contents.

## Pages and editing

- Notes start with four pages, or fewer if the server limit is lower. Each page has eleven rows.
- On the Noteblock, use the **+** and trash icons on the right edge. On the Advanced Noteblock, scroll down in the left panel to **Sound**, **Template**, **+ Add page** and **Delete page**. The Sound switch applies to both editors for this session.
- Scroll to **Links...** at the bottom of Settings for the creator’s Modrinth, GitHub and CurseForge profiles. Minecraft asks for confirmation before opening a page in your browser.
- Use the bottom arrows to turn pages. Click the counter to choose a template. New pages appear after the current page. Page deletion is immediate. Undo restores the page while the editor is open. The final page cannot be deleted. Clear art still asks for confirmation.
- **Default** keeps the original ruled checklist. Try Blank, Lined, Checklist, Grid, Dotted, Shopping or Blueprint. The template affects the current page and preserves existing text and drawings.
- Click a row to type. Enter moves down. Click a checkbox to strike through a completed task and uncheck it to restore the text.
- Checkboxes appear only on rows with text. In Advanced Settings, **Checkboxes** below **Lines** hides or restores boxes and strikethroughs on the current page. **Match checkbox color with text color** is off by default. When enabled, the border and tick follow the first non-space character. Selecting a template restores its default checkbox visibility.
- Undo with Ctrl+Z and redo with Ctrl+Y or Ctrl+Shift+Z. The buttons under the paper do the same thing. Up to 32 changes are kept while the editor is open.
- **Done** or Escape saves and closes the editor. In a dialog, Escape cancels the dialog first.

## Page limit

On first launch the mod creates `config/advancednotes.properties`. Edit the file in the server directory for multiplayer, or in your Minecraft instance for singleplayer. Restart after changing it.

```properties
maxPages=16
```

The same limit applies to both notebooks. Choose 1–32. The server sends its limit to all players. Lowering it keeps longer notes readable and editable, but blocks new pages until the count drops below the limit.

## Advanced controls

- Click the arrow on the right edge to slide both panels out. Choose a tool on the right and adjust it on the left.
- **Text** supports mouse selection across rows, Shift + arrows, Ctrl+A, and plain-text copy, cut and paste. The font dropdown, text color and underline apply to selected characters and future typing. Under **Style**, size and alignment apply to entire selected rows. Long lines scale to fit.
- Choose **Text color**, **Paint** or **Paper color**. Click a swatch, enter a six-digit HEX code, or open **Wheel**. Drag on the disk for hue and saturation, then adjust brightness below. Apply to confirm. Custom colors use a free slot in the 15-color palette on that page.
- Choose **Pick** and click a stroke, text or the paper to sample its color. Escape cancels. Right-clicking a swatch sets the paper color directly.
- Pencil, Brush and Line preview their stroke. Size ranges from 1 to 9 pixels in odd steps. **Shapes** draws rectangles, ellipses, triangles and arrows. Click the shape name under the size slider to change shapes or switch between solid and outline where available.
- **Fill** changes a connected area or replaces a color across the drawing. **Eraser → Clear art** leaves text intact.
- The drawing area is 132 × 176 pixels. Older landscape drawings keep their 176 × 132 grid centered on the sheet. Clear art switches the page to portrait drawing.

[Held models](docs/held.png) · [Advanced controls](docs/pages.png) · [Creator links](docs/links.png) · [Basic Noteblock](docs/noteblock.png) · [Color wheel in 1.4.0](docs/color-wheel.png)

## Compatibility

Version 1.5 reads notes from 1.0–1.4. Update the server and clients together. Older versions cannot open notes saved in the new format. Back up worlds before changing versions.

Placed notes are shared. If someone else saves first, the server rejects the older edit. Stay near the note until you save. Notes are not private or filtered by Minecraft chat moderation.

### 1.4.0 compatibility checks

These Fabric development clients loaded a Minecraft 1.21.1 world with an integrated server. Each run checked registration of all three recipes, copying with the original retained, page editing, undo and redo, and a 187,720-byte note sent to the server and read back from the inventory.

| Test run | Mods installed together |
| --- | --- |
| EMI | EMI 1.1.22, Sodium 0.6.13, Iris 1.8.8, Mod Menu 11.0.3 |
| JEI | JEI 19.21.0.247 |
| REI | Roughly Enough Items 16.0.799, Cloth Config 15.0.140, Architectury 13.0.8 |

Shader packs, recipe viewer search results, Create and remote multiplayer were outside these checks. None of the mods in the table are required.
