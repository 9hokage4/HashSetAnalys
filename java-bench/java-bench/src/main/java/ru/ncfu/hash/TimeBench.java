package ru.ncfu.hash;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Locale;
import java.util.function.LongUnaryOperator;

/** Временной контур: удельное время одного поиска, нс. */
public final class TimeBench {

    private static final int WARMUP = 2_000_000;
    private static final int BATCH = 100_000;
    private static final int BATCHES = 20;
    private static final long PROBE_SHIFT = 1_000_000L;
    private static final long INDEX_SHIFT = 2_000_000L;
    private static final Path DIR = Path.of(
        "C:\\hash-course\\data\\results");

    /** Приёмник: мешает удалению кода оптимизатором. */
    private static volatile int sink;

    private TimeBench() {
    }

    private static LongUnaryOperator hash(String name, int m) {
        int p = Integer.numberOfTrailingZeros(m);
        return switch (name) {
            case "identity" -> Hashes::identity;
            case "fmix64" -> Hashes::fmix64;
            case "knuth" -> k -> Hashes.knuth(k, p);
            default -> throw new IllegalArgumentException(name);
        };
    }

    /** Пакет поисков без счётчиков; возвращает число удач. */
    private static int run(ChainTable t, long[] probe) {
        int hits = 0;
        for (int i = 0; i < probe.length; i++) {
            if (t.find(probe[i])) {
                hits++;
            }
        }
        return hits;
    }

    public static void main(String[] args) throws IOException {
        double a = Double.parseDouble(args[0]);
        int m = Integer.parseInt(args[1]);
        String hname = args[2];
        String mode = args[3];
        int rep = Integer.parseInt(args[4]);
        String tag = args.length > 5 ? args[5] : "java_time";
        Path out = DIR.resolve(tag + ".csv");
        long seed = 42 + rep;
        int n = (int) Math.round(a * m);

        long[] keys = Keys.uniform(seed, n);
        ChainTable t = new ChainTable(m, hash(hname, m));
        for (long k : keys) {
            t.insert(k);
        }

        long[] probe;
        if (mode.equals("s")) {
            long[] r = Keys.uniform(seed + INDEX_SHIFT, BATCH);
            probe = new long[BATCH];
            for (int i = 0; i < BATCH; i++) {
                int j = (int) Long.remainderUnsigned(r[i], n);
                probe[i] = keys[j];
            }
        } else {
            probe = Keys.uniform(seed + PROBE_SHIFT, BATCH);
        }

        int hits = 0;
        for (int pass = 0; pass < WARMUP / BATCH; pass++) {
            hits += run(t, probe);
        }

        double[] ns = new double[BATCHES];
        for (int b = 0; b < BATCHES; b++) {
            long t0 = System.nanoTime();
            hits += run(t, probe);
            long t1 = System.nanoTime();
            ns[b] = (double) (t1 - t0) / BATCH;
        }
        sink += hits;

        double[] s = ns.clone();
        Arrays.sort(s);
        double med = (s[(BATCHES - 1) / 2] + s[BATCHES / 2]) / 2.0;

        String row = String.format(Locale.ROOT,
            "%.2f,%d,%s,%s,%d,%d,%d,%.4f,%.4f,%.4f,%d%n",
            a, m, hname, mode, rep, seed, n,
            med, s[0], s[BATCHES - 1], sink);
        Files.createDirectories(DIR);
        Files.writeString(out, row, StandardCharsets.UTF_8,
            StandardOpenOption.CREATE,
            StandardOpenOption.APPEND);
        System.out.printf(Locale.ROOT,
            "a=%.2f %s rep=%2d  %7.3f ns  hits=%d%n",
            a, mode, rep, med, sink);
    }
}