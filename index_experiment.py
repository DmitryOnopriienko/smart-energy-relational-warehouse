#!/usr/bin/env python3
"""
Експеримент: вплив індексів на запити сервісу smart-energy-relational-warehouse.

Створює таблицю temp_control_sensor_record за міграцією V1, заповнює її N рядками
(100 датчиків x 3 параметри, один вимір на хвилину) і вимірює час виконання запитів
репозиторію з індексами та без них (EXPLAIN ANALYZE, медіана 5 запусків після 2 прогрівних).

Запуск:  python3 index_experiment.py            # параметри підключення через PGHOST/PGPORT/PGUSER/PGDATABASE
Результат: results.json у поточному каталозі.
УВАГА: скрипт видаляє і створює таблицю temp_control_sensor_record у вказаній базі.
Використовуйте окрему порожню базу даних, а не робочу.
"""
import json
import os
import statistics
import subprocess
import sys

SIZES = [int(x) for x in os.environ.get("SIZES", "100000,1000000,10000000").split(",")]
RUNS, WARMUP = 5, 2

DDL = """
DROP TABLE IF EXISTS temp_control_sensor_record;
create table temp_control_sensor_record (
    id bigserial primary key,
    sensor_id integer not null,
    parameter varchar(64) not null,
    value double precision not null,
    timestamp timestamptz not null
);
"""
INDEXES = """
create index idx_temp_control_sensor_record_sensor_id_ts_desc
    on temp_control_sensor_record (sensor_id, timestamp desc);
create index idx_temp_control_sensor_record_timestamp
    on temp_control_sensor_record (timestamp);
"""
DROP_INDEXES = """
drop index if exists idx_temp_control_sensor_record_sensor_id_ts_desc;
drop index if exists idx_temp_control_sensor_record_timestamp;
"""
LOAD = """
INSERT INTO temp_control_sensor_record (sensor_id, parameter, value, timestamp)
SELECT (g % 100) + 1,
       (ARRAY['TEMPERATURE','HUMIDITY','CO2_CONCENTRATION'])[(g / 100) % 3 + 1],
       round((18 + 8 * random())::numeric, 2)::float8,
       TIMESTAMPTZ '2026-01-01 00:00:00+00' + (g / 300) * INTERVAL '60 seconds'
FROM generate_series(0, {n} - 1) g;
"""

# SQL, еквівалентний запитам TempControlSensorRecordRepository (after/before - строгі межі)
QUERIES = {
    "latest_by_sensor": (
        "(int, text)",
        "SELECT * FROM temp_control_sensor_record WHERE sensor_id = $1 "
        "AND ($2 IS NULL OR parameter = $2) ORDER BY timestamp DESC, id DESC LIMIT 1",
        "(42, NULL)",
    ),
    "latest_of_each_sensor": (
        "(text)",
        "SELECT DISTINCT ON (sensor_id) * FROM temp_control_sensor_record "
        "WHERE $1 IS NULL OR parameter = $1 ORDER BY sensor_id, timestamp DESC, id DESC",
        "(NULL)",
    ),
    "range_1h_all": (
        "(timestamptz, timestamptz, text, int)",
        "SELECT * FROM temp_control_sensor_record WHERE timestamp > $1 AND timestamp < $2 "
        "AND ($3 IS NULL OR parameter = $3) AND ($4 IS NULL OR sensor_id = $4) ORDER BY timestamp, id",
        "('{a}', '{b}', NULL, NULL)",
    ),
    "range_1h_one_sensor": (
        "(timestamptz, timestamptz, text, int)",
        "SELECT * FROM temp_control_sensor_record WHERE timestamp > $1 AND timestamp < $2 "
        "AND ($3 IS NULL OR parameter = $3) AND ($4 IS NULL OR sensor_id = $4) ORDER BY timestamp, id",
        "('{a}', '{b}', 'TEMPERATURE', 42)",
    ),
    "statistics_1h": (
        "(text, timestamptz, timestamptz, int)",
        "SELECT MIN(value), MAX(value), AVG(value), COUNT(*) FROM temp_control_sensor_record "
        "WHERE parameter = $1 AND timestamp > $2 AND timestamp < $3 AND ($4 IS NULL OR sensor_id = $4)",
        "('TEMPERATURE', '{a}', '{b}', NULL)",
    ),
    "highest_1h": (
        "(text, timestamptz, timestamptz, int)",
        "SELECT * FROM temp_control_sensor_record WHERE parameter = $1 AND timestamp > $2 AND timestamp < $3 "
        "AND ($4 IS NULL OR sensor_id = $4) ORDER BY value DESC, timestamp, id LIMIT 1",
        "('TEMPERATURE', '{a}', '{b}', NULL)",
    ),
    # Запропонована оптимізація (у сервісі не реалізована): обхід індексу "стрибками" по датчиках
    "latest_of_each_sensor_loose_scan": (
        "(text)",
        "WITH RECURSIVE s AS ("
        " (SELECT sensor_id FROM temp_control_sensor_record ORDER BY sensor_id LIMIT 1)"
        " UNION ALL"
        " SELECT (SELECT sensor_id FROM temp_control_sensor_record WHERE sensor_id > s.sensor_id"
        "         ORDER BY sensor_id LIMIT 1) FROM s WHERE s.sensor_id IS NOT NULL) "
        "SELECT r.* FROM s CROSS JOIN LATERAL ("
        " SELECT * FROM temp_control_sensor_record t WHERE t.sensor_id = s.sensor_id"
        " AND ($1 IS NULL OR t.parameter = $1) ORDER BY t.timestamp DESC, t.id DESC LIMIT 1) r "
        "WHERE s.sensor_id IS NOT NULL ORDER BY r.sensor_id",
        "(NULL)",
    ),
}


def psql(sql, tuples=True):
    args = ["psql", "-X", "-v", "ON_ERROR_STOP=1", "-q"] + (["-At"] if tuples else [])
    r = subprocess.run(args, input=sql, capture_output=True, text=True)
    if r.returncode != 0:
        sys.exit(r.stderr)
    return r.stdout


def scan_nodes(plan, acc):
    t = plan["Node Type"]
    if "Scan" in t or t in ("Incremental Sort", "Sort", "Gather", "Gather Merge"):
        acc.append(t + (f" [{plan['Index Name']}]" if "Index Name" in plan else ""))
    for c in plan.get("Plans", []):
        scan_nodes(c, acc)
    return acc


def measure(name, a, b):
    types, sql, args = QUERIES[name]
    args = args.format(a=a, b=b)
    script = f"PREPARE q{types} AS {sql};\n"
    script += f"EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON) EXECUTE q{args};\n" * (RUNS + WARMUP)
    out = psql(script)
    docs, buf, depth = [], "", 0
    for line in out.splitlines():
        buf += line
        depth += line.count("[") - line.count("]")
        if depth == 0 and buf.strip():
            docs.append(json.loads(buf)[0])
            buf = ""
    times = [d["Execution Time"] for d in docs[WARMUP:]]
    last = docs[-1]["Plan"]
    nodes = []
    for n in scan_nodes(last, []):
        if n not in nodes:
            nodes.append(n)
    return {
        "median_ms": round(statistics.median(times), 3),
        "min_ms": round(min(times), 3),
        "max_ms": round(max(times), 3),
        "rows": last["Actual Rows"],
        "buffers": last.get("Shared Hit Blocks", 0) + last.get("Shared Read Blocks", 0),
        "plan": nodes,
    }


results = {"server": psql("select version()").strip(), "settings": {}, "runs": []}
for s in ("shared_buffers", "work_mem", "max_parallel_workers_per_gather", "random_page_cost"):
    results["settings"][s] = psql(f"show {s}").strip()

for n in SIZES:
    print(f"N = {n}: loading", flush=True)
    psql(DDL + LOAD.format(n=n) + INDEXES + "VACUUM ANALYZE temp_control_sensor_record;")
    b = psql("select (max(timestamp) + interval '1 second')::text from temp_control_sensor_record").strip()
    a = psql(f"select (timestamptz '{b}' - interval '1 hour')::text").strip()
    sizes = psql(
        "select pg_table_size('temp_control_sensor_record'), "
        "pg_relation_size('temp_control_sensor_record_pkey'), "
        "pg_relation_size('idx_temp_control_sensor_record_sensor_id_ts_desc'), "
        "pg_relation_size('idx_temp_control_sensor_record_timestamp')"
    ).strip().split("|")
    run = {"n": n, "window": [a, b],
           "bytes": dict(zip(["table", "pkey", "idx_sensor_ts", "idx_ts"], map(int, sizes))),
           "indexed": {}, "no_index": {}}
    for q in QUERIES:
        run["indexed"][q] = measure(q, a, b)
        print("  idx  ", q, run["indexed"][q]["median_ms"], run["indexed"][q]["plan"], flush=True)
    psql(DROP_INDEXES + "ANALYZE temp_control_sensor_record;")
    for q in QUERIES:
        if q.endswith("loose_scan"):
            continue
        run["no_index"][q] = measure(q, a, b)
        print("  noidx", q, run["no_index"][q]["median_ms"], run["no_index"][q]["plan"], flush=True)
    results["runs"].append(run)
    json.dump(results, open("results.json", "w"), ensure_ascii=False, indent=1)
print("done -> results.json")
