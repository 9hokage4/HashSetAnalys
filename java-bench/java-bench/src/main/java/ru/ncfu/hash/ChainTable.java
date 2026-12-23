package ru.ncfu.hash;

import java.util.function.LongUnaryOperator;

/** Хеш-таблица с методом цепочек; вставка в голову списка. */
public final class ChainTable {

    private static final class Node {
        final long key;
        final Node next;

        Node(long key, Node next) {
            this.key = key;
            this.next = next;
        }
    }

    private final int m;
    private final LongUnaryOperator h;
    private final Node[] slots;
    private int size;
    private long comparisons;

    public ChainTable(int m, LongUnaryOperator h) {
        this.m = m;
        this.h = h;
        this.slots = new Node[m];
    }

    public int size() {
        return size;
    }

    public long comparisons() {
        return comparisons;
    }

    public void resetComparisons() {
        comparisons = 0;
    }

    private int slot(long key) {
        return Hashes.slot(h.applyAsLong(key), m);
    }

    /** Вставка в голову цепочки, без поиска дубликата. */
    public void insert(long key) {
        int j = slot(key);
        slots[j] = new Node(key, slots[j]);
        size++;
    }

    /** Временной контур: поиск без счётчиков. */
    public boolean find(long key) {
        for (Node p = slots[slot(key)]; p != null; p = p.next) {
            if (p.key == key) {
                return true;
            }
        }
        return false;
    }

    /** Счётный контур: поиск с подсчётом сравнений. */
    public boolean findCounted(long key) {
        int c = 0;
        for (Node p = slots[slot(key)]; p != null; p = p.next) {
            c++;
            if (p.key == key) {
                comparisons += c;
                return true;
            }
        }
        comparisons += c;
        return false;
    }

    /** Длины цепочек по всем слотам. */
    public int[] lengths() {
        int[] len = new int[m];
        for (int j = 0; j < m; j++) {
            int c = 0;
            for (Node p = slots[j]; p != null; p = p.next) {
                c++;
            }
            len[j] = c;
        }
        return len;
    }

    /** Вставка в голову цепочки с явным номером слота. */
    public void insertAt(int j, long key) {
        slots[j] = new Node(key, slots[j]);
        size++;
    }

    /** Поиск без счётчиков в цепочке с явным номером слота. */
    public boolean findAt(int j, long key) {
        for (Node p = slots[j]; p != null; p = p.next) {
            if (p.key == key) {
                return true;
            }
        }
        return false;
    }
}