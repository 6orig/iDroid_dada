// SPDX-License-Identifier: GPL-3.0-or-later
package dev.idroid.panel;

public final class GraphicsPolicyTest {
    public static void main(String[] args) {
        if (GraphicsPolicy.preferTurnip("TURNIP_FIRST", false, true)) throw new AssertionError("missing driver");
        if (!GraphicsPolicy.preferTurnip("TURNIP_FIRST", true, false)) throw new AssertionError("turnip first");
        if (GraphicsPolicy.preferTurnip("SYSTEM_FIRST", true, true)) throw new AssertionError("system first");
        if (!GraphicsPolicy.preferTurnip("AUTO", true, true)) throw new AssertionError("remembered");
        if (GraphicsPolicy.preferTurnip("unknown", true, false)) throw new AssertionError("unknown");
        if (GraphicsPolicy.capRate(144, 120) != 120 || GraphicsPolicy.capRate(90, 120) != 90
                || GraphicsPolicy.capRate(120, 60) != 60 || GraphicsPolicy.capRate(120, 0) != 120
                || GraphicsPolicy.capRate(0, 120) != 0) throw new AssertionError("refresh cap");
    }
}
