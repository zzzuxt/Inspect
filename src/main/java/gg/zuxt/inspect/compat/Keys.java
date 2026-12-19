package gg.zuxt.inspect.compat;

/** Key codes for the running Minecraft version. Use these instead of GLFW or InputConstants. */
public final class Keys {
	private static final KeyCodes CODES = Compat.get().keyCodes();

	public static final int Y = CODES.y();
	public static final int RIGHT_CONTROL = CODES.rightControl();
	public static final int ESCAPE = CODES.escape();
	public static final int TAB = CODES.tab();
	public static final int LEFT = CODES.left();
	public static final int RIGHT = CODES.right();
	public static final int UP = CODES.up();
	public static final int DOWN = CODES.down();
	public static final int ENTER = CODES.enter();
	public static final int KEYPAD_ENTER = CODES.keypadEnter();
	public static final int SPACE = CODES.space();
	public static final int BACKSPACE = CODES.backspace();
	public static final int HOME = CODES.home();
	public static final int END = CODES.end();

	private Keys() {}
}
