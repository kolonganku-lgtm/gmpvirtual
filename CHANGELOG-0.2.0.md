# Version 0.2.0 — USB Scanner foundation

- Added a read-only USB Host inventory on the main screen.
- Added a separate Android InputDevice inventory with device ID, descriptor, VID/PID, sources, and virtual/physical status.
- Displayed USB device path and interface class details to help diagnose two identical controllers.
- Kept the existing Root, Shizuku, Accessibility build option, native input engine, remapping, and virtual-pad pipeline unchanged.
- No USB interfaces are claimed and no HID input is intercepted in this version.

This version is a scanner/diagnostic foundation only. It does not yet assign Player 1/Player 2 or inject inputs into another application.
