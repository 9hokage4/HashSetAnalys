package ru.ncfu.hash;

/** Проверочные тесты A (хеш) и B (счётная метрика). */
public final class Smoke {

    public static void main(String[] args) {
        for (long k : new long[]{1, 2, 3, 42}) {
            long h = Hashes.fmix64(k);
            System.out.println("A " + k + " "
                + Long.toUnsignedString(h) + " "
                + Long.remainderUnsigned(h, 65536));
        }

        ChainTable t = new ChainTable(4, Hashes::identity);
        for (long k = 0; k < 8; k++) {
            t.insert(k);
        }

        t.resetComparisons();
        for (long k = 0; k < 8; k++) {
            t.findCounted(k);
        }
        long total = t.comparisons();
        System.out.println("B Cs_mean= " + (total / 8.0)
            + " total=" + total);

        t.resetComparisons();
        t.findCounted(8);
        System.out.println("B Cu= " + t.comparisons());

        int inv = 0;
        for (int len : t.lengths()) {
            inv += len * (len + 1) / 2;
        }
        System.out.println("B invariant= " + inv);
    }
}