# Design Briefs

Visual identity: original. Primary color deep navy-blue with a warm amber accent. Keep the look simple, flat, and recognizable at small sizes. Do not imitate the logos, icons, color schemes, or layouts of any other compass, level, measuring or utility app. Use only original shapes and the Compass Toolkit name.

Suggested palette:
- Primary: #1F3A5F (navy blue)
- Dark navy for contrast: #142742
- Light surface: #F4F6FA
- Accent (use sparingly): #F5B83D (amber, the "north" marker)
- Text on light: #101828

## 1. Adaptive app icon

Deliverables:
- Store icon: 512 x 512 px PNG, 32-bit, no transparency, no rounded corners (Play applies its own mask).
- Adaptive icon layers for Android: foreground and background, each 432 x 432 px canvas, with the artwork inside the 288 x 288 px safe zone at the center.
- Monochrome layer for themed icons (Android 13+): single-color silhouette of the foreground, 432 x 432 px.

Concept:
- Background layer: solid navy #1F3A5F, or a very subtle flat gradient to #142742.
- Foreground layer: a simple original mark, such as a ring with a single amber needle pointing up, with a short level bar across the lower part of the ring. Keep it to 2 to 3 shapes.
- Avoid: a standard compass rose with 8 or 16 points, a red-and-white needle, a bubble-in-vial shape copied from a known level, a protractor with the default numbered arc, and any shape close to a well-known measuring app icon.

Checks:
- Readable at 48 px.
- Works as a single-color monochrome silhouette.
- Passes a test in circle, squircle, and square masks.

## 2. Feature graphic

- Size: 1024 x 500 px, PNG or JPG, no transparency.
- Text: "Compass Toolkit" and a short line: "Compass, level, ruler, protractor, sound meter and flashlight."
- Layout: navy background, the icon mark at left, a stylized compass ring and a bubble level bar at right with an amber needle.
- Keep important content away from the edges (at least 40 px margin).
- Do not include Play badges, price text, or claims like "most accurate", "professional grade" or "100% accurate."

## 3. Phone screenshots (4 to 6 required, 1080 x 1920 px or 1080 x 2400 px)

Each screenshot should use the real app UI with a caption bar at the top. Captions are short, plain, and accurate.

1. Caption: "Six measuring tools in one app." Screen: the tool menu with all six tools visible.
2. Caption: "A compass that shows true or magnetic north." Screen: the compass dial with the heading and the north setting visible.
3. Caption: "Check if a surface is level." Screen: the bubble level with the bubble centred on a flat reading.
4. Caption: "Measure in centimetres or inches." Screen: the ruler with the unit switch visible.
5. Caption: "Measure angles and slope." Screen: the protractor or inclinometer with a sample angle shown.
6. Caption: "Sound meter and flashlight included." Screen: the sound meter with an approximate dB reading, or the flashlight screen.

Style rules:
- Caption text: dark text on a light surface (#F4F6FA) or white text on navy (#1F3A5F). Minimum 48 px font on the 1080 px wide canvas.
- Use the same caption position and device frame on all screenshots.
- Use sample readings only. Do not show a real location, a real street, or any personal data. Do not show a real noise source as a sample.
- Do not show ads in screenshots.
- Do not show third-party app names, logos, product brands, or competitor comparisons.

## Accessibility notes for all assets

- Text contrast must meet WCAG AA (4.5:1 for body text, 3:1 for large text).
- Do not rely on color alone to communicate state. For example, the level's "level" state and the compass's north setting must use text or an icon, not only color.
