# lapx-backend

Spring Boot 3 (Java 17) REST API for **LapX** — compare laptop prices across
Canada Computers, Newegg, PC Canada and HomeGadgets.

> **New here? Follow [SETUP.md](SETUP.md)** — a step-by-step guide from installing the tools to
> running the database, backend and frontend.

## Database

PostgreSQL on `localhost:5432`, database `lapx`, user `lapx` / password `lapx`. One-time setup:

```bash
psql postgres -c "CREATE USER lapx WITH PASSWORD 'lapx';"
psql postgres -c "CREATE DATABASE lapx OWNER lapx;"
```

On startup:
1. **Flyway** creates/updates the tables from `src/main/resources/db/migration/` (never edit an applied
   migration - add `V2__...sql` instead).
2. If `laptops` is empty, `data/lapx_laptops_merged.csv` is imported (6,571 rows). Restarts do not re-import.
   To re-import: `psql -h localhost -U lapx -d lapx -c "TRUNCATE laptops CASCADE"` and restart.
3. The in-memory search engine (inverted index, trie, spell-check vocabulary) is built from `laptops`.

| Table | Holds |
|---|---|
| `laptops` | one row per offer (laptop x retailer); `group_id` links the same laptop across sites |
| `users` | email + BCrypt password hash |
| `wishlist_items`, `recently_viewed`, `search_history` | per-user data (deleted with the user) |
| `search_frequency` | how many times each word has been searched (all users) |

## Run

```bash
mvn spring-boot:run      # http://localhost:8080
mvn test                 # unit tests: algorithms, regexes, CSV merge
```

Override config with env vars `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ORIGINS`, `LAPX_CSV_PATH`.

## Crawled data -> database

```
data/raw/*.csv  (one file per crawler, each with its own columns)
      │  ./scripts/merge-csv.sh                      (no database needed)
      │    1. data validation with regex   -> bad rows to *_rejected.csv with the reason
      │    2. finding patterns with regex  -> brand, CPU, RAM, storage, screen, GPU, OS from titles
      │    3. remove duplicate URLs, group the same laptop across sites
      ▼
data/processed/lapx_merged_<time>.csv   (same columns as lapx_laptops_merged.csv)
      │  ./scripts/load-db.sh [--replace] [file]
      ▼
PostgreSQL  laptops table
```

```bash
./scripts/merge-csv.sh                 # merges every .csv in data/raw/, prints a report
./scripts/load-db.sh                   # newest merged file -> DB (upsert: known URL = new price, new URL = insert)
./scripts/load-db.sh --replace         # empty the laptops table first (also clears wishlists / recently viewed)
```

| Crawler file | Columns | Notes |
|---|---|---|
| Canada Computers | Category, Product Name, Price, Product URL | |
| Newegg / PC Canada | Item ID, Title, Price, Shipping, Product Link | same header - site comes from the URL |
| HomeGadgets | Title, Price, PageNumber, URL | Price column is unreliable; the price is read from the title ("... from $1,860.95") |

Regex code: `regex/DataValidator` (validation patterns), `pipeline/RowValidator` (applies them per row),
`regex/SpecExtractor` (spec patterns). If the backend is running while you load, refresh its search index
afterwards: restart it or `POST /api/admin/reindex`.

## Package layout (`com.lapx`)

| Package | Responsibility | Feature(s) |
|---|---|---|
| `config` | Security chain, CORS, typed `lapx.*` properties | Login / JWT |
| `security` | JWT issue/verify, auth filter, current user | Login / JWT |
| `controller` | REST endpoints (thin) | all |
| `service` | Business logic | all |
| `dto.request` / `dto.response` | API payloads (Java records) | all |
| `entity` / `repository` | JPA entities + Spring Data repositories | all |
| `engine` | `SearchEngine` facade + `Tokenizer` | |
| `engine.index` | `InvertedIndex` | Inverted indexing |
| `engine.completion` | `Trie` | Word completion |
| `engine.spellcheck` | `EditDistance`, `SpellChecker` | Spell checking |
| `engine.frequency` | `FrequencyCounter` | Frequency count |
| `engine.ranking` | `PageRanker` (max-heap) | Page ranking |
| `pipeline` | `RawCsvReader`, `RowValidator`, `MergeTool` (merge-csv.sh) | Regex validation + regex patterns on crawled CSVs |
| `importer` | `LaptopCsvDbLoader`, `ImportRunner` (load-db.sh) | Store merged CSV in the DB |
| `regex` | `DataValidator`, `SpecExtractor`, `PatternFinder`, `SpecPattern` | Regex validation, Regex patterns |
| `sorting` | `SortAlgorithms` (merge/quick sort), comparators | Sorting |
| `filter` | `LaptopSpecifications` (JPA Criteria) | Multi-criteria filtering |
| `similarity` | `FeatureExtractor`, `SimilarityMetrics` | Product similarity |
| `export` | CSV / PDF comparison exporters | Export comparison |
| `loader` | CSV import + search-engine build at startup | |
| `exception` | Error types + global handler | |

Search frequency, search history, wishlist, recently viewed and comparison live in `service`
with their own tables (see `db/migration/V1__init_schema.sql`).

## API

| Method | Path | Auth | Purpose |
|---|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | – | Returns JWT |
| GET | `/api/laptops?q&minPrice&maxPrice&minRam&minStorage&storageType&cpu&minScreen&brand&site&condition&sort&page&size` | – | Filter / sort / paginate. With `q`: laptops are found and ranked by the inverted index + page ranker; items are `{laptop, score, matchedTerms, queryTerms}` |
| GET | `/api/laptops/{id}` | – | Detail + prices from every site |
| GET | `/api/laptops/{id}/similar?limit=5` | – | Similar laptops |
| GET | `/api/search?q&page&size&sort` | – | Ranked keyword search (+ price sort) + spell suggestions |
| GET | `/api/search/autocomplete?prefix` | – | Word completion |
| GET | `/api/search/spellcheck?word` | – | Spelling alternatives |
| GET | `/api/search/frequency?word&url` | – | Word count in a URL |
| GET | `/api/search/popular` · `/api/search/count?term` | – | Most searched words · count for one word |
| POST | `/api/search/patterns` | – | Regex pattern finder over text |
| GET | `/api/compare?ids=1,2` · `/api/compare/export?ids=1,2&format=csv\|pdf` | – | Compare / export |
| GET/POST/DELETE | `/api/wishlist[/{laptopId}]` · GET `/api/wishlist/ids` | JWT | Wishlist |
| POST | `/api/admin/import?file=&replace=` · `/api/admin/reindex` | JWT | Load merged CSV · rebuild search index |
| GET/DELETE | `/api/history` | JWT | Search history |
| GET | `/api/recently-viewed` | JWT | Recently viewed |
