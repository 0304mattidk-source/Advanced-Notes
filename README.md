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

Each note has four pages of eleven rows. Click a row to type, press Enter to move down, and click a checkbox to mark a task. Use the bottom arrows to turn pages. Done or Escape saves. Undo or Ctrl+Z reverses up to 32 changes in the open editor.

## Advanced controls

- Both side panels start closed. Click the top left arrow for settings and the top right arrow for tools. Click either arrow again to hide its panel.
- Choose Paper or Ink (Paint for drawing), then click a swatch. Right-click a swatch to set the paper directly. Toggle Lines independently per page.
- To customize a palette slot, select it, click the hex field, type six RGB digits or paste a value such as #36BCA9, then click Apply or press Enter. Escape cancels. This recolors every use of that slot on the current page, including existing strokes. Undo restores the previous color.
- In Text mode, open the Font dropdown for Regular, Bold, Italic or Uniform. Fonts that would overflow an existing row are disabled.
- Select Pencil, Brush, Eraser, Line, Box or Fill on the right. Drag the size slider from 1 to 9 pixels in odd steps. Brush uses a round tip. Box toggles between solid and outline. Fill changes a connected area or replaces a color across the drawing. Clear art keeps the text.
- Drawing and text are separate. The drawing area is 176 × 132 pixels per page.

Version 1.1 reads notes from 1.0. Update the server and clients together. Older versions cannot open notes saved in the new format.

Placed notes are shared. If someone else saves first, the server rejects the older edit. Stay near the note until you save. Notes are not private or filtered by Minecraft chat moderation.
