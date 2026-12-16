package gg.zuxt.inspect.anim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;

public enum ItemCategory {
	GLOBAL("global", "Everything Else", Animations.GLOBAL, Animations.GLOBAL_RARE),
	MELEE("melee", "Swords, Axes & Mace", Animations.MELEE, Animations.MELEE_RARE),
	SPEAR("spear", "Spears & Trident", Animations.SPEAR, Animations.SPEAR_RARE),
	BOW("bow", "Bows", Animations.BOW, Animations.BOW_RARE),
	CROSSBOW("crossbow", "Crossbows", Animations.CROSSBOW, Animations.CROSSBOW_RARE),
	TOOL("tool", "Tools", Animations.TOOL, Animations.TOOL_RARE),
	CONSUMABLE("consumable", "Food & Potions", Animations.CONSUMABLE, Animations.CONSUMABLE_RARE),
	BLOCK("block", "Blocks", Animations.BLOCK, Animations.BLOCK_RARE),
	SHIELD("shield", "Shields", Animations.SHIELD, Animations.SHIELD_RARE),
	HAND("hand", "Empty Hand", Animations.HAND, Animations.HAND_RARE);

	public final String id;
	public final String label;
	public final InspectAnimation normal;
	public final InspectAnimation rare;

	ItemCategory(String id, String label, InspectAnimation normal, InspectAnimation rare) {
		this.id = id;
		this.label = label;
		this.normal = normal;
		this.rare = rare;
	}

	public static ItemCategory classify(ItemStack stack) {
		if (stack.isEmpty()) return HAND;
		if (stack.is(ItemTags.SPEARS) || stack.getItem() instanceof TridentItem) return SPEAR;
		if (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(Items.MACE)) return MELEE;
		if (stack.getItem() instanceof CrossbowItem) return CROSSBOW;
		if (stack.getItem() instanceof BowItem) return BOW;
		if (stack.has(DataComponents.BLOCKS_ATTACKS)) return SHIELD;
		if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES)
				|| stack.has(DataComponents.TOOL)
				|| stack.is(Items.SHEARS) || stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FISHING_ROD)
				|| stack.is(Items.BRUSH) || stack.is(Items.SPYGLASS)) return TOOL;
		if (stack.has(DataComponents.FOOD) || stack.has(DataComponents.CONSUMABLE)
				|| stack.has(DataComponents.POTION_CONTENTS)) return CONSUMABLE;
		if (stack.has(DataComponents.WEAPON)) return MELEE;
		if (ArmGrip.isSolidBlock(stack)) return BLOCK;
		return GLOBAL;
	}

	public static ItemCategory byId(String id) {
		for (ItemCategory c : values()) if (c.id.equals(id)) return c;
		return null;
	}
}
