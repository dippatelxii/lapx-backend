# crawler

Standalone Selenium crawlers (run outside the backend; not compiled by Maven):

| File | Site |
|---|---|
| `CanadaComputerCrawler.java` | Canada Computers (3 categories, "LOAD MORE ITEMS") |
| `eggCrawler.java` | Newegg (paginated, 6 threads) |
| `PCCanadaCrawler.java` | PC Canada (paginated, 3 threads) |
| `HomeGadgetsCrawler.java` | HomeGadgets (paginated, 6 threads) |

Put their CSV output in `data/raw/`, then run `scripts/merge-csv.sh` and `scripts/load-db.sh` (see the main README).
