package ru.ncfu.hash;

import java.nio.file.Path;

/** Сверка генератора Java с эталонным файлом Python. */
public final class KeyCheck {

    public static void main(String[] args) throws Exception {
        Path p = Path.of("C:\\hash-course\\data\\keys",
            "uniform_65536.csv");
        long[] file = Keys.read(p, 65536);
        long[] gen = Keys.uniform(42, 65536);
        int bad = 0;
        for (int i = 0; i < file.length; i++) {
            if (file[i] != gen[i]) {
                bad++;
            }
        }
        System.out.println("checked= " + file.length
            + " mismatches= " + bad);
        System.out.println("first= "
            + Long.toUnsignedString(gen[0]));
        System.out.println("last= "
            + Long.toUnsignedString(gen[65535]));
    }
}