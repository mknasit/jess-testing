package org.benchmark.rq1;

import java.util.EnumMap;
import java.util.Map;

public final class Agreement {
    // [0]=bothResolved,[1]=bothUnresolved,[2]=spoonOnly,[3]=javaparserOnly
    public final Map<Kind, int[]> buckets = new EnumMap<>(Kind.class);
    public Agreement(){ for (Kind k: Kind.values()) buckets.put(k,new int[4]); }
    public void add(Kind k, boolean spoon, boolean jp) {
        int[] b = buckets.get(k);
        if (spoon && jp) b[0]++; else if (!spoon && !jp) b[1]++;
        else if (spoon) b[2]++; else b[3]++;
    }
}
