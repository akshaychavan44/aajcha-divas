"""Build app/src/main/assets/panchang.db. Usage: python build_db.py [first_year last_year]"""
import datetime as dt
import sqlite3
import sys
from pathlib import Path

from festivals import compute
from panchang import Panchang, to_ist

OUT = Path(__file__).resolve().parents[2] / "app/src/main/assets/panchang.db"


def main(first_year=2026, last_year=2036):
    p = Panchang(dt.date(first_year, 1, 1), dt.date(last_year, 12, 31))
    festivals, ekadashis = compute(p)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.unlink(missing_ok=True)
    db = sqlite3.connect(OUT)
    db.executescript("""
        CREATE TABLE day (date TEXT PRIMARY KEY, month INTEGER NOT NULL, adhik INTEGER NOT NULL,
                          tithi INTEGER NOT NULL, tithi_end TEXT NOT NULL) WITHOUT ROWID;
        CREATE TABLE festival (date TEXT NOT NULL, name TEXT NOT NULL, PRIMARY KEY (date, name)) WITHOUT ROWID;
        CREATE TABLE ekadashi (smarta TEXT PRIMARY KEY, bhagwat TEXT NOT NULL, name TEXT NOT NULL) WITHOUT ROWID;
    """)
    for d in p.days:
        if p.first <= d <= p.last:
            i = p.day_tithi(d)
            month, adhik = p.month(i)
            end = to_ist(p.starts[i + 1]).strftime("%Y-%m-%dT%H:%M")
            db.execute("INSERT INTO day VALUES (?,?,?,?,?)", (str(d), month, int(adhik), i % 30, end))
    db.executemany("INSERT INTO festival VALUES (?,?)", [(str(d), n) for d, n in festivals])
    db.executemany("INSERT INTO ekadashi VALUES (?,?,?)", [(str(s), str(b), n) for s, b, n in ekadashis])
    db.commit()
    print({t: db.execute(f"SELECT count(*) FROM {t}").fetchone()[0] for t in ("day", "festival", "ekadashi")})
    db.execute("VACUUM")
    db.close()


if __name__ == "__main__":
    main(*map(int, sys.argv[1:3]))
