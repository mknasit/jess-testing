package org.benchmark.rq1;

import java.util.List;

public final class ProjectConfig {
    public String name;
    public String projectDir;         // path relative to JessTesting root
    public List<String> sourceRoots;  // e.g., ["src/main/java"]
    public List<String> classpathJars;// may be empty
}
