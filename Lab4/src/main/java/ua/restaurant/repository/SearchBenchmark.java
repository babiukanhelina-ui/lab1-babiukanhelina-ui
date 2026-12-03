package ua.restaurant.repository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Compares indexed Map lookup with a manual linear search through a List.
 */
public final class SearchBenchmark {

    private static final int DATA_SIZE = 100_000;
    private static final int WARMUP_ROUNDS = 15;
    private static final int MEASUREMENT_ROUNDS = 40;
    private static volatile int blackhole;

    private SearchBenchmark() {
        // Utility class.
    }

    private record BenchmarkItem(String identity, int payload) {
    }

    private record SearchCase(String label, String identity) {
    }

    /**
     * Runs the benchmark for the first, last, and absent identities.
     *
     * @param args unused command-line arguments
     */
    public static void main(String[] args) {
        IdentityExtractor<BenchmarkItem> extractor = BenchmarkItem::identity;
        GenericRepository<BenchmarkItem> repository =
                new GenericRepository<>(BenchmarkItem.class, extractor);

        List<BenchmarkItem> source = new ArrayList<>(DATA_SIZE);
        for (int index = 0; index < DATA_SIZE; index++) {
            source.add(new BenchmarkItem("ITEM-" + index, index));
        }
        repository.addAll(source);

        // The repository list is obtained exactly once, before any measurement.
        List<BenchmarkItem> list = repository.findAll();
        Map<String, BenchmarkItem> map = new LinkedHashMap<>(DATA_SIZE);
        for (BenchmarkItem item : list) {
            map.put(extractor.identityOf(item), item);
        }

        List<SearchCase> cases = List.of(
                new SearchCase("First element", "ITEM-0"),
                new SearchCase("Last element", "ITEM-" + (DATA_SIZE - 1)),
                new SearchCase("Absent element", "ITEM-ABSENT"));

        verifyBothSearchStrategies(map, list, extractor, cases);
        warmUp(map, list, extractor, cases);
        printResults(map, list, extractor, cases);
    }

    private static void verifyBothSearchStrategies(
            Map<String, BenchmarkItem> map,
            List<BenchmarkItem> list,
            IdentityExtractor<BenchmarkItem> extractor,
            List<SearchCase> cases) {
        for (SearchCase searchCase : cases) {
            boolean mapFound = map.containsKey(searchCase.identity());
            boolean listFound = linearSearch(list, searchCase.identity(), extractor).isPresent();
            if (mapFound != listFound) {
                throw new IllegalStateException(
                        "Search implementations returned different results for " + searchCase.label());
            }
            System.out.println(searchCase.label() + ": " + (mapFound ? "FOUND" : "NOT FOUND"));
        }
    }

    private static void warmUp(
            Map<String, BenchmarkItem> map,
            List<BenchmarkItem> list,
            IdentityExtractor<BenchmarkItem> extractor,
            List<SearchCase> cases) {
        for (int round = 0; round < WARMUP_ROUNDS; round++) {
            for (SearchCase searchCase : cases) {
                consume(map.get(searchCase.identity()));
                consume(linearSearch(list, searchCase.identity(), extractor).orElse(null));
            }
        }
    }

    private static void printResults(
            Map<String, BenchmarkItem> map,
            List<BenchmarkItem> list,
            IdentityExtractor<BenchmarkItem> extractor,
            List<SearchCase> cases) {
        System.out.println();
        System.out.println("Search benchmark: " + DATA_SIZE + " objects, "
                + WARMUP_ROUNDS + " warm-up rounds, "
                + MEASUREMENT_ROUNDS + " measurements per search.");
        System.out.printf("%-18s | %18s | %18s | %18s | %18s%n",
                "Search case", "Map median (ns)", "Map min (ns)",
                "List median (ns)", "List min (ns)");
        System.out.println("-".repeat(103));

        for (SearchCase searchCase : cases) {
            long[] mapTimes = measureMap(map, searchCase.identity());
            long[] listTimes = measureList(list, searchCase.identity(), extractor);

            System.out.printf("%-18s | %18.1f | %18d | %18.1f | %18d%n",
                    searchCase.label(), median(mapTimes), minimum(mapTimes),
                    median(listTimes), minimum(listTimes));
        }
    }

    private static long[] measureMap(Map<String, BenchmarkItem> map, String identity) {
        long[] measurements = new long[MEASUREMENT_ROUNDS];
        for (int index = 0; index < MEASUREMENT_ROUNDS; index++) {
            long start = System.nanoTime();
            BenchmarkItem result = map.get(identity);
            long elapsed = System.nanoTime() - start;
            consume(result);
            measurements[index] = elapsed;
        }
        return measurements;
    }

    private static long[] measureList(
            List<BenchmarkItem> list,
            String identity,
            IdentityExtractor<BenchmarkItem> extractor) {
        long[] measurements = new long[MEASUREMENT_ROUNDS];
        for (int index = 0; index < MEASUREMENT_ROUNDS; index++) {
            long start = System.nanoTime();
            Optional<BenchmarkItem> result = linearSearch(list, identity, extractor);
            long elapsed = System.nanoTime() - start;
            consume(result.orElse(null));
            measurements[index] = elapsed;
        }
        return measurements;
    }

    private static <T> Optional<T> linearSearch(
            List<T> items, String identity, IdentityExtractor<T> extractor) {
        for (T item : items) {
            if (identity.equals(extractor.identityOf(item))) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }

    private static void consume(BenchmarkItem item) {
        if (item != null) {
            blackhole ^= item.payload();
        }
    }

    private static double median(long[] values) {
        long[] sorted = values.clone();
        Arrays.sort(sorted);
        int middle = sorted.length / 2;
        if (sorted.length % 2 == 0) {
            return (sorted[middle - 1] + sorted[middle]) / 2.0;
        }
        return sorted[middle];
    }

    private static long minimum(long[] values) {
        return Arrays.stream(values).min().orElseThrow();
    }
}
