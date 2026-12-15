package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import weird.modid.item.InvisibleArmorHelper;

/**
 * Draws a tiny glass-cloak badge on Glass-Cloaked armor icons in inventories
 * so players can see at a glance whether a piece is currently invisible or visible.
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin {
	@Shadow
	public abstract void fill(int x1, int y1, int x2, int y2, int color);

	@Inject(
			method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
			at = @At(
					value = "INVOKE",
					target = "Lorg/joml/Matrix3x2fStack;popMatrix()Lorg/joml/Matrix3x2fStack;"
			)
	)
	private void weirdMod$drawGlassCloakBadge(
			Font font,
			ItemStack stack,
			int x,
			int y,
			String countText,
			CallbackInfo ci
	) {
		if (!InvisibleArmorHelper.hasGlassCloak(stack)) {
			return;
		}
		int bx = x + 10;
		int by = y + 1;
		if (InvisibleArmorHelper.isArmorHidden(stack)) {
			// Hollow cyan glass badge + crisp gleam pixels for INVISIBLE mode
			fill(bx, by, bx + 6, by + 6, 0xCC0D2330);
			fill(bx + 1, by + 1, bx + 5, by + 5, 0xFF55EEFF);
			fill(bx + 2, by + 2, bx + 4, by + 4, 0x44102030);
			fill(bx + 1, by + 4, bx + 2, by + 5, 0xFFFFFFFF);
			fill(bx + 4, by + 1, bx + 5, by + 2, 0xFFFFFFFF);
		} else {
			// Solid emerald badge for VISIBLE mode
			fill(bx, by, bx + 6, by + 6, 0xCC0B2612);
			fill(bx + 1, by + 1, bx + 5, by + 5, 0xFF4AE54A);
			fill(bx + 2, by + 2, bx + 4, by + 4, 0xFFFFFFFF);
		}
	}
}
