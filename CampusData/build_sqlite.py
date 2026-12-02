# Rebuilds locistoa.sqlite from the CSV files in this folder. Run: python build_sqlite.py
import csv, re, sqlite3, sys, os
src = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.abspath(__file__))
out = os.path.join(src, "locistoa.sqlite")
TABLES = ["people", "departments", "offices", "learning_centers", "student_orgs", "subjects",
          "buildings", "campus_lingo", "emergency_numbers", "quick_links", "schools"]
KEYS = {"people": "person_id", "departments": "name", "offices": "office_id", "learning_centers": "center_id",
        "student_orgs": "org_id", "subjects": "code", "buildings": "building_id", "campus_lingo": "term",
        "schools": "school_id"}
INT = re.compile(r"^-?\d+$"); NUM = re.compile(r"^-?\d+(\.\d+)?$")
def coltype(vals):
    v = [x for x in vals if x != ""]
    if v and all(INT.match(x) and not (len(x.lstrip("-")) > 1 and x.lstrip("-").startswith("0")) for x in v): return "INTEGER"
    if v and all(NUM.match(x) for x in v): return "REAL"
    return "TEXT"
if os.path.exists(out): os.remove(out)
db = sqlite3.connect(out)
for name in TABLES:
    rows = list(csv.reader(open(os.path.join(src, name + ".csv"), encoding="utf-8-sig", newline="")))
    head, body = rows[0], rows[1:]
    types = [coltype([r[i] for r in body]) for i in range(len(head))]
    cols = ", ".join(f'"{h}" {t}' + (" PRIMARY KEY" if KEYS.get(name) == h else "") for h, t in zip(head, types))
    db.execute(f'CREATE TABLE "{name}" ({cols})')
    conv = lambda x, t: None if x == "" else (int(x) if t == "INTEGER" else float(x) if t == "REAL" else x)
    db.executemany(f'INSERT INTO "{name}" VALUES ({",".join("?" * len(head))})',
                   [[conv(x, t) for x, t in zip(r, types)] for r in body])
db.commit(); db.execute("VACUUM"); db.close()
print("built", out)
