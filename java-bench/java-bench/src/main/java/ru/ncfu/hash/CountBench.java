package ru.ncfu.hash;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** Счётный контур: длины цепочек и число сравнений. */
public final class CountBench {

    private static final int M = 65536;
    private static final int REPS = 30;
    private static final long SEED0 = 42;
    private static final long PROBE_SHIFT = 1_000_000L;
    private static final double T29 = 2.045;
    private static final double[] ALPHAS =
        {0.25, 0.5, 0.75, 1.0, 1.5, 2.0, 3.0, 5.0};
    private static final Path OUT =
        Path.of("C:\\hash-course\\data\\results");

    private CountBench() {
    }

    private static double mean(double[] a) {
        double s = 0;
        for (double v : a) {
            s += v;
        }
        return s / a.length;
    }

    private static double sd(double[] a) {
        double m = mean(a);
        double s = 0;
        for (double v : a) {
            s += (v - m) * (v - m);
        }
        return Math.sqrt(s / (a.length - 1));
    }

    private static double ci(double[] a) {
        return T29 * sd(a) / Math.sqrt(a.length);
    }

    private static String num(double x, int d) {
        return String.format(Locale.ROOT, "%." + d + "f", x);
    }

    public static void main(String[] args) throws IOException {
        Files.createDirectories(OUT);
        StringBuilder sum = new StringBuilder();
        StringBuilder raw = new StringBuilder();
        StringBuilder hist = new StringBuilder();
        sum.append("alpha,n,reps,L_mean,L_var,L_var_ci95,")
            .append("empty_frac,nonempty,L_max0,Cs_mean,")
            .append("Cs_ci95,Cu_mean,Cu_ci95,Cu_sd,")
            .append("chi2_unif,inv_ok\n");
        raw.append("alpha,rep,seed,n,L_var,L_max,nonempty,")
            .append("Cs,Cu,Cu_sd,inv\n");
        hist.append("k,count\n");
        int hits = 0;
        System.out.println("alpha        Cs        Cu      D[L]"
            + "  max0   inv");

        for (double a : ALPHAS) {
            int n = (int) Math.round(a * M);
            int pn = Math.min(n, 100_000);
            double[] rVar = new double[REPS];
            double[] rEmp = new double[REPS];
            double[] rNon = new double[REPS];
            double[] rCs = new double[REPS];
            double[] rCu = new double[REPS];
            double[] rSd = new double[REPS];
            int[] rMax = new int[REPS];
            int invOk = 0;

            for (int r = 0; r < REPS; r++) {
                long seed = SEED0 + r;
                long[] keys = Keys.uniform(seed, n);
                long[] probe = Keys.uniform(
                    seed + PROBE_SHIFT, pn);
                ChainTable t = new ChainTable(M, Hashes::fmix64);
                for (long k : keys) {
                    t.insert(k);
                }
                int[] len = t.lengths();
                int mx = 0;
                int non = 0;
                double s2 = 0;
                long inv = 0;
                int[] h = new int[64];
                for (int L : len) {
                    if (L > mx) {
                        mx = L;
                    }
                    if (L > 0) {
                        non++;
                    }
                    s2 += (double) L * L;
                    inv += (long) L * (L + 1) / 2;
                    h[Math.min(L, 63)]++;
                }
                double mu = (double) n / M;
                double var = s2 / M - mu * mu;

                t.resetComparisons();
                boolean all = true;
                for (long k : keys) {
                    if (!t.findCounted(k)) {
                        all = false;
                    }
                }
                long cs = t.comparisons();
                boolean ok = all && cs == inv;
                if (ok) {
                    invOk++;
                }

                long cuSum = 0;
                long cuSq = 0;
                for (long k : probe) {
                    t.resetComparisons();
                    if (t.findCounted(k)) {
                        hits++;
                    }
                    long c = t.comparisons();
                    cuSum += c;
                    cuSq += c * c;
                }
                double cu = (double) cuSum / pn;
                double cuSd = Math.sqrt(Math.max(0,
                    (double) cuSq / pn - cu * cu));

                rVar[r] = var;
                rEmp[r] = (double) (M - non) / M;
                rNon[r] = non;
                rCs[r] = (double) cs / n;
                rCu[r] = cu;
                rSd[r] = cuSd;
                rMax[r] = mx;
                raw.append(num(a, 2)).append(',')
                    .append(r).append(',')
                    .append(seed).append(',')
                    .append(n).append(',')
                    .append(num(var, 9)).append(',')
                    .append(mx).append(',')
                    .append(non).append(',')
                    .append(num((double) cs / n, 9))
                    .append(',')
                    .append(num(cu, 9)).append(',')
                    .append(num(cuSd, 9)).append(',')
                    .append(ok ? 1 : 0).append('\n');
                if (a == 1.0 && r == 0) {
                    for (int k = 0; k <= mx; k++) {
                        hist.append(k).append(',')
                            .append(h[k]).append('\n');
                    }
                }
            }

            sum.append(num(a, 2)).append(',')
                .append(n).append(',')
                .append(REPS).append(',')
                .append(num((double) n / M, 6)).append(',')
                .append(num(mean(rVar), 6)).append(',')
                .append(num(ci(rVar), 6)).append(',')
                .append(num(mean(rEmp), 6)).append(',')
                .append(num(mean(rNon), 2)).append(',')
                .append(rMax[0]).append(',')
                .append(num(mean(rCs), 6)).append(',')
                .append(num(ci(rCs), 6)).append(',')
                .append(num(mean(rCu), 6)).append(',')
                .append(num(ci(rCu), 6)).append(',')
                .append(num(mean(rSd), 6)).append(',')
                .append(num(M * mean(rVar) / a, 2)).append(',')
                .append(invOk).append('\n');
            System.out.printf(Locale.ROOT,
                "%5.2f %9.6f %9.6f %9.6f %5d %4d/%d%n",
                a, mean(rCs), mean(rCu), mean(rVar),
                rMax[0], invOk, REPS);
        }

        Files.writeString(OUT.resolve("java_counts.csv"),
            sum.toString(), StandardCharsets.UTF_8);
        Files.writeString(OUT.resolve("java_counts_raw.csv"),
            raw.toString(), StandardCharsets.UTF_8);
        Files.writeString(OUT.resolve("java_hist.csv"),
            hist.toString(), StandardCharsets.UTF_8);
        System.out.println("probe hits= " + hits);
        System.out.println("saved: " + OUT);
    }
}