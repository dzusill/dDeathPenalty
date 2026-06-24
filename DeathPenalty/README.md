# dDeathPenalty

Punishment-style death penalty plugin for Paper 1.21+, built on [DzusillCore](https://github.com/dzusill/DzusillCore).  
Players always lose something when they die — money, XP, items, health, or any combination.

## Requirements

| Dependency | Type |
|---|---|
| Paper 1.21+ | Required |
| [DzusillCore 1.1.0](https://github.com/dzusill/DzusillCore) | Required |
| Java 21+ | Required |
| [Vault](https://www.spigotmc.org/resources/vault.34315/) + economy plugin | Optional (money penalties) |
| [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) | Optional (leaderboard placeholders) |
| [WorldGuard 7](https://dev.bukkit.org/projects/worldguard) | Optional (per-region disable) |

## Built on DzusillCore

dDeathPenalty is a real-world example of a plugin built on [DzusillCore](https://github.com/dzusill/DzusillCore) — a free, open-source Paper plugin framework providing commands, GUIs, async database, messaging, and a module lifecycle.

To use DzusillCore in your own plugin, add JitPack and the dependency to your `pom.xml`:

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependencies>
    <!-- DzusillCore framework — shade this into your plugin JAR -->
    <dependency>
        <groupId>me.dzusill</groupId>
        <artifactId>DzusillCore</artifactId>
        <version>1.1.0</version>
        <scope>compile</scope>
    </dependency>
</dependencies>
```

Then configure the Maven Shade Plugin to bundle it and exclude DzusillCore's own resource files so they don't overwrite yours:

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-shade-plugin</artifactId>
    <version>3.5.3</version>
    <executions>
        <execution>
            <phase>package</phase>
            <goals><goal>shade</goal></goals>
            <configuration>
                <createDependencyReducedPom>false</createDependencyReducedPom>
                <filters>
                    <!-- exclude DzusillCore's own resource files -->
                    <filter>
                        <artifact>me.dzusill:DzusillCore</artifact>
                        <excludes>
                            <exclude>plugin.yml</exclude>
                            <exclude>config.yml</exclude>
                            <exclude>messages.yml</exclude>
                            <exclude>database.yml</exclude>
                            <exclude>menus.yml</exclude>
                            <exclude>*.sql</exclude>
                        </excludes>
                    </filter>
                    <filter>
                        <artifact>*:*</artifact>
                        <excludes>
                            <exclude>META-INF/*.SF</exclude>
                            <exclude>META-INF/*.DSA</exclude>
                            <exclude>META-INF/*.RSA</exclude>
                            <exclude>module-info.class</exclude>
                        </excludes>
                    </filter>
                </filters>
            </configuration>
        </execution>
    </executions>
</plugin>
```

Add `depend: [DzusillCore]` to your `plugin.yml`, then extend `CorePlugin`:

```java
public class MyPlugin extends CorePlugin {
    @Override
    protected CoreModule[] modules() {
        return new CoreModule[]{
            new FoundationModule(this),
            new CommandModule(this)
        };
    }
}
```

Full framework documentation: [github.com/dzusill/DzusillCore](https://github.com/dzusill/DzusillCore)

## Installation

```bash
# Build
mvn package

# Deploy
cp target/dDeathPenalty-1.1.0.jar /path/to/server/plugins/
```

Drop `dDeathPenalty-1.1.0.jar` (and optionally Vault, PlaceholderAPI, WorldGuard) into `plugins/`, start the server, then edit `plugins/dDeathPenalty/config.yml`.

## Configuration

`config.yml` ships with sensible defaults. Every key in `default:` can be overridden per world (`worlds.<name>:`) or per permission group (`groups.<name>:`) — only list the keys you want to change; the rest inherit from `default`.

**Profile resolution order (most specific wins):**
```
default  →  worlds.<world>  →  groups.<deathpenalty.group.X the player has>
```

### Money

```yaml
default:
  money:
    enabled: true
    mode: PERCENT       # PERCENT (% of balance) or FIXED (flat amount)
    amount: 10.0
    min: 0.0            # floor — player always loses at least this
    max: -1.0           # cap — -1 disables
    pvp-multiplier: 1.0 # multiplier when killed by another player
```

### XP

```yaml
  exp:
    enabled: true
    keep: false         # true = keep all levels
    lose-levels: -1     # -1 = vanilla drop; 0 = wipe; N = remove N levels
```

### Items

```yaml
  items:
    mode: VANILLA       # VANILLA | KEEP | CLEAR | RANDOM_DROP | RANDOM_DELETE
    random-count: 1     # stacks affected by RANDOM_* modes
```

### Respawn penalties

```yaml
  respawn:
    set-health: -1.0    # half-hearts (max 20), -1 = untouched
    set-food: -1        # 0–20, -1 = untouched
    potion-effects:
      - "SLOWNESS:200:0"  # EFFECT:durationTicks:amplifier
```

### Monster spawning

```yaml
  monster:
    enabled: false
    type: ZOMBIE
    count: 1
    equip-victim-gear: false  # copy victim's armor + held item to the mob
```

### Commands on death

```yaml
  commands:
    - "say %player% died in %world% and lost %money_lost%"
```

Placeholders: `%player%`, `%world%`, `%money_lost%`

### Per-world and per-group example

```yaml
worlds:
  world_nether:
    money:
      amount: 25.0      # 25% in the Nether instead of default 10%

groups:
  vip:                  # requires permission deathpenalty.group.vip
    money:
      amount: 5.0       # VIPs lose only 5%
```

### WorldGuard region flag

Set `death-penalty deny` on a region to disable all penalties inside it.

## Commands

| Command | Permission | Description |
|---|---|---|
| `/deathpenalty reload` | `deathpenalty.reload` | Reload config + messages |
| `/deathpenalty check [player]` | `deathpenalty.check` | Show death stats |
| `/dp` | — | Alias for `/deathpenalty` |

## Permissions

| Permission | Default | Description |
|---|---|---|
| `deathpenalty.admin` | op | Meta — grants reload + check |
| `deathpenalty.reload` | op | Reload config |
| `deathpenalty.check` | op | View death stats |
| `deathpenalty.exempt` | false | Skip penalty, keep inventory; per-world: `.exempt.<world>` |
| `deathpenalty.ignore` | false | Plugin disabled entirely; per-world: `.ignore.<world>` |
| `deathpenalty.group.<name>` | false | Assign player to config group `<name>` |

## PlaceholderAPI

Registers automatically when PlaceholderAPI is installed. Identifier: `dp`.

| Placeholder | Description |
|---|---|
| `%dp_total_death%` | Player's death count |
| `%dp_money_lost_player%` | Player's total money lost |
| `%dp_total_money_lost_<world>%` | Server-wide money lost in a world |
| `%dp_top_death_<rank>%` | Name of rank-N player by deaths |
| `%dp_top_death_amount_<rank>%` | Death count at rank N |
| `%dp_top_money_lost_<rank>%` | Name of rank-N player by money lost |
| `%dp_top_money_lost_amount_<rank>%` | Money lost at rank N |

## Stats

Stored in `plugins/dDeathPenalty/stats.yml`, flushed asynchronously every `settings.stats-save-interval-seconds` seconds (default 300). Data survives reloads and restarts.

## Building & Testing

```bash
mvn test      # unit tests — money arithmetic, profile resolution, stats persistence
mvn package   # produces target/dDeathPenalty-1.1.0.jar
```

Tests use MockBukkit 3.133.2 + JUnit 5 + Mockito 5. No live server needed.

## License

[Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)
