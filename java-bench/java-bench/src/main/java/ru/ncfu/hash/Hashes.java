package ru.ncfu.hash;

/** Хеш-функции, исследуемые в работе (п. 2.3). */
public final class Hashes {

    private Hashes() {
    }

    /** Метод деления: тождественная функция. */
    public static long identity(long k) {
        return k;
    }

    /** Финализатор MurmurHash3 (fmix64). */
    public static long fmix64(long k) {
        k ^= k >>> 33;
        k *= 0xff51afd7ed558ccdL;
        k ^= k >>> 33;
        k *= 0xc4ceb9fe1a85ec53L;
        k ^= k >>> 33;
        return k;
    }

    /** Метод умножения Кнута для m = 2^p. */
    public static long knuth(long k, int p) {
        return (k * 0x9E3779B97F4A7C15L) >>> (64 - p);
    }

    /** Индекс слота: беззнаковый остаток от деления на m. */
    public static int slot(long h, int m) {
        return (int) Long.remainderUnsigned(h, m);
    }

    /** Хеш Long как в java.util.HashMap, с перемешиванием. */
    public static long javaLong(long k) {
        int h = (int) (k ^ (k >>> 32));
        return h ^ (h >>> 16);
    }

    /** Полиномиальная хеш-функция строк, основание 31. */
    public static long poly31(String s) {
        long h = 0;
        for (int i = 0; i < s.length(); i++) {
            h = 31 * h + s.charAt(i);
        }
        return h;
    }

    /** Намеренно слабая функция: сумма кодов символов. */
    public static long sumChars(String s) {
        long h = 0;
        for (int i = 0; i < s.length(); i++) {
            h += s.charAt(i);
        }
        return h;
    }

    /** Семейство Картера–Вегмана: p простое, ключи < p. */
    public static long cw(long k, long a, long b, long p) {
        return (a * k + b) % p;
    }
}