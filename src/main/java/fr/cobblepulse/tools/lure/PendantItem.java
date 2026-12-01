package fr.cobblepulse.tools.lure;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Pendentif vide (argent / or) : base de fabrication des leurres, non enchantable. */
public class PendantItem extends Item {
    public PendantItem(Properties props) {
        super(props);
    }

    @Override
    public boolean isEnchantable(ItemStack st) {
        return false;
    }

    @Override
    public void inventoryTick(ItemStack st, Level level, Entity e, int slot, boolean selected) {
        if (!level.isClientSide) LureItem.stripEnchantments(st);
    }
}
