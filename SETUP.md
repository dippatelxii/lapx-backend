# LapX – Complete setup guide (from zero to running)

This guide takes you from a fresh laptop to LapX running in your browser. No prior experience is needed:
follow the steps **in order** and copy-paste the commands exactly.

**What you will end up with**

```
 Browser  ──►  Frontend (React)  ──►  Backend (Java / Spring Boot)  ──►  Database (PostgreSQL)
              http://localhost:5173     http://localhost:8080             localhost:5432, database "lapx"
```

- **Database** stores ~6,500 laptop listings from 4 Canadian stores, plus users and wishlists.
- **Backend** is the server: search, filters, price comparison, login.
- **Frontend** is the website you open in the browser.

**Time needed:** about 30–45 minutes the first time (mostly downloads).

---

## Contents

1. [Install the tools](#1-install-the-tools)
2. [Download the project code](#2-download-the-project-code)
3. [Create the database](#3-create-the-database)
4. [Put the laptop data into the database](#4-put-the-laptop-data-into-the-database)
5. [Start the backend](#5-start-the-backend)
6. [Start the frontend](#6-start-the-frontend)
7. [Try it out](#7-try-it-out)
8. [Every day after this: start and stop](#8-every-day-after-this-start-and-stop)
9. [Loading new crawled data later](#9-loading-new-crawled-data-later)
10. [Starting over with a clean database](#10-starting-over-with-a-clean-database)
11. [Troubleshooting](#11-troubleshooting)

### How to read the commands

- A **terminal** is the window where you type commands.
  - **macOS:** press `Cmd + Space`, type `Terminal`, press Enter.
  - **Windows:** use **Git Bash** (installed in step 1). Start menu → type `Git Bash` → open it.
    Use Git Bash for every command in this guide unless it says otherwise.
- Type (or paste) each command and press **Enter**. Wait until it finishes before typing the next one.
- Lines starting with `#` are comments; you don't type them.
- When a step says **"Check"**, run that command to confirm the step worked before moving on.

---

## 1. Install the tools

You need 5 programs. Install them once.

| Tool | Version | What it is for |
|---|---|---|
| Git | any recent | downloads the code (and gives Windows users "Git Bash") |
| Java JDK | **17 or 21** | runs the backend |
| Maven | 3.9 or newer | builds the backend |
| PostgreSQL | 14 or newer | the database |
| Node.js | **22 LTS** (or 20.19+) | runs the frontend |

### macOS

1. Install **Homebrew** (a tool installer). Paste this into Terminal and follow what it prints:

   ```bash
   /bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"
   ```

   At the end it may print **"Next steps"** with two or three commands (starting with `echo` / `eval`).
   Copy-paste and run those too, then close and reopen Terminal.

2. Install everything:

   ```bash
   brew install git openjdk@17 maven postgresql@16 node@22
   ```

3. Make Java 17 and Node 22 the default (copy all 3 lines):

   ```bash
   echo 'export PATH="$(brew --prefix openjdk@17)/bin:$(brew --prefix node@22)/bin:$(brew --prefix postgresql@16)/bin:$PATH"' >> ~/.zshrc
   echo 'export JAVA_HOME="$(brew --prefix openjdk@17)"' >> ~/.zshrc
   source ~/.zshrc
   ```

4. Start PostgreSQL, and make it start automatically with the laptop:

   ```bash
   brew services start postgresql@16
   ```

### Windows

Download and run each installer, clicking **Next** with the default options unless noted:

1. **Git** – https://git-scm.com/download/win
   (this also installs **Git Bash**, which you will use for all commands).
2. **Java JDK 17** – https://adoptium.net/temurin/releases/?version=17
   choose *Windows, x64, JDK, .msi*. On the "Custom Setup" screen, enable
   **"Set JAVA_HOME variable"** and **"Add to PATH"**.
3. **Maven** – https://maven.apache.org/download.cgi → download the **Binary zip archive**.
   - Unzip it to `C:\maven` (so that `C:\maven\bin\mvn.cmd` exists).
   - Start menu → type **"environment variables"** → *Edit the system environment variables* →
     **Environment Variables…** → under *User variables* select **Path** → **Edit** → **New** →
     type `C:\maven\bin` → OK, OK, OK.
4. **PostgreSQL 16** – https://www.postgresql.org/download/windows/ → "Download the installer".
   - When it asks for a **password for the `postgres` user**, choose one and **write it down**
     (you need it in step 3).
   - Keep the port as **5432**.
   - At the end, you can untick "Stack Builder".
   - Add PostgreSQL's tools to Path the same way as Maven: add `C:\Program Files\PostgreSQL\16\bin`.
5. **Node.js 22 LTS** – https://nodejs.org → download the **LTS** installer.

**Close Git Bash and open it again** after installing, so it sees the new programs.

### Check (both macOS and Windows)

Run each line; each should print a version number, not "command not found":

```bash
git --version
java -version        # must say 17 (or 21)
mvn -v               # "Apache Maven 3.9..." and "Java version: 17..."
psql --version
node -v              # v22... (or v20.19+)
npm -v
```

If one fails, see [Troubleshooting](#11-troubleshooting).

---

## 2. Download the project code

The project is two repositories: **lapx-backend** and **lapx-frontend**. Put them side by side in one folder.

```bash
# go to your home folder and make a folder for the project
cd ~
mkdir lapx
cd lapx

# download both parts
git clone https://github.com/dippatelxii/lapx-backend.git
git clone https://github.com/dippatelxii/lapx-frontend.git

# the latest backend code is on the "initial-setup" branch
cd lapx-backend
git checkout initial-setup
cd ..
```

> If `git clone` asks you to log in, the repositories are private: ask the owner to add your
> GitHub account as a collaborator, then try again.

**Check:** `ls` should show `lapx-backend  lapx-frontend`.

---

## 3. Create the database

The backend expects a PostgreSQL database called **`lapx`**, owned by a user **`lapx`** with password **`lapx`**.
(The *tables* inside it are created automatically later — you only create the empty database here.)

### macOS

```bash
psql postgres -c "CREATE USER lapx WITH PASSWORD 'lapx';"
psql postgres -c "CREATE DATABASE lapx OWNER lapx;"
```

### Windows (Git Bash)

You will be asked for the `postgres` password you wrote down while installing PostgreSQL:

```bash
psql -U postgres -h localhost -c "CREATE USER lapx WITH PASSWORD 'lapx';"
psql -U postgres -h localhost -c "CREATE DATABASE lapx OWNER lapx;"
```

> Each command should answer `CREATE ROLE` / `CREATE DATABASE`.
> If it says **"already exists"**, that's fine — it was created before.

**Check** (password is `lapx` if asked):

```bash
psql -h localhost -U lapx -d lapx -c "SELECT 'database works' AS status;"
```

It should print a small table with `database works`.

---

## 4. Put the laptop data into the database

The crawled data is already inside the project, in `lapx-backend/data/raw/` – one CSV file per store:

| File | Store |
|---|---|
| `canada_computers_laptops.csv` | Canada Computers |
| `Newegg_Laptops_….csv` | Newegg |
| `PCCanada_All_Laptops_….csv` | PC Canada |
| `HomeGadgets_All_Laptops_….csv` | HomeGadgets |

Getting it into the database takes **two commands**:

```
data/raw/*.csv ──(4a) merge-csv.sh──► data/processed/lapx_merged_<date>.csv ──(4b) load-db.sh──► database
```

All commands below are run **inside the `lapx-backend` folder**:

```bash
cd ~/lapx/lapx-backend
```

### 4a. Merge and clean the 4 files

```bash
./scripts/merge-csv.sh
```

What it does:
- checks every row (bad rows are set aside in a `_rejected.csv` file with the reason),
- reads the specs (brand, CPU, RAM, storage, screen…) out of each product title,
- recognises **the same laptop sold at different stores** (by manufacturer part number and specs),
  so the website can show every store's price side by side.

> **The first run takes 3–10 minutes**: it prints `Building backend...` and downloads Java libraries.
> Later runs take seconds.

At the end it prints a report like:

```
======================== LapX CSV merge ========================
Site                 read  merged  rejected  duplicates
Canada Computers      368     364         4           0
HomeGadgets          1588    1569        19           0
Newegg               1904    1883        11          10
PC Canada            2757    2755         2           0
...
Laptops sold on 2+ sites: 522 groups

Merged CSV:   data/processed/lapx_merged_20261207_200628.csv
Next: ./scripts/load-db.sh data/processed/lapx_merged_20261207_200628.csv
```

### 4b. Load the merged file into the database

```bash
./scripts/load-db.sh
```

With no file name it loads the **newest** file in `data/processed/`. This is also the moment the
**tables are created** in the `lapx` database (by a tool called Flyway).

You should see:

```
==================== LapX database load ====================
Mode:          upsert
Rows in file:  6571
Inserted:      6571
...
Laptops in DB: 6571
```

**Check:**

```bash
psql -h localhost -U lapx -d lapx -c "SELECT source_site, COUNT(*) FROM laptops GROUP BY source_site;"
```

You should see the 4 stores with their counts (about 6,571 rows in total).

> **Skipped this step by accident?** No problem: when the backend starts with an empty database it
> imports `data/lapx_laptops_merged.csv` (a ready-made copy of the merged data) automatically.

---

## 5. Start the backend

Still in `lapx-backend`:

```bash
cd ~/lapx/lapx-backend
mvn spring-boot:run
```

Wait until the output stops scrolling and the last lines look like this (the first start takes longer):

```
... Started LapxApplication in 6.2 seconds
... Search engine built: 6571 documents, ...
... Search engine built
```

**Leave this terminal window open** – closing it stops the backend.

**Check:** open http://localhost:8080/api/laptops?size=1 in your browser.
You should see text starting with `{"content":[{"id":...`.

---

## 6. Start the frontend

Open a **second** terminal window (the backend keeps running in the first one):

```bash
cd ~/lapx/lapx-frontend
npm install          # only needed the first time (and after pulling new code); takes 1–2 minutes
npm run dev
```

You should see:

```
  VITE v8.x  ready in 300 ms
  ➜  Local:   http://localhost:5173/
```

**Leave this window open too.**

Open **http://localhost:5173** in your browser. 🎉

> No configuration file is needed: the frontend automatically sends its requests to the backend on port 8080.

---

## 7. Try it out

| Try | Where |
|---|---|
| Search with autocomplete, e.g. `thinkpad t14` | search bar on the home page |
| Filters (price, processor, brand, retailer, RAM…) and sorting | **Browse** |
| Prices from every store for one laptop | open any laptop → **Where to buy**. Good examples sold at all 4 stores: search `ThinkPad T14 Gen 5`, `ThinkPad T16 Gen 5`, `ThinkPad X1 14 OLED`, `ThinkPad P16s Gen 4` |
| Compare two laptops, export CSV/PDF | tick **Compare** on two cards → **Compare now** |
| Account, wishlist (♥), search history | **Sign up** (top right) – any email + password, it's stored only in your local database |
| Word frequency / search frequency tools | avatar menu → **Tools** (after signing in) |

---

## 8. Every day after this: start and stop

You do **not** repeat steps 1–4. To use the project again:

1. Make sure PostgreSQL is running
   - macOS: it starts automatically (`brew services start postgresql@16` if not).
   - Windows: it starts automatically with Windows.
2. Terminal 1:
   ```bash
   cd ~/lapx/lapx-backend
   mvn spring-boot:run
   ```
3. Terminal 2:
   ```bash
   cd ~/lapx/lapx-frontend
   npm run dev
   ```
4. Open http://localhost:5173

**To stop:** click into each terminal and press `Ctrl + C`.

**To get the latest code** from GitHub (then restart both):

```bash
cd ~/lapx/lapx-backend  && git pull
cd ~/lapx/lapx-frontend && git pull && npm install
```

---

## 9. Loading new crawled data later

When there are new crawler CSV files:

1. Copy them into `lapx-backend/data/raw/` (you can delete the older file of the same store).
2. Run:
   ```bash
   cd ~/lapx/lapx-backend
   ./scripts/merge-csv.sh
   ./scripts/load-db.sh
   ```
   `load-db.sh` **updates** the database: laptops already there get the new price, new laptops are added,
   and users / wishlists are kept.
3. Restart the backend (`Ctrl + C`, then `mvn spring-boot:run`) so search uses the new data.

---

## 10. Starting over with a clean database

**Reload only the laptops** (this also empties wishlists and "recently viewed", because they point to laptops):

```bash
cd ~/lapx/lapx-backend
./scripts/load-db.sh --replace
```

**Delete everything** (laptops, users, wishlists, search counts) and rebuild:

```bash
# macOS
psql postgres -c "DROP DATABASE lapx;"
psql postgres -c "CREATE DATABASE lapx OWNER lapx;"

# Windows (Git Bash)
psql -U postgres -h localhost -c "DROP DATABASE lapx;"
psql -U postgres -h localhost -c "CREATE DATABASE lapx OWNER lapx;"
```

Stop the backend first (it holds a connection to the database). Then repeat [step 4](#4-put-the-laptop-data-into-the-database)
and [step 5](#5-start-the-backend).

---

## 11. Troubleshooting

| Problem | Fix |
|---|---|
| `command not found: mvn` / `java` / `psql` / `node` | The program is not on your PATH. **macOS:** re-run step 1.3 and open a new Terminal. **Windows:** re-check the Path entries from step 1, then close and reopen Git Bash. |
| `java -version` shows 8 or 11 | Install JDK 17 (step 1). On macOS re-run step 1.3. On Windows, move the JDK 17 entry to the top of **Path** and set `JAVA_HOME` to the JDK 17 folder. |
| `./scripts/merge-csv.sh: Permission denied` | Run `chmod +x scripts/*.sh` once, then try again. |
| Windows: `./scripts/...` does nothing or opens a text editor | You're in Command Prompt / PowerShell. Use **Git Bash**. |
| `psql: error: connection to server ... failed: Connection refused` | PostgreSQL is not running. **macOS:** `brew services start postgresql@16`. **Windows:** Start menu → *Services* → find `postgresql-x64-16` → Start. |
| `password authentication failed for user "lapx"` | Step 3 didn't complete. Run the two `CREATE` commands again. If the user exists with another password: `psql postgres -c "ALTER USER lapx WITH PASSWORD 'lapx';"` (Windows: `psql -U postgres -h localhost -c "..."`). |
| `database "lapx" does not exist` | Run the `CREATE DATABASE` command from step 3. |
| macOS: `psql: error: ... database "<your name>" does not exist` | Always include `-d lapx` (or `postgres` as in step 3) in the command. |
| Backend: `Port 8080 was already in use` | Another backend is still running. Close that terminal, or find it: macOS `lsof -i :8080`, then `kill <PID>`. |
| Frontend: `Port 5173 is in use` | Vite picks the next port (5174) automatically – open the URL it prints. |
| Website loads but shows no laptops / "Network Error" | The backend is not running or not finished starting. Check terminal 1 shows `Started LapxApplication`, and that http://localhost:8080/api/laptops?size=1 works. |
| `npm install` fails with an engine / version error | Node is too old. Install Node 22 LTS (step 1) and reopen the terminal. |
| `mvn` fails with `Could not resolve dependencies` / timeouts | The first build needs internet. Check your connection and run the command again. |
| Laptops show the old data after loading new CSVs | Restart the backend (search index is built when it starts). |
| Everything is broken and you want a fresh start | Follow [step 10](#10-starting-over-with-a-clean-database) ("Delete everything"). |

### Settings you might want to change (optional)

The backend reads these from environment variables; the defaults match this guide, so normally you change nothing.

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/lapx` | database address |
| `DB_USERNAME` / `DB_PASSWORD` | `lapx` / `lapx` | database login |
| `JWT_SECRET` | a dev-only key | key that signs login tokens (set a long random one if you deploy) |
| `CORS_ORIGINS` | `http://localhost:5173` | the website address allowed to call the backend |

Example (macOS / Git Bash): `DB_PASSWORD=secret mvn spring-boot:run`

For details on the code itself, see [README.md](README.md) (backend) and the frontend's `README.md`.
