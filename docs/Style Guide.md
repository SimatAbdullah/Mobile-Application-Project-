# Loopit - Style Guide

This style guide documents the design foundations and UI styling of the final Loopit application.

## 1. Color Palette

### Material 3 Theme Colors

| Color | Hex Code | Theme Role |
| --- | --- | --- |
| Purple 80 | #D0BCFF | Dark theme primary |
| Purple Grey 80 | #CCC2DC | Dark theme secondary |
| Pink 80 | #EFB8C8 | Dark theme tertiary |
| Purple 40 | #6650A4 | Light theme primary |
| Purple Grey 40 | #625B71 | Light theme secondary |
| Pink 40 | #7D5260 | Light theme tertiary |

The application uses MyLoopitTheme with Material 3 light and dark color schemes. Dynamic color is enabled by default on supported Android 12+ devices.

### Custom Screen Colors

| Color | Hex Code | Usage |
| --- | --- | --- |
| Purple | #6B3CE9 | Rewards and Collection Map interface elements |
| Blue-violet | #504DCC | Collection Point Details interface elements |

Individual screens may define additional colors for backgrounds, text, buttons, and status indicators.

## 2. Typography

The application uses the default Android font family and scalable text units (sp).

| Property | Configured Body Style |
| --- | --- |
| Font family | Default |
| Font weight | Normal |
| Font size | 16 sp |
| Line height | 24 sp |
| Letter spacing | 0.5 sp |

Individual screens define additional font sizes and weights for titles, headings, labels, statistics, and supporting text.

## 3. UI Components

The application uses Jetpack Compose and Material 3 components.

| Component | Purpose |
| --- | --- |
| Text and Icon | Displaying information and visual indicators |
| Button and OutlinedButton | Primary and secondary actions |
| NavigationBar and NavigationBarItem | Bottom navigation |
| Card | Presenting statistics and grouped information |
| Checkbox | Pre-disposal checklist interactions |
| LinearProgressIndicator | Displaying progress |
| Switch | Notification preferences |
| TextField and OutlinedTextField | Authentication, search, and user input |
| FilterChip | Filtering collection points |
| AlertDialog | Confirmation messages and device selection |

## 4. Navigation Design

The application provides four main bottom navigation tabs:

- Home
- Map
- Rewards
- Profile

Additional screens are accessed through buttons, navigation callbacks, and user actions.

The navigation structure is managed through Navigation Compose, AppNavGraph, and Routes.

See [Navigation Map](navigation-map.png).

## 5. Accessibility and Usability

The application supports:

- Scalable text sizes using sp.
- Text labels and icons for important actions.
- Content descriptions for selected interactive elements.
- Input validation and feedback messages.
- Loading, error, and empty states.
- Manual device selection when AI-assisted identification is unsuccessful.

Manual font scaling testing was performed at 130% on the Android emulator. The tested screens remained readable and usable.

Full TalkBack testing was not completed.

## 6. Design Consistency

The design uses Material 3 components, purple interface accents, card-based layouts, and clear navigation patterns.

Shared theme settings and reusable UI components support consistency across the application, while individual screens retain their feature-specific styling.

The final implementation is based on the original Loopit design with refinements introduced during development and functional testing.
