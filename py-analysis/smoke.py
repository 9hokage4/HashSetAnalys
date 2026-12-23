MASK = (1 << 64) - 1

def fmix64(k):
    k &= MASK
    k ^= k >> 33
    k = (k * 0xff51afd7ed558ccd) & MASK
    k ^= k >> 33
    k = (k * 0xc4ceb9fe1a85ec53) & MASK
    k ^= k >> 33
    return k

class Table:
    def __init__(self, m):
        self.b = [[] for _ in range(m)]
        self.cmp = 0
    def insert(self, k):
        self.b[k % len(self.b)].insert(0, k)      # вставка в ГОЛОВУ
    def find(self, k):
        for x in self.b[k % len(self.b)]:
            self.cmp += 1
            if x == k:
                return True
        return False

if __name__ == "__main__":
    for k in (1, 2, 3, 42):
        h = fmix64(k)
        print("A", k, h, h % 65536)
    t = Table(4)
    for k in range(8):
        t.insert(k)
    t.cmp = 0
    for k in range(8):
        t.find(k)
    print("B Cs_mean=", t.cmp / 8, "total=", t.cmp)
    t.cmp = 0
    t.find(8)
    print("B Cu=", t.cmp)
    print("инвариант:", sum(len(c) * (len(c) + 1) // 2 for c in t.b))