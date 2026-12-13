// SPDX-License-Identifier: GPL-3.0-or-later
package dev.idroid.panel;

/** Pure choices shared by the GPU startup and its settings. */
final class GraphicsPolicy {
    private GraphicsPolicy() { }

    /** The selected driver is tried first, never if it is not present; the other is a fallback. */
    static boolean preferTurnip(String choice, boolean available, boolean remembered) {
        if (!available) return false;
        if ("TURNIP_FIRST".equals(choice)) return true;
        if ("SYSTEM_FIRST".equals(choice)) return false;
        return remembered;
    }

    /** A user limit is a ceiling, not a promise that the display or guest can attain it. */
    static float capRate(float allowed, int limit) {
        return limit > 0 && allowed > limit ? limit : allowed;
    }
}
