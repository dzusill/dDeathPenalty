/*******************************************************************************
 *
 *     CommentedConfiguration
 *     Developed by Ome_R
 *
 *     You may use the resource and/or modify it - but not
 *     claiming it as your own work. You are not allowed
 *     to remove this message, unless being permitted by
 *     the developer of the resource.
 *
 *     Spigot: https://www.spigotmc.org/resources/authors/ome_r.25629/
 *     MC-Market: https://www.mc-market.org/resources/authors/40228/
 *     Github: https://github.com/OmerBenGera?tab=repositories
 *     Website: https://bg-software.com/
 *
 *******************************************************************************/

package me.dzusill.core.config;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A {@link YamlConfiguration} that preserves comments and auto-syncs missing keys/comments from
 * the bundled resource. This lets shipped defaults evolve across plugin versions without losing
 * user edits: new keys are added, existing values are kept, and comments stay attached.
 */
public class Config extends YamlConfiguration {

    private final Map<String, String> configComments = new HashMap<>();

    private boolean creationFailure = false;

    private String pluginPath = null;
    private String serverPath = null;
    private String[] ignoredSections = null;
    private File file = null;
    private Plugin plugin = null;

    /**
     * Loads (creating if needed) a config file from the plugin data folder and syncs it against
     * the bundled resource.
     *
     * @param plugin          owning plugin, used to resolve the bundled resource and data folder
     * @param resourcePath    path of the default resource inside the jar
     * @param serverPath      relative path of the file inside the plugin data folder
     * @param ignoredSections sections that should not be overwritten if already present
     */
    public static Config loadConfig(Plugin plugin, String resourcePath, String serverPath, String... ignoredSections) {
        File f = new File(plugin.getDataFolder(), serverPath);

        if (!f.exists()) {
            try {
                f.getParentFile().mkdirs();
                if (plugin.getResource(resourcePath) != null) {
                    plugin.saveResource(resourcePath, false);
                } else {
                    f.createNewFile();
                }
            } catch (Exception ex) {
                plugin.getLogger().warning("Could not create config file " + serverPath + ": " + ex.getMessage());
            }
        }

        Config cfg = Config.loadConfiguration(f);
        cfg.pluginPath = resourcePath;
        cfg.serverPath = serverPath;
        cfg.ignoredSections = ignoredSections;
        cfg.file = f;
        cfg.plugin = plugin;
        cfg.syncWithConfig(f, plugin.getResource(resourcePath), ignoredSections);
        return cfg;
    }

    /**
     * Saves the config back to the file it was loaded from.
     */
    public void save() {
        save(file);
    }

    /**
     * Reloads this config from disk and re-syncs it with the bundled resource.
     *
     * @return a fresh, fully-loaded instance
     */
    public Config reload() {
        return loadConfig(plugin, pluginPath, serverPath, ignoredSections);
    }

    public Collection<String> getKeys(String path) {
        ConfigurationSection section = getConfigurationSection(path);
        return section == null ? new ArrayList<>() : section.getKeys(false);
    }

    public boolean exists(String path) {
        return isConfigurationSection(path);
    }

    @Override
    public String getName() {
        return file == null ? "unknown" : file.getName();
    }

    /**
     * Syncs this config against another resource, adding missing keys and comments while keeping
     * existing values. Acts as an automatic config updater across plugin versions.
     */
    public void syncWithConfig(File file, InputStream resource, String... ignoredSections) {
        if (creationFailure || resource == null) {
            return;
        }

        Config cfg = loadConfiguration(resource, file.getName());
        if (syncConfigurationSection(cfg, cfg.getConfigurationSection(""), Arrays.asList(ignoredSections)) && file != null) {
            save(file);
        }
    }

    public void setComment(String path, String comment) {
        if (comment == null) {
            configComments.remove(path);
        } else {
            configComments.put(path, comment);
        }
    }

    public String getComment(String path) {
        return getComment(path, null);
    }

    public String getComment(String path, String def) {
        return configComments.getOrDefault(path, def);
    }

    public boolean containsComment(String path) {
        return getComment(path) != null;
    }

    public boolean hasFailed() {
        return creationFailure;
    }

    /**
     * Loads keys, values and comments from raw YAML contents. Not an override of
     * {@code loadFromString(String)}; the extra {@code name} is used only for diagnostics.
     */
    public void loadFromString(String contents, String name) throws InvalidConfigurationException {
        super.loadFromString(contents);

        String[] lines = contents.split("\n");
        int currentIndex = 0;

        StringBuilder comments = new StringBuilder();
        String currentSection = "";

        while (currentIndex < lines.length) {
            if (isComment(lines[currentIndex])) {
                comments.append(lines[currentIndex]).append("\n");
            } else if (isNewSection(lines[currentIndex])) {
                currentSection = getSectionPath(this, lines[currentIndex], currentSection);
                if (comments.length() > 0) {
                    setComment(currentSection, comments.toString().substring(0, comments.length() - 1));
                }
                comments = new StringBuilder();
            }
            currentIndex++;
        }
    }

    @Override
    public void save(File file) {
        try {
            super.save(file);
        } catch (Exception ex) {
            Bukkit.getLogger().warning("Could not save config " + getName() + ": " + ex.getMessage());
        }
    }

    @Override
    public String saveToString() {
        this.options().setHeader(new ArrayList<>());
        List<String> lines = new ArrayList<>(Arrays.asList(super.saveToString().split("\n")));

        int currentIndex = 0;
        String currentSection = "";

        while (currentIndex < lines.size()) {
            String line = lines.get(currentIndex);

            if (isNewSection(line)) {
                currentSection = getSectionPath(this, line, currentSection);
                if (containsComment(currentSection)) {
                    lines.add(currentIndex, getComment(currentSection));
                    currentIndex++;
                }
            }
            currentIndex++;
        }

        StringBuilder contents = new StringBuilder();
        for (String line : lines) {
            contents.append("\n").append(line);
        }

        return contents.length() == 0 ? "" : contents.substring(1);
    }

    private boolean syncConfigurationSection(Config commentedConfig, ConfigurationSection section, List<String> ignoredSections) {
        boolean changed = false;

        for (String key : section.getKeys(false)) {
            String path = section.getCurrentPath().isEmpty() ? key : section.getCurrentPath() + "." + key;

            if (section.isConfigurationSection(key)) {
                boolean isIgnored = ignoredSections.stream().anyMatch(path::contains);
                boolean containsSection = contains(path);
                if (!containsSection || !isIgnored) {
                    changed = syncConfigurationSection(commentedConfig, section.getConfigurationSection(key), ignoredSections) || changed;
                }
            } else if (!contains(path)) {
                set(path, section.get(key));
                changed = true;
            }

            if (commentedConfig.containsComment(path) && !commentedConfig.getComment(path).equals(getComment(path))) {
                setComment(path, commentedConfig.getComment(path));
                changed = true;
            }
        }

        if (changed) {
            correctIndexes(section, getConfigurationSection(section.getCurrentPath()));
        }

        return changed;
    }

    private Config flagAsFailed() {
        creationFailure = true;
        return this;
    }

    public static Config loadConfiguration(File file) {
        try {
            FileInputStream stream = new FileInputStream(file);
            return loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8), file.getName());
        } catch (FileNotFoundException ex) {
            Bukkit.getLogger().warning("File " + file.getName() + " doesn't exist.");
            return new Config().flagAsFailed();
        }
    }

    public static Config loadConfiguration(InputStream inputStream, String name) {
        return loadConfiguration(new InputStreamReader(inputStream, StandardCharsets.UTF_8), name);
    }

    public static Config loadConfiguration(Reader reader, String name) {
        Config config = new Config();

        try (BufferedReader bufferedReader = reader instanceof BufferedReader ? (BufferedReader) reader : new BufferedReader(reader)) {
            StringBuilder contents = new StringBuilder();

            String line;
            while ((line = bufferedReader.readLine()) != null) {
                contents.append(line).append('\n');
            }

            config.loadFromString(contents.toString(), name);
        } catch (IOException | InvalidConfigurationException ex) {
            Bukkit.getLogger().warning("Loading " + name + " failed: " + ex.getMessage());
            config.flagAsFailed();
        }

        return config;
    }

    private static boolean isNewSection(String line) {
        String trimLine = line.trim();
        return trimLine.contains(": ") || trimLine.endsWith(":");
    }

    private static String getSectionPath(Config commentedConfig, String line, String currentSection) {
        String newSection = line.trim().split(": ")[0];

        if (newSection.endsWith(":")) {
            newSection = newSection.substring(0, newSection.length() - 1);
        }
        if (newSection.startsWith(".")) {
            newSection = newSection.substring(1);
        }
        if (newSection.startsWith("'") && newSection.endsWith("'")) {
            newSection = newSection.substring(1, newSection.length() - 1);
        }

        if (!currentSection.isEmpty() && commentedConfig.contains(currentSection + "." + newSection)) {
            newSection = currentSection + "." + newSection;
        } else {
            String parentSection = currentSection;
            while (!parentSection.isEmpty()
                    && !commentedConfig.contains((parentSection = getParentPath(parentSection)) + "." + newSection)) {
                // walk up the parent chain until a matching path is found
            }
            newSection = parentSection.trim().isEmpty() ? newSection : parentSection + "." + newSection;
        }

        return newSection;
    }

    private static boolean isComment(String line) {
        String trimLine = line.trim();
        return trimLine.startsWith("#") || trimLine.isEmpty();
    }

    private static String getParentPath(String path) {
        return path.contains(".") ? path.substring(0, path.lastIndexOf('.')) : "";
    }

    private static void correctIndexes(ConfigurationSection section, ConfigurationSection target) {
        List<Pair<String, Object>> sectionMap = getSectionMap(section);
        List<Pair<String, Object>> correctOrder = new ArrayList<>();

        for (Pair<String, Object> entry : sectionMap) {
            correctOrder.add(new Pair<>(entry.key, target.get(entry.key)));
        }

        clearConfiguration(target);

        for (Pair<String, Object> entry : correctOrder) {
            target.set(entry.key, entry.value);
        }
    }

    private static List<Pair<String, Object>> getSectionMap(ConfigurationSection section) {
        List<Pair<String, Object>> list = new ArrayList<>();
        for (String key : section.getKeys(false)) {
            list.add(new Pair<>(key, section.get(key)));
        }
        return list;
    }

    private static void clearConfiguration(ConfigurationSection section) {
        for (String key : section.getKeys(false)) {
            section.set(key, null);
        }
    }

    private static final class Pair<K, V> {

        private final K key;
        private final V value;

        Pair(K key, V value) {
            this.key = key;
            this.value = value;
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof Pair && key.equals(((Pair<?, ?>) obj).key) && value.equals(((Pair<?, ?>) obj).value);
        }

        @Override
        public int hashCode() {
            return key.hashCode();
        }
    }
}
