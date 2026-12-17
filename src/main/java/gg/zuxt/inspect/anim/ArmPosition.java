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

public enum ArmPosition {
	BLADE(0.631f, -0.554f, -0.736f, -0.1163f, 0.0164f, -0.0450f, 0.9921f, -0.03f, -0.01f, -0.01f, -5, 15, 30),
	MACE(0.560f, -0.744f, -0.820f, -0.1163f, 0.0164f, -0.0450f, 0.9921f, -0.03f, 0.08f, -0.01f, 5, 15, 30),
	TOOL(0.631f, -0.602f, -0.707f, -0.1163f, 0.0164f, -0.0450f, 0.9921f, -0.03f, -0.01f, -0.01f, 5, 15, 30),
	ROD(0.560f, -0.731f, -0.557f, -0.1772f, -0.0425f, -0.1168f, 0.9763f, 0, 0, 0, 5, 15, 30),
	BOW(0.631f, -0.247f, -0.895f, -0.1163f, 0.0164f, -0.0450f, 0.9921f, 0, -0.14f, 0.20f, -20, 15, 30),
	CROSSBOW(0.574f, -0.280f, -0.488f, 0.1959f, -0.0853f, 0.0345f, 0.9763f, 0.014f, -0.248f, -0.218f, -1, 45, -60),
	SPEAR(0.756f, -0.513f, -0.641f, -0.1883f, -0.0185f, -0.1051f, 0.9763f, 0, 0, 0, -10, 8, 35),
	TRIDENT(0.781f, -0.533f, -0.671f, -0.1883f, -0.0185f, -0.1051f, 0.9763f, 0.12f, 0, 0, -10, 8, 35),
	FLAT(0.631f, -0.524f, -0.558f, 0f, 0f, 0f, 1f, 0, 0, 0, 0, 0, 0),
	BANNER(0.596f, -0.524f, -0.558f, 0f, 0f, 0f, 1f, 0, 0, 0, 0, 0, 0),
	CONSUMABLE(0.631f, -0.543f, -0.539f, 0f, 0f, 0f, 1f, 0, -0.02f, -0.02f, -45, 10, 10),
	BLOCK(0.530f, -0.755f, -0.680f, 0f, 0f, 0f, 1f, 0, 0, 0, 0, 0, 0),
	NONE(0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0);

	public static final float FIST_X = 0.6526f;
	public static final float FIST_Y = -0.4886f;
	public static final float FIST_Z = -1.0243f;

	public final float gx, gy, gz;
	public final float qx, qy, qz, qw;
	public final float ox, oy, oz, orx, ory, orz;

	ArmPosition(float gx, float gy, float gz, float qx, float qy, float qz, float qw, float ox, float oy, float oz, float orx, float ory, float orz) {
		this.ox = ox;
		this.oy = oy;
		this.oz = oz;
		this.orx = orx;
		this.ory = ory;
		this.orz = orz;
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

	public float armRoll() {
		return switch (this) {
			case BLADE, MACE, TOOL, ROD, SPEAR, TRIDENT, CONSUMABLE -> 90.0f;
			default -> 0.0f;
		};
	}

	public static ArmPosition of(ItemStack stack) {
		if (stack.isEmpty()) return NONE;
		if (stack.getItem() instanceof TridentItem) return TRIDENT;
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
		if (stack.is(ItemTags.BANNERS)) return BANNER;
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
