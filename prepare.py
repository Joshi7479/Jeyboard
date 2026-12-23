import sys, re

source, lang = sys.argv[1:]
with open(source, encoding="utf-8") as f, open(f"{lang}.tsv", "w", encoding="utf-8") as out:
    words = []
    for line in f:
        m = re.match(r"\s+word=([^,]+),f=(\d+)", line)
        if m:
            words.append((int(m[2]), m[1]))
    for score, word in sorted(words, reverse=True)[:50_000]:
        out.write(f"{word}\t{int(1.08 ** score) + 1}\n")

open(f"{lang}_bigrams.tsv", "w").close()
