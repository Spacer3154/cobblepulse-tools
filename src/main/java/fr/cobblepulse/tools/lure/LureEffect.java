package fr.cobblepulse.tools.lure;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Effet de statut purement visuel (icone en haut a droite, nom + temps restant dans l'inventaire), comme une potion :
 * il suit le leurre porte. Le leurre fort s'affiche au niveau II. Aucun effet de jeu propre.
 */
public class LureEffect extends MobEffect {
    public LureEffect(int color) {
        super(MobEffectCategory.BENEFICIAL, color);
    }
}
