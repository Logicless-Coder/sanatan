# Rebuild data/bhagavad-gita.json

    ./fetch.sh work
    python3 parse_wikisource.py work/gita work/sa.json
    python3 parse_besant.py work/bpages.json work/en.json
    python3 build.py ../../data/bhagavad-gita.json work/sa.json work/en.json
    python3 corrections.py ../../data/bhagavad-gita.json
