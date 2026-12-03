# lapx-backend

Spring Boot 3 (Java 17) REST API for **LapX** — compare laptop prices across
Canada Computers, Newegg, PC Canada and HomeGadgets.

## Database

PostgreSQL on `localhost:5432`, database `lapx`, user `lapx` / password `lapx`. One-time setup:

```bash
psql postgres -c "CREATE USER lapx WITH PASSWORD 'lapx';"
psql postgres -c "CREATE DATABASE lapx OWNER lapx;"
```

On startup:
1. **Flyway** creates/updates the tables from `src/main/resources/db/migration/` (never edit an applied
   migration - add `V2__...sql` instead).
2. If `laptops` is empty, `data/lapx_laptops_merged.csv` is imported (6,587 rows). Restarts do not re-import.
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
mvn test                 # unit tests for every algorithm, the regexes and the site parsers
```

Override config with env vars `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ORIGINS`, `LAPX_CSV_PATH`.

## Crawler notes

`POST /api/admin/crawl?site=Canada Computers&maxPages=20` (JWT required). The crawler obeys robots.txt,
waits 1 s between requests, and reads XML sitemaps when a site's listing pages are built with JavaScript.
Known product URLs are updated in place (price, date); new ones are inserted.

| Site | Status (Dec 2026) |
|---|---|
| Canada Computers | Works: product URLs from `sitemap.xml`, data from schema.org JSON-LD |
| HomeGadgets | Parser written for its JSON-LD + `/laptops?page=N` listing; robots.txt allows generic crawlers |
| Newegg, PC Canada | Cloudflare bot challenge (HTTP 403) - reported as `blocked`; data comes from the CSV |

## Package layout (`com.lapx`)

| Package | Responsibility | Feature(s) |
|---|---|---|
| `config` | Security chain, CORS, typed `lapx.*` properties | Login / JWT |
| `security` | JWT issue/verify, auth filter, current user | Login / JWT |
| `controller` | REST endpoints (thin) | all |
| `service` | Business logic | all |
| `dto.request` / `dto.response` | API payloads (Java records) | all |
| `entity` / `repository` | JPA entities + Spring Data repositories | all |
| `crawler` | BFS `WebCrawler`, jsoup `HtmlParser` | Web crawler, HTML parser |
| `crawler.parser` | One `SiteParser` per retailer | Web crawler |
| `engine` | `SearchEngine` facade + `Tokenizer` | |
| `engine.index` | `InvertedIndex` | Inverted indexing |
| `engine.completion` | `Trie` | Word completion |
| `engine.spellcheck` | `EditDistance`, `SpellChecker` | Spell checking |
| `engine.frequency` | `FrequencyCounter` | Frequency count |
| `engine.ranking` | `PageRanker` (max-heap) | Page ranking |
| `regex` | `DataValidator`, `PatternFinder`, `SpecPattern` | Regex validation, Regex patterns |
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
| GET | `/api/laptops?minPrice&maxPrice&minRam&minStorage&storageType&cpu&minScreen&brand&site&condition&sort&page&size` | – | Filter / sort / paginate |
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
| GET/DELETE | `/api/history` | JWT | Search history |
| GET | `/api/recently-viewed` | JWT | Recently viewed |
| GET/POST | `/api/admin/crawl/sites` · `/api/admin/crawl?site&maxPages` | JWT | Trigger crawler |
