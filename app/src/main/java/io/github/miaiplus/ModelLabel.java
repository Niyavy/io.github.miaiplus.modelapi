package io.github.miaiplus;

import android.widget.TextView;
import io.github.miaiplus.hook.HookCallback;
import io.github.miaiplus.hook.Reflector;
import java.util.List;

/**
 * The AI-mode chip still advertises Xiaomi's stock "专家" tier while an external endpoint answers.
 * Relabel it at the display layer: the string is a fixed resource, so the id cannot say which tier
 * the host would offer, only what it paints.
 */
final class ModelLabel {
    private static final String STOCK = "专家";
    private static final String LABEL = "默认模型";

    private ModelLabel() { }

    static void install(ClassLoader loader, List<HookCallback.Unhook> hooks) {
        // setText(int) resolves the resource and delegates here, so one hook covers both paths.
        try {
            hooks.add(Reflector.findAndHookMethod(TextView.class, "setText", CharSequence.class, new HookCallback() {
                @Override protected void beforeHookedMethod(MethodHookParam param) {
                    if (STOCK.contentEquals((CharSequence)param.args[0])) param.args[0] = LABEL;
                }
            }));
        } catch (Throwable failure) {
            XiaoAiHook.note("label:setText:" + failure);
        }
    }
}