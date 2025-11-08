package org.benchmark.rq1;

public final class Occurrence {
    public final Kind kind;
    public final String file;       // project-relative path
    public final int line;
    public final int column;
    public final String occurrenceId; // <file>:<line>:<column>:<KIND>
    public final boolean resolved;
    public final String diagnostic; // null or short text

    public Occurrence(Kind kind, String file, int line, int column, boolean resolved, String diagnostic) {
        this.kind = kind;
        this.file = file;
        this.line = line;
        this.column = column;
        this.resolved = resolved;
        this.diagnostic = diagnostic;
        this.occurrenceId = file + ":" + line + ":" + column + ":" + kind.name();
    }
}
