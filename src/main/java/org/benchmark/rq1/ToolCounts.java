package org.benchmark.rq1;

import java.util.EnumMap;
import java.util.Map;

public final class ToolCounts {
    // [0]=resolved, [1]=unresolved
    public final Map<Kind, int[]> counts = new EnumMap<>(Kind.class);
    public ToolCounts() { for (Kind k : Kind.values()) counts.put(k, new int[2]); }
    public void add(Kind k, boolean resolved) { counts.get(k)[resolved ? 0 : 1]++; }
    public int total(Kind k) { int[] v = counts.get(k); return (v==null)?0:(v[0]+v[1]); }
}
