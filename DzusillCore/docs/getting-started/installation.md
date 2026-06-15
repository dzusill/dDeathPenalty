# Installation

## 1. Clone the repository

DzusillCore lives inside the `IdeaProjects` monorepo. Clone the whole repository and navigate into the framework subfolder:

```bash
git clone https://github.com/kavicka/IdeaProjects.git
cd IdeaProjects/DzusillCore
```

## 2. Build the JAR

```bash
mvn package
```

Maven will download all dependencies on the first run. Subsequent builds are fast. The output JAR is:

```
target/DzusillCore-1.0.0.jar
```

This is a **fat/shaded JAR**: HikariCP is relocated to `me.dzusill.core.lib.hikari` and both the MySQL Connector/J and PostgreSQL JDBC driver are bundled inside so no external driver installation is required.

## 3. Drop into your server

Copy `DzusillCore-1.0.0.jar` into your Paper server's `plugins/` folder and restart.

```bash
cp target/DzusillCore-1.0.0.jar /path/to/server/plugins/
```

## 4. Run the tests (optional)

The project ships with a JUnit 5 + MockBukkit + H2 test suite. Run it with:

```bash
mvn test
```

All 27 tests should pass. See [Testing](../testing.md) for details.

---

## GitBook.com sync note

The GitHub remote is the `IdeaProjects` monorepo and `DzusillCore` is a subfolder (not a top-level repo). When connecting GitBook.com to this repository, set the **root directory** of the book to `DzusillCore/` in the GitBook integration settings so GitBook reads `.gitbook.yaml` from the correct path.
