package gg.zuxt.inspect.compat;

/**
 * The key codes Inspect uses. Minecraft's own constants (InputConstants.KEY_*) are inlined by the
 * compiler and their values changed in 26.3, so the shared code reads them from here instead.
 */
public record KeyCodes(int y, int rightControl, int escape, int tab, int left, int right, int up, int down,
					   int enter, int keypadEnter, int space, int backspace, int home, int end) {
}
