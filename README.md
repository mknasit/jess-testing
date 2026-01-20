# Comparative Analysis Framework: Spoon vs JavaParser

## Overview

This framework compares **Spoon** (10.4.2) and **JavaParser** (3.25.5) in resolving partially available Java code. It analyzes how each tool handles type resolution, method invocations, field accesses, and constructors when dependencies may be missing.

**Research Question**: How does Spoon compare to JavaParser in resolving partially available Java code?

---

## Quick Start

### 1. Prerequisites

- **Java JDK 11+**: `java -version`
- **Maven 3.6+**: `mvn -version`

### 2. Build Project

```bash
mvn clean compile
```

### 3. Setup Test Projects

```bash
# Create directories
mkdir -p src/test/resources/projects
mkdir -p src/test/resources/config

# Add your Java projects to: src/test/resources/projects/
# Compile each project (e.g., mvn clean compile package)
```

### 4. Create Configuration

Create `src/test/resources/config/projects.json`:

```json
[
  {
    "name": "my-project",
    "projectDir": "src/test/resources/projects/my-project",
    "sourceRoots": ["src/main/java"],
    "classpathJars": ["target/classes"],
    "limit": -1
  }
]
```

**Configuration Fields:**
- `name`: Unique project identifier
- `projectDir`: Path to project (relative to repo root)
- `sourceRoots`: Array of source directories (relative to projectDir)
- `classpathJars`: Array of JAR/class paths (optional, relative to projectDir)
- `limit`: Max files to process (-1 = unlimited)

### 5. Run Experiment

```bash
mvn exec:java -Dexec.mainClass="org.benchmark.rq1.RQ1BatchRunner"
```

### 6. View Results

Results are in `src/test/resources/results/`:
- `project-name/project-name.summary.json` - Statistics
- `project-name/project-name-spoon.txt` - Spoon diagnostics
- `project-name/project-name-javaparser.txt` - JavaParser diagnostics
- `project-name/project-name-compare.txt` - Side-by-side comparison
- `_combined/summary.json` - Combined summary

---

## Detailed Setup

### Step 1: Verify Prerequisites

```bash
java -version   # Should show 11 or higher
mvn -version    # Should show 3.6 or higher
```

### Step 2: Build the Framework

```bash
cd /path/to/JessTesting
mvn clean compile
```

**Expected**: `BUILD SUCCESS`

### Step 3: Prepare Test Projects

1. **Add projects** to `src/test/resources/projects/`
   - Can be any Java project (Maven, Gradle, or standard structure)
   - Must have source code in standard directories

2. **Compile projects** to generate classpath:
   ```bash
   cd src/test/resources/projects/your-project
   mvn clean compile package  # For Maven projects
   ```

3. **Verify compilation**:
   ```bash
   ls target/classes  # or target/*.jar
   ```

### Step 4: Create Configuration File

Create `src/test/resources/config/projects.json`:

**Example 1: Simple Maven Project**
```json
[
  {
    "name": "commons-io",
    "projectDir": "src/test/resources/projects/commons-io",
    "sourceRoots": ["src/main/java"],
    "classpathJars": ["target/classes"],
    "limit": -1
  }
]
```

**Example 2: Multiple Projects**
```json
[
  {
    "name": "project1",
    "projectDir": "src/test/resources/projects/project1",
    "sourceRoots": ["src/main/java"],
    "classpathJars": ["target/classes"],
    "limit": -1
  },
  {
    "name": "project2",
    "projectDir": "src/test/resources/projects/project2",
    "sourceRoots": ["src/main/java"],
    "classpathJars": ["target/project2.jar"],
    "limit": -1
  }
]
```

**Example 3: Multi-module Project**
```json
[
  {
    "name": "multi-module",
    "projectDir": "src/test/resources/projects/multi-module",
    "sourceRoots": [
      "module1/src/main/java",
      "module2/src/main/java"
    ],
    "classpathJars": [
      "module1/target/classes",
      "module2/target/classes"
    ],
    "limit": -1
  }
]
```

**Note**: See `src/project_configs.json` for a sample template (DO NOT commit your actual config there).

### Step 5: Run the Experiment

```bash
mvn exec:java -Dexec.mainClass="org.benchmark.rq1.RQ1BatchRunner"
```

**What happens:**
- Reads `src/test/resources/config/projects.json`
- For each project: analyzes with Spoon and JavaParser
- Generates comparison statistics
- Saves results to `src/test/resources/results/`

**Time**: 2-60 minutes depending on project size

**Expected output:**
```
[RQ1] Running project: project1
current project:::project1
[RQ1] Running project: project2
...
[RQ1] Done. Combined summary: results/_combined/summary.json
```

### Step 6: Understand Results

**Summary JSON** (`project-name.summary.json`):
```json
{
  "project": "my-project",
  "totals": {
    "METHOD_INVOCATION": 1500,
    "CONSTRUCTOR": 300,
    "FIELD_ACCESS": 200,
    "TYPE_REFERENCE": 500
  },
  "spoon": {
    "METHOD_INVOCATION": {
      "resolved": 1200,
      "unresolved": 300
    }
  },
  "javaparser": {
    "METHOD_INVOCATION": {
      "resolved": 1100,
      "unresolved": 400
    }
  },
  "agreement": {
    "METHOD_INVOCATION": {
      "bothResolved": 1000,
      "bothUnresolved": 200,
      "spoonOnly": 200,
      "javaparserOnly": 100
    }
  }
}
```

**Metrics:**
- `totals`: Total occurrences found
- `spoon`/`javaparser`: Resolution counts (resolved vs unresolved)
- `agreement`: Tool comparison:
  - `bothResolved`: Both succeeded
  - `bothUnresolved`: Both failed
  - `spoonOnly`: Only Spoon resolved
  - `javaparserOnly`: Only JavaParser resolved

**Diagnostic files** contain detailed error messages for unresolved occurrences.

---

## Troubleshooting

### Configuration File Not Found
```bash
# Verify file exists
ls src/test/resources/config/projects.json

# Create if missing
mkdir -p src/test/resources/config
# Then create projects.json
```

### Project Directory Not Found
- Check `projectDir` path in config matches actual directory
- Use relative paths (relative to repository root)
- Use forward slashes `/` even on Windows

### No Source Files Found
- Verify `sourceRoots` match actual directory structure
- Check: `find src/test/resources/projects/your-project -name "*.java"`

### Classpath JAR Not Found
- Compile the project first: `mvn clean compile package`
- Use `target/classes` instead of JAR if needed
- Can omit `classpathJars` or use empty array `[]`

### Out of Memory
```bash
mvn exec:java -Dexec.mainClass="org.benchmark.rq1.RQ1BatchRunner" \
  -Dexec.jvmArgs="-Xmx4g"
```

### Maven Dependencies Not Downloading
```bash
# Test Maven access
mvn dependency:resolve

# Clear cache if needed
rm -rf ~/.m2/repository
mvn clean compile
```

---

## Advanced Options

### Limit Analysis Scope
```json
{
  "name": "large-project",
  "limit": 100
}
```

### Filter by Package
```json
{
  "name": "project",
  "pkg": "com.example.core"
}
```

### Custom Output Directory
```json
{
  "name": "project",
  "workDir": "/custom/path/to/results"
}
```

---

## Code Element Types

The framework analyzes:
1. **METHOD_INVOCATION**: Method calls (`obj.method()`)
2. **CONSTRUCTOR**: Constructor calls (`new MyClass()`)
3. **FIELD_ACCESS**: Field accesses (`obj.field`)
4. **TYPE_REFERENCE**: Type references (declarations, parameters, etc.)

---

## Project Structure

```
JessTesting/
├── pom.xml
├── README.md
├── src/
│   ├── main/java/org/benchmark/
│   │   └── rq1/
│   │       └── RQ1BatchRunner.java  # Main entry point
│   └── project_configs.json        # Sample template (DO NOT commit actual config)
└── src/test/resources/
    ├── config/
    │   └── projects.json            # YOUR configuration (create this)
    ├── projects/                   # YOUR test projects (add here)
    └── results/                    # Results (created automatically)
```

---

## Quick Reference

```bash
# Build
mvn clean compile

# Run experiment
mvn exec:java -Dexec.mainClass="org.benchmark.rq1.RQ1BatchRunner"

# Run tests
mvn test

# View results
ls src/test/resources/results/
```

**Key Files:**
- Entry: `src/main/java/org/benchmark/rq1/RQ1BatchRunner.java`
- Config: `src/test/resources/config/projects.json` (you create)
- Results: `src/test/resources/results/`
- Template: `src/project_configs.json` (sample only)

---

## Reproducibility

Document:
- Java version: `java -version`
- Maven version: `mvn -version`
- Test project versions/commits
- Configuration used

---

*This framework enables systematic, reproducible comparison of Spoon and JavaParser for partial Java code resolution.*
