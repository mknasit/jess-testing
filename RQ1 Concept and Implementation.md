# Comparative Analysis of Spoon and JavaParser for Partial Java Code Resolution

## Table of Contents
1. [Project Overview](#project-overview)
2. [Research Question and Motivation](#research-question-and-motivation)
3. [Context and Background](#context-and-background)
4. [Project Architecture](#project-architecture)
5. [Implementation Details](#implementation-details)
6. [Comparison Methodology](#comparison-methodology)
7. [Type Resolution Mechanisms](#type-resolution-mechanisms)
8. [Method Invocation Handling](#method-invocation-handling)
9. [Handling Incomplete Dependencies](#handling-incomplete-dependencies)
10. [Error Handling and Diagnostics](#error-handling-and-diagnostics)
11. [Evaluation Metrics](#evaluation-metrics)

---

## Project Overview

This project implements a systematic comparative evaluation framework to assess and compare the capabilities of **Spoon** (version 10.4.2) and **JavaParser** (version 3.25.5) in resolving partially available Java code. The framework analyzes how these two prominent Java code analysis tools handle type resolution, method invocation resolution, field access resolution, constructor resolution, and type reference resolution when working with incomplete codebases where dependencies may be missing or partially available.

The project is designed as a benchmarking infrastructure that processes multiple real-world Java projects, systematically extracts occurrences of various code elements (method invocations, constructor calls, field accesses, type references), and evaluates the resolution success rates and diagnostic quality of both tools under identical conditions.

---

## Research Question and Motivation

### Research Question (RQ1)

**How does Spoon compare to JavaParser in resolving partially available Java code?**

This research question seeks to:

1. **Conduct systematic evaluations** clearly comparing Spoon and JavaParser, assessing their capabilities in:
   - Type resolution
   - Method invocation handling
   - Resolving incomplete dependencies in partial codebases

2. **Provide quantitative measurements**, clearly documenting:
   - Type resolution accuracy
   - Success rates in method invocation handling
   - Resolution rates for different code element types

3. **Offer qualitative insights**, clearly identifying:
   - Limitations encountered with existing parsing approaches
   - Improvements in diagnostic clarity, precision, and robustness provided by each tool

### Motivation

In real-world software development scenarios, code analysis tools often need to work with **partial codebases** where:

- **Dependencies are incomplete**: External libraries or dependencies may not be fully available in the classpath
- **Source code is fragmented**: Only portions of a project's source code may be available for analysis
- **Compilation context is missing**: The full compilation context (all dependencies, libraries, generated code) may not be accessible

Traditional Java parsers and analyzers are typically designed to work with complete, compilable code. However, in scenarios such as:
- **Code slicing and extraction**: When extracting specific code portions for analysis
- **Incremental analysis**: When analyzing code changes incrementally
- **Legacy code migration**: When working with incomplete legacy codebases
- **Static analysis tools**: When building tools that need to analyze code without full compilation context
- **Code review automation**: When analyzing code snippets or patches

The ability to gracefully handle partial code becomes crucial. This project evaluates which tool (Spoon or JavaParser) provides better capabilities for such scenarios, with a focus on:

1. **Robustness**: How well each tool handles missing dependencies without crashing
2. **Diagnostic quality**: How informative are the error messages when resolution fails
3. **Resolution accuracy**: How successfully each tool can resolve code elements even with incomplete information
4. **Precision**: How accurately each tool identifies what can and cannot be resolved

---

## Context and Background

### Partial Code Analysis Challenge

When analyzing Java code, tools typically need to:

1. **Parse the source code**: Convert text into an Abstract Syntax Tree (AST)
2. **Resolve symbols**: Determine what each identifier refers to (types, methods, fields, etc.)
3. **Type checking**: Verify type compatibility and correctness
4. **Build semantic model**: Create a complete understanding of the code's structure and relationships

In a **complete codebase** with all dependencies available, these steps are straightforward. However, in **partial codebases**:

- **Type resolution fails**: References to external types may not be resolvable
- **Method resolution fails**: Method calls to external libraries cannot be resolved
- **Field access fails**: Field accesses to external classes cannot be verified
- **Constructor resolution fails**: Constructor calls to external types cannot be resolved

The challenge is not just to identify failures, but to:
- **Gracefully handle failures** without crashing
- **Provide meaningful diagnostics** about what failed and why
- **Continue analysis** even when some elements cannot be resolved
- **Maximize resolution success** even with incomplete information

### Why Compare Spoon and JavaParser?

**Spoon** and **JavaParser** are two of the most widely-used Java code analysis frameworks, but they have different design philosophies:

- **Spoon**: Designed as a complete program transformation and analysis framework with built-in support for partial code analysis through its `noClasspath` mode
- **JavaParser**: A parser-first framework with a separate symbol resolution layer (Symbol Solver) that can be configured for various scenarios

Both tools claim to support partial code analysis, but their approaches, capabilities, and limitations differ significantly. This project provides an empirical comparison to understand these differences.

---

## Project Architecture

### High-Level Architecture

The project is organized into several key components:

```
JessTesting/
├── src/main/java/org/benchmark/
│   ├── SpoonProcessor.java          # Basic Spoon processor (legacy)
│   ├── JavaParserProcessor.java     # Basic JavaParser processor (legacy)
│   └── BenchmarkRunner.java         # Basic benchmark runner (legacy)
│
├── src/main/java/org/benchmark/rq1/  # RQ1-specific implementation
│   ├── SpoonAnalyzer.java           # Comprehensive Spoon analyzer
│   ├── JavaParserAnalyzer.java      # Comprehensive JavaParser analyzer
│   ├── ProjectRunner.java           # Project-level comparison runner
│   ├── RQ1BatchRunner.java          # Batch execution entry point
│   ├── ProjectConfig.java           # Project configuration data structure
│   ├── Occurrence.java              # Represents a code element occurrence
│   ├── Kind.java                    # Enum: types of code elements
│   ├── ToolCounts.java              # Resolution statistics per tool
│   ├── Agreement.java               # Agreement/disagreement tracking
│   └── JsonIO.java                  # JSON serialization utilities
│
├── src/test/resources/
│   ├── config/
│   │   └── projects.json            # List of projects to analyze
│   ├── projects/                    # Real-world Java projects
│   │   ├── commons-io/
│   │   ├── guava/
│   │   ├── jackson-core/
│   │   └── ... (18 projects total)
│   └── results/                     # Output directory for results
│       ├── <project-name>/
│       │   ├── <project-name>.summary.json
│       │   ├── <project-name>-spoon.txt
│       │   ├── <project-name>-javaparser.txt
│       │   └── <project-name>-compare.txt
│       └── _combined/
│           └── summary.json
│
└── pom.xml                          # Maven dependencies
```

### Component Responsibilities

1. **Analyzers** (`SpoonAnalyzer`, `JavaParserAnalyzer`):
   - Process entire projects
   - Extract code element occurrences
   - Attempt resolution for each occurrence
   - Collect resolution results and diagnostics

2. **Project Runner** (`ProjectRunner`):
   - Orchestrates analysis of both tools
   - Compares results
   - Computes statistics and agreement metrics
   - Generates output files

3. **Data Structures**:
   - `Occurrence`: Represents a single code element (method call, field access, etc.) with location and resolution status
   - `Kind`: Enumeration of code element types (METHOD_INVOCATION, CONSTRUCTOR_CALL, FIELD_ACCESS, TYPE_REFERENCE)
   - `ToolCounts`: Tracks resolved/unresolved counts per tool per kind
   - `Agreement`: Tracks agreement/disagreement between tools

---

## Implementation Details

### Spoon Implementation (`SpoonAnalyzer`)

#### Configuration and Setup

The Spoon analyzer is configured as follows:

```java
Launcher launcher = new Launcher();
launcher.getEnvironment().setComplianceLevel(11);
launcher.getEnvironment().setAutoImports(true);
launcher.getEnvironment().setPrettyPrinterCreator(() -> 
    new SniperJavaPrettyPrinter(launcher.getEnvironment()));
```

**Key Configuration Decisions:**

1. **Classpath Handling**:
   - If classpath JARs are provided: `setNoClasspath(false)` and configure source classpath
   - If no classpath JARs: `setNoClasspath(true)` - enables Spoon's partial code analysis mode
   - The classpath is set as a colon-separated (Unix) or semicolon-separated (Windows) string

2. **Input Resources**:
   - Multiple source roots can be specified
   - Each source root is added as an input resource: `launcher.addInputResource(rootPath.toString())`

3. **Model Building**:
   - `launcher.buildModel()` constructs the complete Spoon model (CtModel)
   - This model contains all parsed types, methods, fields, and their relationships

#### Code Element Extraction

Spoon uses a **visitor pattern** with type filters to extract code elements:

1. **Method Invocations**:
   ```java
   for (CtInvocation<?> inv : type.getElements(new TypeFilter<>(CtInvocation.class))) {
       addMethodOccurrence(inv, rel, result, log);
   }
   ```

2. **Constructor Calls**:
   ```java
   for (CtConstructorCall<?> cc : type.getElements(new TypeFilter<>(CtConstructorCall.class))) {
       addCtorOccurrence(cc, rel, result, log);
   }
   ```

3. **Field Accesses**:
   ```java
   for (CtFieldAccess<?> fa : type.getElements(new TypeFilter<>(CtFieldAccess.class))) {
       addFieldOccurrence(fa, rel, result, log);
   }
   ```

4. **Type References**:
   ```java
   for (CtTypeReference<?> tr : type.getElements(new TypeFilter<>(CtTypeReference.class))) {
       addTypeOccurrence(tr, rel, result, log);
   }
   ```

#### Resolution Logic

**Method Resolution (`resolveMethod`):**

1. **Get Executable Reference**: `CtExecutableReference<?> ref = inv.getExecutable()`
2. **Check Declaring Type**: Verify that `ref.getDeclaringType()` is not null
3. **Attempt Executable Declaration Resolution**: 
   - Wrapped in `spoonGuard` to catch StackOverflowError and other errors
   - `ref.getExecutableDeclaration()` - this is the primary resolution point
4. **Fallback to Type Declaration**:
   - If executable declaration fails, try `decl.getTypeDeclaration()`
   - If type is found, manually check for method existence by name and arity
   - This provides a partial resolution when full resolution fails

**Constructor Resolution (`resolveCtor`):**

Similar to method resolution, but:
- Checks for constructors specifically in `CtClass` and `CtEnum` types
- Interfaces and annotations have no constructors (returns false)
- Uses `getConstructors()` and matches by parameter arity

**Field Resolution (`resolveField`):**

- Directly calls `ref.getFieldDeclaration()` wrapped in `spoonGuard`
- Returns true if field declaration is found, false otherwise

**Type Resolution (`resolveType`):**

- Calls `tref.getTypeDeclaration()` wrapped in `spoonGuard`
- Returns true if type declaration is found in the model or classpath

#### Error Handling: The `spoonGuard` Pattern

Spoon's resolution methods can throw various exceptions, particularly:
- **StackOverflowError**: Often occurs with recursive generics or circular type dependencies
- **Error**: Other VM-level errors from Spoon's internal resolution
- **RuntimeException**: Various runtime exceptions from resolution failures

The `spoonGuard` method wraps all resolution attempts:

```java
private static <T> T spoonGuard(String kind, CtElement where, Supplier<T> op, StringBuilder log) {
    try {
        return op.get();
    } catch (StackOverflowError e) {
        log.append(kind).append(' ').append(where.toString())
           .append(" :: StackOverflowError during Spoon resolution (likely recursive generics).\n");
        return null;
    } catch (Error e) {
        log.append(kind).append(' ').append(where.toString())
           .append(" :: ").append(e.getClass().getSimpleName())
           .append(": ").append(String.valueOf(e.getMessage())).append('\n');
        return null;
    } catch (RuntimeException e) {
        log.append(kind).append(' ').append(where.toString())
           .append(" :: ").append(e.getClass().getSimpleName())
           .append(": ").append(String.valueOf(e.getMessage())).append('\n');
        return null;
    }
}
```

This ensures that:
- Analysis continues even when resolution fails
- Detailed diagnostics are captured
- StackOverflowErrors are handled gracefully (common in complex generic scenarios)

#### Diagnostic Generation

For each unresolved element, Spoon generates diagnostic messages:

- **Method resolution failures**:
  - `"decl-type-missing"`: No declaring type at call site
  - `"not-found"`: Method not found in declaring type (with qualified name, method name, arity)
  - `"decl-type-unavailable"`: Declaring type not in model/classpath
  - Exception messages for unexpected errors

- **Constructor resolution failures**:
  - Similar patterns to method resolution
  - Includes arity information

- **Field and type resolution failures**:
  - Exception-based diagnostics
  - StackOverflowError specifically called out for recursive generics

### JavaParser Implementation (`JavaParserAnalyzer`)

#### Configuration and Setup

The JavaParser analyzer uses a different architecture:

```java
CombinedTypeSolver solver = new CombinedTypeSolver(new ReflectionTypeSolver(false));
for (String r : sourceRoots) {
    Path root = projectDir.resolve(r);
    if (Files.isDirectory(root)) solver.add(new JavaParserTypeSolver(root));
}
if (classpathJars != null) {
    for (Path jar : classpathJars) {
        if (Files.isRegularFile(jar)) solver.add(new JarTypeSolver(jar.toString()));
    }
}

ParserConfiguration cfg = new ParserConfiguration()
    .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_11)
    .setSymbolResolver(new JavaSymbolSolver(solver));
JavaParser jp = new JavaParser(cfg);
```

**Key Configuration Decisions:**

1. **Type Solver Architecture**:
   - `CombinedTypeSolver`: Combines multiple type solvers
   - `ReflectionTypeSolver(false)`: Provides access to JDK types (primitive types, Object, String, etc.)
   - `JavaParserTypeSolver`: Resolves types from source code in specified directories
   - `JarTypeSolver`: Resolves types from JAR files in classpath

2. **File-by-File Processing**:
   - Unlike Spoon which builds a complete model, JavaParser processes files individually
   - Walks source directories to find all `.java` files
   - Filters out `module-info.java` and generated code

3. **Symbol Resolution**:
   - `JavaSymbolSolver` is attached to the parser configuration
   - Resolution happens on-demand when `resolve()` is called on AST nodes

#### Code Element Extraction

JavaParser uses AST traversal with `findAll()`:

1. **Method Invocations**:
   ```java
   for (MethodCallExpr m : cu.findAll(MethodCallExpr.class)) {
       boolean ok = resolveMethod(m, log);
       result.occurrences.add(new Occurrence(METHOD_INVOCATION, rel, line(m), col(m), ok, ...));
   }
   ```

2. **Constructor Calls**:
   ```java
   for (ObjectCreationExpr c : cu.findAll(ObjectCreationExpr.class)) {
       boolean ok = resolveCtor(c, log);
       result.occurrences.add(new Occurrence(CONSTRUCTOR_CALL, rel, line(c), col(c), ok, ...));
   }
   ```

3. **Field Accesses**:
   ```java
   for (FieldAccessExpr fa : cu.findAll(FieldAccessExpr.class)) {
       boolean ok = resolveFieldAccess(fa, log);
       result.occurrences.add(new Occurrence(FIELD_ACCESS, rel, line(fa), col(fa), ok, ...));
   }
   ```

4. **Static Field Accesses** (as `NameExpr`):
   ```java
   for (NameExpr ne : cu.findAll(NameExpr.class)) {
       Boolean ok = resolveNameAsField(ne, log);
       if (ok != null) { // null means ignore (not a field)
           result.occurrences.add(new Occurrence(FIELD_ACCESS, rel, line(ne), col(ne), ok, ...));
       }
   }
   ```

5. **Type References**:
   ```java
   for (ClassOrInterfaceType t : cu.findAll(ClassOrInterfaceType.class)) {
       boolean ok = resolveType(t, log);
       result.occurrences.add(new Occurrence(TYPE_REFERENCE, rel, line(t), col(t), ok, ...));
   }
   ```

#### Resolution Logic

**Method Resolution (`resolveMethod`):**

```java
try {
    ResolvedMethodDeclaration r = m.resolve();
    return r != null;
} catch (StackOverflowError e) {
    // Log and return false
} catch (RuntimeException e) {
    // Log exception and return false
} catch (Error e) {
    // Log error and return false
}
```

JavaParser's resolution is **simpler** than Spoon's:
- Direct call to `m.resolve()` which internally uses the configured `SymbolResolver`
- No fallback mechanisms - either resolves or throws an exception
- The SymbolResolver uses the CombinedTypeSolver to search through all configured solvers

**Constructor Resolution (`resolveCtor`):**

```java
try {
    ResolvedConstructorDeclaration r = c.resolve();
    return r != null;
} catch (...) {
    // Error handling
}
```

Similar pattern to method resolution.

**Field Access Resolution (`resolveFieldAccess`):**

```java
try {
    ResolvedValueDeclaration r = fa.resolve();
    return r != null && r.isField();
} catch (...) {
    // Error handling
}
```

Note: JavaParser distinguishes between different kinds of value declarations (fields, variables, parameters). The check `r.isField()` ensures it's actually a field.

**Name Expression as Field (`resolveNameAsField`):**

This handles static field accesses that appear as simple name expressions (e.g., `SomeClass.STATIC_FIELD` where `SomeClass` is imported):

```java
try {
    ResolvedValueDeclaration r = ne.resolve();
    if (r.isField()) return true;
    return null; // Not a field → ignore
} catch (...) {
    // Error handling
}
```

Returns `null` to indicate "not applicable" (not a field), `true` if resolved as field, `false` if resolution failed for a field.

**Type Resolution (`resolveType`):**

```java
try {
    return t.resolve() != null;
} catch (...) {
    // Error handling
}
```

For `ClassOrInterfaceType`, calls `resolve()` which returns a `ResolvedType`.

#### Error Handling

JavaParser's error handling is similar to Spoon's but simpler:

- **StackOverflowError**: Specifically caught and logged with message about recursive generics
- **RuntimeException**: Catches `UnsolvedSymbolException`, `AmbiguousMethodCallException`, and other resolution exceptions
- **Error**: Catches other VM-level errors

All errors are logged with:
- Element kind (METHOD, CTOR, FIELD, TYPE)
- Element string representation
- Exception class name
- Exception message (truncated to 500 characters)

#### Diagnostic Generation

JavaParser's diagnostics are exception-based:
- The exception class name (e.g., `UnsolvedSymbolException`) provides the category
- The exception message provides details
- Messages are truncated to 500 characters to avoid extremely long classpath strings

---

## Comparison Methodology

### Occurrence Identification and Matching

The comparison framework uses a **location-based occurrence ID** to match occurrences between tools:

```java
occurrenceId = file + ":" + line + ":" + column + ":" + kind.name()
```

For example: `"src/main/java/Example.java:42:15:METHOD_INVOCATION"`

This allows:
- **Exact matching** of the same code element across both tools
- **Union-based analysis**: If one tool finds an occurrence the other doesn't, it's still included
- **Position-based tracking**: Even if tools parse slightly differently, location-based matching works

### Agreement Analysis

The `Agreement` class tracks four categories for each `Kind`:

1. **bothResolved**: Both tools successfully resolved the occurrence
2. **bothUnresolved**: Both tools failed to resolve the occurrence
3. **spoonOnly**: Only Spoon resolved it (JavaParser failed)
4. **javaparserOnly**: Only JavaParser resolved it (Spoon failed)

This provides:
- **Quantitative comparison**: How often do tools agree/disagree?
- **Tool-specific strengths**: Which tool resolves more occurrences?
- **Consensus identification**: Where do both tools agree (both resolved or both unresolved)?

### Output Generation

For each project, the framework generates:

1. **Summary JSON** (`<project-name>.summary.json`):
   ```json
   {
     "project": "commons-io",
     "javaVersion": 11,
     "classpath": false,
     "totals": {
       "METHOD_INVOCATION": 1234,
       "CONSTRUCTOR_CALL": 567,
       "FIELD_ACCESS": 890,
       "TYPE_REFERENCE": 2345
     },
     "spoon": {
       "METHOD_INVOCATION": {"resolved": 1000, "unresolved": 234},
       ...
     },
     "javaparser": {
       "METHOD_INVOCATION": {"resolved": 950, "unresolved": 284},
       ...
     },
     "agreement": {
       "METHOD_INVOCATION": {
         "bothResolved": 900,
         "bothUnresolved": 150,
         "spoonOnly": 100,
         "javaparserOnly": 50
       },
       ...
     }
   }
   ```

2. **Tool-specific diagnostic logs**:
   - `<project-name>-spoon.txt`: All unresolved diagnostics from Spoon
   - `<project-name>-javaparser.txt`: All unresolved diagnostics from JavaParser

3. **Comparison log** (`<project-name>-compare.txt`):
   - **Only includes occurrences where BOTH tools failed**
   - Side-by-side comparison of diagnostic messages
   - Format:
     ```
     src/main/java/Example.java:42:15
       Spoon     : UNRESOLVED  — METHOD Example.method() :: decl-type-unavailable java.util.List (not in model/classpath)
       JavaParser: UNRESOLVED  — METHOD Example.method() :: UnsolvedSymbolException: Cannot resolve symbol 'method'
     ```

4. **Combined summary** (`_combined/summary.json`):
   - Aggregates results from all projects
   - Provides project-level comparison

---

## Type Resolution Mechanisms

### Spoon's Type Resolution

Spoon's type resolution operates at multiple levels:

1. **Model-Based Resolution**:
   - Types defined in the parsed source code are available in the `CtModel`
   - `CtTypeReference.getTypeDeclaration()` searches the model first

2. **Classpath-Based Resolution**:
   - When `noClasspath=false`, Spoon uses the configured classpath
   - Can resolve types from JAR files and compiled classes
   - Uses Java's class loading mechanism

3. **Partial Resolution**:
   - Even when a type cannot be fully resolved, Spoon maintains `CtTypeReference` objects
   - These references contain the qualified name (if available from imports or usage)
   - The `getTypeDeclaration()` call may return `null`, but the reference itself is preserved

4. **Fallback Mechanisms**:
   - For method resolution, if executable declaration fails, Spoon falls back to checking if the declaring type exists
   - If the type exists, it manually searches for methods by name and arity
   - This provides "partial resolution" - we know the type exists and a method with that signature might exist

### JavaParser's Type Resolution

JavaParser's type resolution uses a **solver-based architecture**:

1. **Type Solver Chain**:
   - `CombinedTypeSolver` tries multiple solvers in sequence:
     - `ReflectionTypeSolver`: JDK types (Object, String, primitives, etc.)
     - `JavaParserTypeSolver`: Types from source code in specified directories
     - `JarTypeSolver`: Types from JAR files

2. **On-Demand Resolution**:
   - Resolution happens when `resolve()` is called on a type node
   - Each solver is queried in order until one succeeds
   - If all solvers fail, an `UnsolvedSymbolException` is thrown

3. **No Partial Resolution**:
   - JavaParser either resolves a type completely or throws an exception
   - There's no intermediate "type exists but details unknown" state
   - This is a binary outcome: resolved or unresolved

### Comparison: Type Resolution

**Spoon Advantages:**
- **Graceful degradation**: Can work with partial type information
- **Model integration**: Types in the model are immediately available
- **Fallback mechanisms**: Can provide partial answers when full resolution fails

**JavaParser Advantages:**
- **Explicit solver chain**: Clear separation of resolution sources
- **Consistent behavior**: Binary resolution (succeeds or fails) is predictable
- **Extensible**: Easy to add custom type solvers

**Key Differences:**
- Spoon maintains references even when types are unresolved (qualified names preserved)
- JavaParser throws exceptions immediately when resolution fails
- Spoon's `noClasspath` mode is specifically designed for partial code
- JavaParser requires explicit configuration of what's available (solvers)

---

## Method Invocation Handling

### Spoon's Method Invocation Resolution

Spoon's method resolution follows a **multi-step approach**:

1. **Get Executable Reference**:
   ```java
   CtExecutableReference<?> ref = inv.getExecutable();
   ```
   - This reference contains the method name, parameter types (if known), and declaring type (if known)

2. **Check Declaring Type**:
   ```java
   CtTypeReference<?> decl = ref.getDeclaringType();
   if (decl == null) {
       // Cannot resolve - no declaring type
       return false;
   }
   ```
   - If the declaring type is unknown, resolution immediately fails
   - This happens when the receiver expression's type cannot be determined

3. **Primary Resolution Attempt**:
   ```java
   var execDecl = spoonGuard("METHOD", inv, ref::getExecutableDeclaration, log);
   if (execDecl != null) return true;
   ```
   - Attempts to get the full executable declaration
   - This is the "complete" resolution - includes method body, annotations, etc.
   - Wrapped in `spoonGuard` to handle errors gracefully

4. **Fallback Resolution**:
   ```java
   CtType<?> declType = spoonGuard("TYPE", decl, decl::getTypeDeclaration, log);
   if (declType != null) {
       int arity = ref.getParameters().size();
       boolean ok = declType.getMethodsByName(ref.getSimpleName()).stream()
           .anyMatch(m -> m.getParameters().size() == arity);
       return ok;
   }
   ```
   - If executable declaration fails, tries to get the type declaration
   - If type is found, manually searches for methods by name and parameter count
   - This is "partial resolution" - we know a method with that signature exists, but don't have full details

**Key Characteristics:**
- **Two-tier resolution**: Full resolution (executable declaration) and partial resolution (type + method search)
- **Graceful degradation**: Falls back to partial resolution when full resolution fails
- **Arity-based matching**: Uses parameter count for method matching (not full type matching)

### JavaParser's Method Invocation Resolution

JavaParser's method resolution is **simpler but more rigid**:

1. **Direct Resolution Call**:
   ```java
   ResolvedMethodDeclaration r = m.resolve();
   ```
   - Single call that either succeeds or throws an exception
   - Internally uses the configured `SymbolResolver` and `TypeSolver`

2. **Symbol Solver Process**:
   - Determines the type of the receiver expression
   - Searches for the method in that type (including inheritance hierarchy)
   - Handles method overloading by matching parameter types
   - Resolves generic type parameters if applicable

3. **Exception-Based Failure**:
   - `UnsolvedSymbolException`: Method or type not found
   - `AmbiguousMethodCallException`: Multiple methods match (ambiguous)
   - `StackOverflowError`: Recursive generics or circular dependencies

**Key Characteristics:**
- **Single-step resolution**: One call, succeeds or fails
- **Type-aware matching**: Uses full type information (not just arity)
- **No fallback**: Either resolves completely or throws exception
- **Exception-based**: Failure is communicated via exceptions

### Comparison: Method Invocation Handling

**Resolution Depth:**

- **Spoon**: Can provide partial resolution (knows method exists but lacks full details)
- **JavaParser**: Binary outcome (fully resolved or exception)

**Error Handling:**

- **Spoon**: Errors are caught and logged, analysis continues
- **JavaParser**: Exceptions must be caught, but analysis can continue

**Method Matching:**

- **Spoon**: Uses arity (parameter count) for fallback matching
- **JavaParser**: Uses full type matching (more precise but stricter)

**Diagnostic Quality:**

- **Spoon**: Provides detailed diagnostics about why resolution failed (decl-type-missing, not-found, decl-type-unavailable)
- **JavaParser**: Provides exception-based diagnostics (UnsolvedSymbolException with message)

**Robustness:**

- **Spoon**: More robust to missing dependencies (can work with partial information)
- **JavaParser**: Requires more complete information but provides more precise resolution when information is available

---

## Handling Incomplete Dependencies

### Partial Codebase Scenarios

The project is designed to evaluate tools in scenarios with **incomplete dependencies**:

1. **No Classpath JARs**:
   - Projects are analyzed without providing compiled JAR dependencies
   - Tests whether tools can resolve types/methods from source code alone
   - Simulates scenarios where dependencies are not available

2. **Partial Source Code**:
   - Only specific package roots are analyzed (e.g., `org.apache.commons.io` only)
   - Dependencies within the project may be missing
   - Tests whether tools can handle missing internal dependencies

3. **External Dependencies Missing**:
   - Types from external libraries (not in the project) cannot be resolved
   - Tests how tools handle references to completely unknown types

### Spoon's Approach to Incomplete Dependencies

**`noClasspath` Mode:**

When `setNoClasspath(true)`:
- Spoon does not use Java's class loading mechanism
- Types are resolved only from the parsed source code model
- External types (not in source) cannot be resolved via classpath
- However, Spoon still maintains `CtTypeReference` objects with qualified names

**Behavior with Missing Dependencies:**

1. **Type References**:
   - If a type is not in the model and classpath is disabled, `getTypeDeclaration()` returns `null`
   - But the `CtTypeReference` object still exists with the qualified name (from imports or usage)
   - Resolution fails gracefully without crashing

2. **Method Invocations**:
   - If the declaring type cannot be resolved, method resolution fails
   - Diagnostic: `"decl-type-unavailable <qualified-name> (not in model/classpath)"`
   - Analysis continues for other methods

3. **Field Accesses**:
   - Similar to method invocations - if declaring type is missing, resolution fails
   - But the field access AST node is preserved

4. **Constructor Calls**:
   - If the constructed type is missing, constructor resolution fails
   - But the constructor call AST node is preserved

**Key Feature: Graceful Degradation**
- Spoon does not crash when dependencies are missing
- It preserves AST nodes even when resolution fails
- Provides informative diagnostics about what's missing

### JavaParser's Approach to Incomplete Dependencies

**Type Solver Configuration:**

JavaParser's behavior depends on which type solvers are configured:

1. **With Source-Based Solvers Only**:
   - `JavaParserTypeSolver` can resolve types from source code
   - If a type is not in the specified source directories, resolution fails
   - `UnsolvedSymbolException` is thrown

2. **Without JAR Solvers**:
   - If `JarTypeSolver` is not added, types from external libraries cannot be resolved
   - Resolution fails with `UnsolvedSymbolException`

3. **ReflectionTypeSolver**:
   - Always included - provides JDK types (Object, String, etc.)
   - This ensures basic Java types are always available

**Behavior with Missing Dependencies:**

1. **Type References**:
   - If no solver can resolve the type, `t.resolve()` throws `UnsolvedSymbolException`
   - The exception is caught and logged
   - Analysis continues for other types

2. **Method Invocations**:
   - If the receiver type cannot be resolved, method resolution fails
   - Exception: `UnsolvedSymbolException: Cannot resolve symbol 'methodName'`
   - Analysis continues

3. **Field Accesses**:
   - Similar pattern - if type is missing, resolution fails with exception
   - Exception is caught and logged

4. **Constructor Calls**:
   - If the constructed type is missing, `c.resolve()` throws exception
   - Exception is caught and logged

**Key Feature: Exception-Based Failure**
- JavaParser throws exceptions when dependencies are missing
- Exceptions are caught and converted to "unresolved" status
- Analysis continues, but failure is explicit (exception-based)

### Comparison: Handling Incomplete Dependencies

**Robustness:**

- **Spoon**: More robust - designed for `noClasspath` scenarios, handles missing dependencies gracefully
- **JavaParser**: Less robust - requires explicit solver configuration, fails when solvers cannot resolve

**Diagnostic Clarity:**

- **Spoon**: Provides specific diagnostic categories (decl-type-missing, decl-type-unavailable, not-found)
- **JavaParser**: Provides exception-based diagnostics (UnsolvedSymbolException with message)

**Partial Information Handling:**

- **Spoon**: Can work with partial information (qualified names preserved even when types are unresolved)
- **JavaParser**: Binary outcome - either resolves or fails, no partial state

**Configuration Complexity:**

- **Spoon**: Simple - just set `noClasspath=true/false`
- **JavaParser**: More complex - must configure appropriate type solvers for each scenario

**Error Recovery:**

- **Spoon**: Errors are caught internally, analysis continues seamlessly
- **JavaParser**: Exceptions must be explicitly caught, but analysis can continue after catching

---

## Error Handling and Diagnostics

### Error Categories

Both tools encounter similar error scenarios, but handle them differently:

1. **StackOverflowError**:
   - **Cause**: Recursive generics, circular type dependencies, deep inheritance hierarchies
   - **Spoon**: Caught in `spoonGuard`, logged as "StackOverflowError during Spoon resolution (likely recursive generics)"
   - **JavaParser**: Caught explicitly, logged similarly

2. **Missing Type Errors**:
   - **Cause**: Type not in model/classpath/solvers
   - **Spoon**: `getTypeDeclaration()` returns `null`, diagnostic: "decl-type-unavailable <qualified-name> (not in model/classpath)"
   - **JavaParser**: `UnsolvedSymbolException: Cannot resolve symbol '<typeName>'`

3. **Missing Method Errors**:
   - **Cause**: Method not found in declaring type
   - **Spoon**: Diagnostic: "not-found <qualified-type>#<method-name>/<arity>"
   - **JavaParser**: `UnsolvedSymbolException: Cannot resolve symbol '<methodName>'`

4. **Ambiguous Resolution**:
   - **Cause**: Multiple methods match (overloading ambiguity)
   - **Spoon**: May return first match or fail depending on context
   - **JavaParser**: `AmbiguousMethodCallException` with details about ambiguous methods

5. **Other Runtime Errors**:
   - **Cause**: Various internal errors (null pointer, assertion failures, etc.)
   - **Spoon**: Caught in `spoonGuard`, logged with exception class and message
   - **JavaParser**: Caught explicitly, logged with exception class and message

### Diagnostic Message Format

**Spoon Diagnostics:**

Format: `"<KIND> <element-string> :: <diagnostic-category>: <details>"`

Examples:
- `"METHOD obj.method() :: decl-type-missing (no declaring type at call site)"`
- `"METHOD list.size() :: not-found java.util.List#size/0"`
- `"CTOR new MyClass() :: decl-type-unavailable com.example.MyClass (not in model/classpath)"`
- `"TYPE List<String> :: StackOverflowError during Spoon resolution (likely recursive generics)."`

**JavaParser Diagnostics:**

Format: `"<KIND> <element-string> :: <ExceptionClass>: <exception-message>"`

Examples:
- `"METHOD obj.method() :: UnsolvedSymbolException: Cannot resolve symbol 'method'"`
- `"CTOR new MyClass() :: UnsolvedSymbolException: Cannot resolve symbol 'MyClass'"`
- `"TYPE List<String> :: StackOverflowError during resolution (likely recursive generics)."`

### Diagnostic Quality Comparison

**Spoon Advantages:**

1. **Categorized Diagnostics**:
   - Specific categories (decl-type-missing, not-found, decl-type-unavailable)
   - Makes it easier to understand the failure reason
   - Enables programmatic analysis of failure patterns

2. **Detailed Context**:
   - Includes qualified type names, method names, arity
   - Example: `"not-found java.util.List#size/0"` tells you exactly what was searched for

3. **Structured Information**:
   - Diagnostic format is more structured (category-based)
   - Easier to parse and analyze programmatically

**JavaParser Advantages:**

1. **Exception-Based Clarity**:
   - Exception class name provides immediate category (UnsolvedSymbolException, AmbiguousMethodCallException)
   - Standard Java exception hierarchy

2. **Detailed Exception Messages**:
   - Exception messages often include full context (classpath information, type hierarchy)
   - Can be very detailed (though sometimes too verbose)

3. **Standard Patterns**:
   - Uses standard Java exception patterns
   - Familiar to Java developers

**Comparison Summary:**

- **Spoon**: More structured, category-based diagnostics that are easier to analyze programmatically
- **JavaParser**: Exception-based diagnostics that are familiar but less structured
- **Both**: Provide sufficient information to understand why resolution failed
- **Spoon**: Slightly better for automated analysis due to structured format
- **JavaParser**: Slightly better for human debugging due to detailed exception messages

---

## Evaluation Metrics

### Quantitative Metrics

The framework computes the following quantitative metrics:

1. **Total Occurrences** (per `Kind`):
   - Total number of code elements of each type found across the project
   - Computed as the union of occurrences from both tools
   - Provides baseline for comparison

2. **Resolution Success Rates** (per tool, per `Kind`):
   - **Resolved count**: Number of successfully resolved occurrences
   - **Unresolved count**: Number of failed resolutions
   - **Success rate**: `resolved / (resolved + unresolved)`

3. **Agreement Metrics** (per `Kind`):
   - **bothResolved**: Both tools resolved (consensus on success)
   - **bothUnresolved**: Both tools failed (consensus on failure)
   - **spoonOnly**: Only Spoon resolved (Spoon advantage)
   - **javaparserOnly**: Only JavaParser resolved (JavaParser advantage)
   - **Agreement rate**: `(bothResolved + bothUnresolved) / total`

4. **Tool-Specific Advantages**:
   - **Spoon advantage**: `spoonOnly / total` (percentage where Spoon succeeds but JavaParser fails)
   - **JavaParser advantage**: `javaparserOnly / total` (percentage where JavaParser succeeds but Spoon fails)

### Qualitative Metrics

The framework also captures qualitative information:

1. **Diagnostic Quality**:
   - Analyzed through the diagnostic messages in tool-specific logs
   - Comparison logs show side-by-side diagnostics for cases where both tools fail
   - Enables assessment of which tool provides more informative error messages

2. **Error Categories**:
   - Spoon's categorized diagnostics enable analysis of failure patterns
   - JavaParser's exception types enable similar analysis
   - Can identify common failure scenarios (missing types, ambiguous calls, etc.)

3. **Robustness Indicators**:
   - Tool crash frequency (neither tool should crash, but if one does, it's noted)
   - Analysis completion rate (did the tool successfully analyze the entire project?)
   - Error recovery (does the tool continue analysis after encountering errors?)

### What Gets Measured

For each project, the framework measures:

1. **Coverage**: How many code elements of each type are found and analyzed
2. **Resolution Accuracy**: How many elements are successfully resolved
3. **Tool Agreement**: Where do tools agree/disagree on resolution outcomes
4. **Diagnostic Completeness**: Are failure reasons clearly communicated
5. **Robustness**: Does the tool handle errors gracefully without crashing

### Project Selection

The framework evaluates **18 real-world Java projects**:

- **Apache Commons projects**: commons-io, commons-lang, commons-collections
- **Google projects**: guava, gson
- **Jackson**: jackson-core, jackson-databind
- **Logging**: slf4j, log4j2
- **Other libraries**: jsoup, vavr, eclipse-collections, xstream, pdfbox, mybatis-3, RxJava, byte-buddy, protobuf, fastutil, httpcomponents-core

These projects represent:
- **Diverse codebases**: Different sizes, complexities, and coding styles
- **Real-world scenarios**: Actual production code, not synthetic examples
- **Various dependency patterns**: Projects with different dependency structures
- **Different Java features**: Projects using various Java language features

This diversity ensures that the comparison is representative of real-world usage scenarios.

---

## Technical Implementation Details

### Occurrence ID Generation

The occurrence ID is critical for matching occurrences between tools:

```java
occurrenceId = file + ":" + line + ":" + column + ":" + kind.name()
```

**Challenges:**
- **Line/Column Accuracy**: Both tools must report accurate positions
- **File Path Normalization**: Paths must be normalized to ensure matching
- **Tool Differences**: Tools may parse the same code slightly differently (whitespace, comments)

**Solution:**
- Use project-relative paths (not absolute paths)
- Both tools extract line/column from their AST nodes
- The framework accepts that some occurrences may not match perfectly (union-based approach handles this)

### Position Extraction

**Spoon Position Extraction:**
```java
int line = posLine(inv);
int col = posCol(inv);

private static int posLine(CtElement e) {
    return (e.getPosition() != null && e.getPosition().isValidPosition()) 
        ? e.getPosition().getLine() 
        : -1;
}
```

**JavaParser Position Extraction:**
```java
int line = line(m);
int col = col(m);

private static int line(Node n) {
    return n.getRange().map(r -> r.begin.line).orElse(-1);
}
```

Both tools provide position information, but:
- Spoon uses `SourcePosition` objects
- JavaParser uses `Range` objects
- Both can return -1 if position is not available

### Result Aggregation

The `ProjectRunner.runOne()` method:

1. **Runs both analyzers** on the same project configuration
2. **Builds occurrence maps** (occurrenceId → resolved boolean)
3. **Computes union** of all occurrence IDs
4. **Counts resolutions** per tool per kind
5. **Computes agreement** metrics
6. **Generates output files**

This ensures fair comparison - both tools analyze the exact same code under the same conditions.

### Batch Processing

The `RQ1BatchRunner` processes all projects in `projects.json`:

1. Reads project configurations from JSON
2. For each project:
   - Runs `ProjectRunner.runOne()`
   - Collects summary
3. Writes combined summary to `_combined/summary.json`

This enables:
- **Automated evaluation** of all projects
- **Aggregated results** across projects
- **Project-level comparison** (which projects are easier/harder for each tool)

---

## Summary

This project implements a comprehensive comparative evaluation framework for assessing Spoon and JavaParser's capabilities in resolving partially available Java code. The framework:

1. **Systematically extracts** code elements (method invocations, constructor calls, field accesses, type references) from real-world Java projects

2. **Attempts resolution** using both tools under identical conditions (same source code, same classpath configuration)

3. **Tracks resolution outcomes** with detailed diagnostics for failures

4. **Computes quantitative metrics** (resolution success rates, agreement rates, tool-specific advantages)

5. **Generates qualitative insights** through diagnostic message comparison

6. **Handles errors gracefully** ensuring analysis continues even when resolution fails

The implementation reveals key differences between the tools:

- **Spoon**: Designed for partial code analysis with `noClasspath` mode, provides graceful degradation and structured diagnostics
- **JavaParser**: Uses a solver-based architecture requiring explicit configuration, provides binary resolution outcomes with exception-based diagnostics

The framework enables systematic evaluation to answer RQ1: "How does Spoon compare to JavaParser in resolving partially available Java code?" through both quantitative measurements and qualitative analysis of diagnostic quality and robustness.

