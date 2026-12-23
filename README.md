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

- Click Paper to cycle colors, or right-click a palette swatch for a specific paper color. Toggle Lines independently per page.
- Text mode sets the page ink and switches between Regular, Bold, Italic and Uniform. Styles that would overflow an existing row are skipped.
- Select Pencil, Brush, Eraser, Line, Box or Fill on the right. Click Size to change width. Brush uses a round tip. Box toggles between solid and outline. Fill changes a connected area or replaces a color across the drawing. Clear art keeps the text.
- Drawing and text are separate. The drawing area is 176 × 132 pixels per page.

Placed notes are shared. If someone else saves first, the server rejects the older edit. Stay near the note until you save. Notes are not private or filtered by Minecraft chat moderation.
