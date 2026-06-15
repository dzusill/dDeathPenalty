package me.dzusill.core.example.module;

import me.dzusill.core.CorePlugin;
import me.dzusill.core.hook.EssentialsHook;
import me.dzusill.core.hook.HookManager;
import me.dzusill.core.hook.PlaceholderApiHook;
import me.dzusill.core.hook.VaultHook;
import me.dzusill.core.module.AbstractModule;

/**
 * Wires up optional third-party integrations. Each hook self-checks for its plugin's presence, so
 * registering them all here is safe regardless of what is installed.
 */
public final class IntegrationModule extends AbstractModule {

    public IntegrationModule(CorePlugin plugin) {
        super(plugin);
    }

    @Override
    public String name() {
        return "Integrations";
    }

    @Override
    public void onEnable() {
        HookManager hooks = new HookManager(plugin);
        hooks.register(new VaultHook());
        hooks.register(new PlaceholderApiHook());
        hooks.register(new EssentialsHook());
        provide(HookManager.class, hooks);
    }
}
