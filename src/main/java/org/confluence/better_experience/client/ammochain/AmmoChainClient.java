package org.confluence.better_experience.client.ammochain;

import net.minecraft.client.Minecraft;
import org.confluence.better_experience.client.gui.AmmoChainScreen;
import org.confluence.better_experience.data.component.AmmoChainSettings;
import org.confluence.better_experience.item.AmmoChain;

public final class AmmoChainClient {
    private AmmoChainClient() {
    }

    public static void open(int slot, AmmoChainSettings settings) {
        var minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || slot < 0
            || slot >= minecraft.player.getInventory().getContainerSize()
            || !(minecraft.player.getInventory().getItem(slot).getItem() instanceof AmmoChain)) return;
        minecraft.setScreen(new AmmoChainScreen(slot, settings));
    }
}
