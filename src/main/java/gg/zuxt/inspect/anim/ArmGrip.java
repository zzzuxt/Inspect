package gg.zuxt.inspect.anim;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.EmptyBlockGetter;

public enum ArmGrip {
	BLADE(0.631f, -0.614f, -0.756f, -0.1163f, 0.0164f, -0.0450f, 0.9921f),
	MACE(0.560f, -0.744f, -0.820f, -0.1163f, 0.0164f, -0.0450f, 0.9921f),
	TOOL(0.631f, -0.602f, -0.752f, -0.1163f, 0.0164f, -0.0450f, 0.9921f),
	ROD(0.560f, -0.731f, -0.557f, -0.1772f, -0.0425f, -0.1168f, 0.9763f),
	BOW(0.631f, -0.247f, -0.895f, -0.1163f, 0.0164f, -0.0450f, 0.9921f),
	CROSSBOW(0.554f, -0.320f, -0.388f, 0.1959f, -0.0853f, 0.0345f, 0.9763f),
	SPEAR(0.756f, -0.513f, -0.691f, -0.1883f, -0.0185f, -0.1051f, 0.9763f),
	FLAT(0.631f, -0.474f, -0.578f, 0f, 0f, 0f, 1f),
	CONSUMABLE(0.631f, -0.493f, -0.569f, 0f, 0f, 0f, 1f),
	BLOCK(0.560f, -0.645f, -0.720f, 0f, 0f, 0f, 1f),
	NONE(0, 0, 0, 0, 0, 0, 1);

	public static final float FIST_X = 0.7206f, FIST_Y = -0.4886f, FIST_Z = -1.0243f;

	public final float gx, gy, gz;
	public final float qx, qy, qz, qw;

	ArmGrip(float gx, float gy, float gz, float qx, float qy, float qz, float qw) {
		this.gx = gx;
		this.gy = gy;
		this.gz = gz;
		this.qx = qx;
		this.qy = qy;
		this.qz = qz;
		this.qw = qw;
	}

	public String label() {
		String n = name();
		return n.charAt(0) + n.substring(1).toLowerCase();
	}

	public static ArmGrip of(ItemStack stack) {
		if (stack.isEmpty()) return NONE;
		if (stack.getItem() instanceof TridentItem) return NONE;
		if (stack.has(DataComponents.BLOCKS_ATTACKS)) return NONE;
		if (stack.has(DataComponents.MAP_ID)) return NONE;
		if (stack.is(ItemTags.SPEARS)) return SPEAR;
		if (stack.is(Items.MACE)) return MACE;
		if (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)) return BLADE;
		if (stack.getItem() instanceof CrossbowItem) return CROSSBOW;
		if (stack.getItem() instanceof BowItem) return BOW;
		if (stack.is(Items.FISHING_ROD) || stack.is(Items.CARROT_ON_A_STICK) || stack.is(Items.WARPED_FUNGUS_ON_A_STICK)) return ROD;
		if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES)
				|| stack.has(DataComponents.TOOL) || stack.has(DataComponents.WEAPON)
				|| stack.is(Items.BRUSH) || stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.SHEARS)) return TOOL;
		if (stack.has(DataComponents.FOOD) || stack.has(DataComponents.CONSUMABLE)
				|| stack.has(DataComponents.POTION_CONTENTS)) return CONSUMABLE;
		if (isSolidBlock(stack)) return BLOCK;
		return FLAT;
	}

	public static boolean isSolidBlock(ItemStack stack) {
		if (!(stack.getItem() instanceof BlockItem blockItem)) return false;
		try {
			return !blockItem.getBlock().defaultBlockState().getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
		} catch (RuntimeException e) {
			return true;
		}
	}
}
