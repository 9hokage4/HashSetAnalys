package ru.ncfu.hash;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.function.LongUnaryOperator;
import java.util.function.ToLongFunction;

/** Серии D и E: качество хеш-функций, атака, защита, HashMap. */
public final class QualityBench {

    private static final Path OUT = Path.of(
        "C:\\hash-course\\data\\results\\java_quality.csv");
    private static final StringBuilder CSV = new StringBuilder();
    private static volatile int sink;

    private QualityBench() {
    }

    private static int pass(ChainTable t, long[] q, int[] qs, int b) {
        int h = 0;
        for (int i = 0; i < b; i++) {
            if (t.findAt(qs[i], q[i])) {
                h++;
            }
        }
        return h;
    }

    private static double time(ChainTable t, long[] q, int[] qs,
                               double cs) {
        int b = (int) (2_000_000 / Math.max(1.0, cs));
        b = Math.max(100, Math.min(100_000, b));
        long work = (long) (b * Math.max(1.0, cs));
        int warm = (int) Math.max(5L, 2_000_000L / Math.max(1L, work));
        int h = 0;
        for (int p = 0; p < warm; p++) {
            h += pass(t, q, qs, b);
        }
        double[] ns = new double[10];
        for (int k = 0; k < 10; k++) {
            long t0 = System.nanoTime();
            h += pass(t, q, qs, b);
            long t1 = System.nanoTime();
            ns[k] = (double) (t1 - t0) / b;
        }
        sink += h;
        Arrays.sort(ns);
        return (ns[4] + ns[5]) / 2;
    }

    private static void row(String set, String hn, int m, int n,
                            int[] len, double cs, double cu,
                            double ts, int hits) {
        int mx = 0;
        int non = 0;
        for (int L : len) {
            if (L > mx) {
                mx = L;
            }
            if (L > 0) {
                non++;
            }
        }
        CSV.append(String.format(Locale.ROOT,
            "%s,%s,%d,%d,%d,%.4f,%d,%.4f,%.4f,%.2f,%d%n",
            set, hn, m, n, non, (double) n / non, mx,
            cs, cu, ts, hits));
        System.out.printf(Locale.ROOT,
            "%-14s %-10s %6d %8d %6d %10.2f %9.2f%n",
            set, hn, m, non, mx, cs, ts);
    }

    private static void longCase(String set, String hn, int m,
                                 long[] keys, LongUnaryOperator h,
                                 long absentSeed) {
        int n = keys.length;
        int[] slots = new int[n];
        ChainTable t = new ChainTable(m, Hashes::identity);
        for (int i = 0; i < n; i++) {
            slots[i] = Hashes.slot(h.applyAsLong(keys[i]), m);
            t.insertAt(slots[i], keys[i]);
        }
        int[] len = t.lengths();
        long inv = 0;
        int mx = 0;
        for (int L : len) {
            inv += (long) L * (L + 1) / 2;
            if (L > mx) {
                mx = L;
            }
        }
        double cs = (double) inv / n;

        int pu = mx > 1000 ? 20_000_000 : 20_000;
        long[] ab = Keys.uniform(absentSeed, pu);
        long cuSum = 0;
        int hits = 0;
        for (int i = 0; i < pu; i++) {
            int j = Hashes.slot(h.applyAsLong(ab[i]), m);
            cuSum += len[j];
            if (i < 200 && t.findAt(j, ab[i])) {
                hits++;
            }
        }
        double cu = (double) cuSum / pu;

        long[] r = Keys.uniform(777, 100_000);
        long[] q = new long[100_000];
        int[] qs = new int[100_000];
        for (int i = 0; i < 100_000; i++) {
            int j = (int) Long.remainderUnsigned(r[i], n);
            q[i] = keys[j];
            qs[i] = slots[j];
        }
        row(set, hn, m, n, len, cs, cu, time(t, q, qs, cs), hits);
    }

    private static void strCase(String hn, String[] w, int m,
                                ToLongFunction<String> h) {
        int n = w.length;
        int[] slots = new int[n];
        ChainTable t = new ChainTable(m, Hashes::identity);
        for (int i = 0; i < n; i++) {
            slots[i] = Hashes.slot(h.applyAsLong(w[i]), m);
            t.insertAt(slots[i], i);
        }
        int[] len = t.lengths();
        long inv = 0;
        for (int L : len) {
            inv += (long) L * (L + 1) / 2;
        }
        double cs = (double) inv / n;
        long[] r = Keys.uniform(777, 100_000);
        long[] q = new long[100_000];
        int[] qs = new int[100_000];
        for (int i = 0; i < 100_000; i++) {
            int j = (int) Long.remainderUnsigned(r[i], n);
            q[i] = j;
            qs[i] = slots[j];
        }
        row("строки", hn, m, n, len, cs, 0,
            time(t, q, qs, cs), 0);
    }

    private static void mapCase(long[] keys, int m) {
        HashMap<Long, Long> map = new HashMap<>(m, 0.75f);
        for (long k : keys) {
            map.put(k, k);
        }
        long[] r = Keys.uniform(777, 100_000);
        Long[] q = new Long[100_000];
        for (int i = 0; i < 100_000; i++) {
            q[i] = keys[(int) Long.remainderUnsigned(r[i], keys.length)];
        }
        int b = 100_000;
        int h = 0;
        for (int p = 0; p < 5; p++) {
            for (int i = 0; i < b; i++) {
                if (map.get(q[i]) != null) {
                    h++;
                }
            }
        }
        double[] ns = new double[10];
        for (int k = 0; k < 10; k++) {
            long t0 = System.nanoTime();
            for (int i = 0; i < b; i++) {
                if (map.get(q[i]) != null) {
                    h++;
                }
            }
            long t1 = System.nanoTime();
            ns[k] = (double) (t1 - t0) / b;
        }
        sink += h;
        Arrays.sort(ns);
        double ts = (ns[4] + ns[5]) / 2;
        double depth = Math.log(keys.length) / Math.log(2);
        CSV.append(String.format(Locale.ROOT,
            "HashMap,дерево,%d,%d,1,%.4f,%d,%.4f,0,%.2f,0%n",
            m, keys.length, (double) keys.length,
            keys.length, depth, ts));
        System.out.printf(Locale.ROOT,
            "%-14s %-10s %6d %8d %6d %10.2f %9.2f%n",
            "HashMap", "дерево", m, 1, keys.length, depth, ts);
    }

    private static String[] words(int count) {
        String[] cs = {"b", "v", "g", "d", "z", "k", "l", "m",
            "n", "p", "r", "s", "t", "f", "h"};
        String[] vs = {"a", "e", "i", "o", "u", "y"};
        String[] out = new String[count];
        for (int i = 0; i < count; i++) {
            int x = i;
            StringBuilder sb = new StringBuilder();
            for (int s = 0; s < 3; s++) {
                int d = x % 90;
                x /= 90;
                sb.append(cs[d / 6]).append(vs[d % 6]);
            }
            if (i % 2 == 1) {
                sb.append(cs[(i / 90) % 15]);
            }
            out[i] = sb.toString();
        }
        return out;
    }

    public static void main(String[] args) throws IOException {
        CSV.append("set,hash,m,n,nonempty,mean_nonempty,max,"
            + "Cs,Cu,Ts_ns,hits\n");
        System.out.printf("%-14s %-10s %6s %8s %6s %10s %9s%n",
            "набор", "хеш", "m", "непуст", "max",
            "C_s", "T_s,нс");

        int n = 65536;
        long[] rnd = Keys.uniform(42, n);
        long[] prog = new long[n];
        for (int i = 0; i < n; i++) {
            prog[i] = (long) i * 65536;
        }
        longCase("случайные", "деление", 65536, rnd,
            Hashes::identity, 1_000_042);
        longCase("случайные", "fmix64", 65536, rnd,
            Hashes::fmix64, 1_000_042);
        longCase("прогрессия", "деление", 65536, prog,
            Hashes::identity, 1_000_042);
        longCase("прогрессия", "деление", 65521, prog,
            Hashes::identity, 1_000_042);
        longCase("прогрессия", "fmix64", 65536, prog,
            Hashes::fmix64, 1_000_042);
        longCase("прогрессия", "Кнут", 65536, prog,
            k -> Hashes.knuth(k, 16), 1_000_042);

        String[] w = words(46000);
        System.out.println("уникальных слов: "
            + new java.util.HashSet<>(
            java.util.Arrays.asList(w)).size()
            + " из " + w.length);
        strCase("сумма", w, 65536, Hashes::sumChars);
        strCase("полином31", w, 65536, Hashes::poly31);
        strCase("fmix+пол", w, 65536,
            s -> Hashes.fmix64(Hashes.poly31(s)));

        int ne = 10000;
        long[] rndE = Keys.uniform(42, ne);
        long[] adv = new long[ne];
        for (int i = 0; i < ne; i++) {
            adv[i] = (long) i * 16384;
        }
        longCase("случайные", "деление", 16384, rndE,
            Hashes::identity, 2_000_042);
        longCase("враждебные", "деление", 16384, adv,
            Hashes::identity, 2_000_042);
        long p = 2147483647L;
        long[] sd = Keys.uniform(2026, 2);
        long a = 1 + Long.remainderUnsigned(sd[0], p - 1);
        long b = Long.remainderUnsigned(sd[1], p);
        longCase("враждебные", "Картер", 16384, adv,
            k -> Hashes.cw(Long.remainderUnsigned(k, p), a, b, p),
            2_000_042);

        long[] hk = new long[ne];
        for (int i = 0; i < ne; i++) {
            hk[i] = ((long) i << 32) | i;
        }
        longCase("ключи HashMap", "javaLong", 65536, hk,
            Hashes::javaLong, 3_000_042);
        mapCase(hk, 65536);

        Files.createDirectories(OUT.getParent());
        Files.writeString(OUT, CSV.toString(), StandardCharsets.UTF_8);
        System.out.println("saved: " + OUT);
    }
}