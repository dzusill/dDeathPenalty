package me.dzusill.core.hook;

import me.dzusill.core.CorePlugin;
import me.dzusill.core.service.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Registers and resolves {@link PluginHook}s. Each registered hook is given a chance to set itself
 * up if its target plugin is present; callers later resolve a hook only when it is active,
 * keeping optional-dependency handling in one place.
 */
public final class HookManager implements Service {

    private final CorePlugin plugin;
    private final Map<Class<? extends PluginHook>, PluginHook> hooks = new LinkedHashMap<>();

    public HookManager(CorePlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Registers a hook and attempts to enable it. Logs whether the integration became active.
     */
    public <T extends PluginHook> T register(T hook) {
        hook.tryEnable();
        hooks.put(hook.getClass(), hook);
        if (hook.isActive()) {
            plugin.getLogger().info("Hooked into " + hook.pluginName());
        }
        return hook;
    }

    /**
     * @return the registered hook if it is active, otherwise empty
     */
    @SuppressWarnings("unchecked")
    public <T extends PluginHook> Optional<T> get(Class<T> type) {
        PluginHook hook = hooks.get(type);
        return hook != null && hook.isActive() ? Optional.of((T) hook) : Optional.empty();
    }

    /**
     * @return {@code true} if a hook of the given type is registered and active
     */
    public boolean isActive(Class<? extends PluginHook> type) {
        PluginHook hook = hooks.get(type);
        return hook != null && hook.isActive();
    }
}
