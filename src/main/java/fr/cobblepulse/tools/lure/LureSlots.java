package fr.cobblepulse.tools.lure;

import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.AccessoriesContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Seule classe qui touche Accessories : leurres portes dans l'emplacement dedie « cobblepulse_lure »
 * (data/cobblepulse_tools/accessories/slot/cobblepulse_lure.json, tag accessories:cobblepulse_lure).
 */
public final class LureSlots {
    public static final String SLOT = "cobblepulse_lure";

    /** Un emplacement contenant un leurre : conteneur + index, pour pouvoir remplacer l'objet. */
    public record Worn(Container container, int index, AccessoriesContainer accessories) {
        public ItemStack stack() {
            return container.getItem(index);
        }

        public void set(ItemStack st) {
            container.setItem(index, st);
            if (accessories != null) accessories.markChanged();
            container.setChanged();
        }
    }

    private LureSlots() {}

    private static final java.util.Set<Player> REBUILT = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    public static AccessoriesContainer container(Player p) {
        AccessoriesCapability cap = AccessoriesCapability.get(p);
        if (cap == null) return null;
        AccessoriesContainer c = cap.getContainers().get(SLOT);
        if (c == null && REBUILT.add(p)) {
            // emplacements pas encore construits pour cette entite : une seule reconstruction
            cap.updateContainers();
            c = cap.getContainers().get(SLOT);
        }
        return c;
    }

    /** Leurres portes dans l'emplacement Leurre (plusieurs si un datapack augmente le nombre d'emplacements). */
    public static List<Worn> worn(Player p) {
        List<Worn> out = new ArrayList<>();
        AccessoriesContainer c = container(p);
        if (c == null) return out;
        Container inv = c.getAccessories();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof LureItem) out.add(new Worn(inv, i, c));
        }
        return out;
    }

    /** Place un objet dans le premier emplacement Leurre (staff / tests). Faux si l'emplacement n'existe pas. */
    public static boolean equip(Player p, ItemStack st) {
        AccessoriesContainer c = container(p);
        if (c == null || c.getAccessories().getContainerSize() == 0) return false;
        c.getAccessories().setItem(0, st);
        c.markChanged();
        return true;
    }
}
