package ru.ncfu.hash;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Генерация и чтение наборов 64-разрядных ключей. */
public final class Keys {

    private Keys() {
    }

    /** Генератор splitmix64, идентичный версии на Python. */
    public static long[] uniform(long seed, int count) {
        long s = seed;
        long[] a = new long[count];
        for (int i = 0; i < count; i++) {
            s += 0x9E3779B97F4A7C15L;
            long z = s;
            z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
            z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
            a[i] = z ^ (z >>> 31);
        }
        return a;
    }

    /** Чтение ровно limit ключей из текстового файла. */
    public static long[] read(Path path, int limit)
        throws IOException {
        long[] a = new long[limit];
        int k = 0;
        try (BufferedReader r = Files.newBufferedReader(
            path, StandardCharsets.UTF_8)) {
            String line;
            while (k < limit && (line = r.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) {
                    a[k++] = Long.parseUnsignedLong(line);
                }
            }
        }
        if (k < limit) {
            throw new IOException("в файле " + k
                + " ключей, требуется " + limit);
        }
        return a;
    }
}