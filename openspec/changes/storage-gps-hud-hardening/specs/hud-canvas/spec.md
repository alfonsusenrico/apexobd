## ADDED Requirements

### Requirement: HUD Widget Delete Confirmation
Removing any HUD component via the Edit Mode toolbar or the Component Edit dialog SHALL require explicit user confirmation in a modal dialog before deleting the widget from Room persistence, and the Edit Mode delete action SHALL not be placed adjacent to `Done ✓`.

#### Scenario: Tapping remove opens confirmation dialog
- **WHEN** the driver taps `"×"` in Edit Mode or `Remove Component` in the Component Edit dialog
- **THEN** a confirmation dialog naming the selected component appears, canceling preserves the widget untouched, and confirming deletes it.
