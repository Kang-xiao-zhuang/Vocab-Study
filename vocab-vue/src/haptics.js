// Tiny haptic helper — no-ops where the device/browser has no vibration motor.
export function tap(ms = 12) {
  try { if (navigator.vibrate) navigator.vibrate(ms) } catch (e) { /* ignore */ }
}
export function buzz(pattern) {
  try { if (navigator.vibrate) navigator.vibrate(pattern) } catch (e) { /* ignore */ }
}
