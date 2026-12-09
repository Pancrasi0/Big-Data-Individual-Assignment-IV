package bigdata.matmul.benchmark;

import bigdata.matmul.kernel.MultiplierSpec;
import bigdata.matmul.kernel.Variant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Settings of the single-JVM benchmark: the basic, sequential and parallel methods. */
public record LocalSettings(MeasurementSettings measurement, Set<Variant> variants, List<Integer> threadCounts) {

    private static final int MIN_THREADS = 1;

    public LocalSettings {
        Requirements.require(!variants.isEmpty(), "at least one variant is required");
        variants = EnumSet.copyOf(variants);
        threadCounts = threadCounts.stream().sorted().distinct().toList();
        Requirements.require(!variants.contains(Variant.PARALLEL) || !threadCounts.isEmpty(),
                "the parallel variant needs at least one thread count");
        Requirements.require(threadCounts.stream().allMatch(count -> count >= MIN_THREADS),
                "thread counts must be >= " + MIN_THREADS);
    }

    public List<MultiplierSpec> multiplierSpecs() {
        final List<MultiplierSpec> specs = new ArrayList<>();
        for (Variant variant : variants) {
            switch (variant) {
                case BASIC -> specs.add(MultiplierSpec.basic());
                case SEQUENTIAL -> specs.add(MultiplierSpec.sequential());
                case PARALLEL -> threadCounts.forEach(count -> specs.add(MultiplierSpec.parallel(count)));
            }
        }
        return specs;
    }
}
