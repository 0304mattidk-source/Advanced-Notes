# Advanced Notes
[![Latest release](https://img.shields.io/github/v/release/0304mattidk-source/Advanced-Notes?style=for-the-badge&labelColor=0d1117)](https://github.com/0304mattidk-source/Advanced-Notes/releases)
[![License](https://img.shields.io/github/license/0304mattidk-source/Advanced-Notes?style=for-the-badge&labelColor=0d1117)](https://github.com/0304mattidk-source/Advanced-Notes/blob/main/LICENSE)
[![Downloads](https://img.shields.io/github/downloads/0304mattidk-source/Advanced-Notes/total?style=for-the-badge&labelColor=0d1117)](https://github.com/0304mattidk-source/Advanced-Notes/releases)
[![Build](https://img.shields.io/github/actions/workflow/status/0304mattidk-source/Advanced-Notes/build.yml?style=for-the-badge&labelColor=0d1117)](https://github.com/0304mattidk-source/Advanced-Notes/actions)

A Minecraft 1.21.1 Fabric mod for writable checklists and pixel drawings. No Create dependency.

## Install

Use Java 21, Fabric Loader 0.16.14 or newer and Fabric API for 1.21.1. Install Fabric API and the Advanced Notes JAR in the mods folder on the client and the dedicated server. For singleplayer, install both on the client.

Download the JAR directly from [the latest release](https://github.com/0304mattidk-source/Advanced-Notes/releases/latest) under Assets. Each successful push build on main publishes a new release. To build locally, run `./gradlew build` (Windows `gradlew.bat build`). The output goes to `build/libs`.

## Play

Find both items under Tools & Utilities or use these shapeless recipes.

| Item | Ingredients |
| --- | --- |
| Noteblock | Book, paper, iron nugget |
| Advanced Noteblock | Book, diamond, feather |

Right-click in the air to edit a held note. Use it on a surface to place it. Right-click a placed note to edit it. Breaking it returns the note with its contents.

Each note has four pages of eleven rows. Click a row to type, press Enter to move down, and click a checkbox to strike through a completed task. Uncheck it to restore the text. Use the bottom arrows to turn pages. Done or Escape saves. Undo or Ctrl+Z reverses up to 32 changes in the open editor.

## Advanced controls

- Click the arrow on the right edge to slide both panels out. The same arrow moves to the far side of the tools and closes both panels.
- The left panel shows the current tool and its controls at the top. Pencil, Brush and Line preview the stroke. The gold border in Colors marks the active color target. Use the Lines switch at the bottom to toggle ruled paper.
- Choose Text and drag across one or more rows to select text. Shift + arrows extends the selection. Ctrl+A selects the page. Copy, cut and paste use plain text.
- Use the Font dropdown or choose Text color and click a swatch. Changes apply to the selection and subsequent typing. With no selection, existing text is unchanged. Long lines scale to fit.
- For a custom text color, type six hex digits or paste a value such as #36BCA9 into the hex field. Press Enter or click Apply. This uses a free slot in the 15-color page palette. Escape cancels.
- Choose Paper color to change the background or right-click a swatch. Editing a Paper or Paint palette slot by hex changes all uses of that slot on the page.
- Select Pencil, Brush, Eraser, Line, Box or Fill on the right. Drag the size slider from 1 to 9 pixels in odd steps. Brush uses a round tip. Box toggles between solid and outline. Fill changes a connected area or replaces a color across the drawing. Clear art keeps the text.
- Drawing and text are separate. The drawing area is 132 × 176 pixels per page. Older landscape drawings keep their 176 × 132 grid centered on the sheet. Clear art switches the page to portrait drawing.

Version 1.3 reads notes from 1.0, 1.1 and 1.2. Update the server and clients together. Older versions cannot open notes saved in the new format.

Placed notes are shared. If someone else saves first, the server rejects the older edit. Stay near the note until you save. Notes are not private or filtered by Minecraft chat moderation.
