# VutaRide UI Design System 5.15

## Visual language
- Canvas: `#080E16`
- Primary surface: `#111C28`
- Elevated surface: `#172536`
- Champagne accent: `#E7C98E`
- Teal secondary: `#72D7CF`
- Divider / outline: `#29394A`
- Muted text: `#9BAAB8`

## Components
- App navigation: four primary destinations plus a fifth Khám phá entry; the complete destination set is exposed in a 3-column bottom sheet.
- Active destination: champagne icon and label on a warm slate selection surface.
- Live telemetry: high-contrast speed readout, live status chip and deep gradient instrument panel.
- Activity selector: icon + label for cycle, motorcycle, car and truck; other fitness activities use a navigation/activity glyph.
- Cards: 12–28dp rounded geometry depending on hierarchy; consistent dark surfaces and restrained outlines.

## Interaction principles
- Preserve tab IDs and route mapping to avoid breaking deep navigation.
- Do not unmount the YouTube WebView while another tab is selected; this preserves its media session.
- Keep the GPS service and active ride state independent of visual composition.
- Keep emergency actions visible in the global header outside map/focus modes.
- All secondary destinations remain one tap away through Khám phá.
