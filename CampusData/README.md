# LociStoa data

The campus data behind the LociStoa app, verified live from `mtu.edu` and `involvement.mtu.edu` on December 4, 2026. These are the same files the app reads across iOS (`LociStoa/`), Android (`LociStoaAndroid/`), and `CampusData/`.

## Files

| File | Rows | What it is |
|---|---|---|
| people.csv | 1,376 | Faculty and staff across MTU departments: name, title, department, office, email, direct phone (845 verified), rank, faculty flag |
| departments.csv | 114 | Each department's category and who it reports to |
| offices.csv | 29 | Campus offices for the Help tab: what to go there for, verified building/room location, hours, contact, website |
| learning_centers.csv | 18 | Tutoring and learning centers: subjects, room, hours, how to get help, booking link |
| student_orgs.csv | 284 | Active Registered Student Organizations from Involvement Link: category, description, email, website/portal, Instagram |
| subjects.csv | 46 | Course subject codes and names (MIS = Management Information Systems) |
| buildings.csv | 23 | Buildings on the app's drawn map, and what's inside each one |
| campus_lingo.csv | 4 | Campus nicknames, like MUB, and the building each one means |
| emergency_numbers.csv | 6 | Emergency and crisis numbers shown in the Help tab |
| quick_links.csv | 4 | Links on the Home screen and in More |
| schools.csv | 2 | Which email domain belongs to which school, and the sign-in and color theme it uses |
| org-logos.webp | | All 257 student org logos in one image |
| org-logos.json | | Which org's logo sits where in that image |
| locistoa.sqlite | | All 11 tables in one SQLite database, built from the CSVs. Tables are named after the files. |
| build_sqlite.py | | Rebuilds locistoa.sqlite from the CSVs |

## How the files connect

- `department` in people.csv, and `departments` in offices.csv, match `name` in departments.csv.
- `subject_codes` in learning_centers.csv match `code` in subjects.csv.
- `map_building_id` in learning_centers.csv and `building_id` in campus_lingo.csv match `building_id` in buildings.csv.
- org-logos.json lists `org_id`s in the order their logos appear in the image: 17 per row, 96 px squares.
- Where one cell holds a list, the items are separated by semicolons.

All of these links were checked on November 17, 2026. None are broken, and every ID is unique.

## Good to know

- In people.csv, a lower `rank_level` means higher up in the department, and `is_faculty` is 1 for faculty, 0 for staff.
- departments.csv has 103 departments. The app only shows the 74 that have someone in people.csv.
- The second school in schools.csv, Example University, is made up. It exists to demo a second school's colors.
- `map_x` and `map_y` in buildings.csv are positions on the app's drawn map (1000 x 710), not GPS. The live map's GPS coordinates are in the Swift code (`MTUCampusMapData.swift` on the Dev branch).
- `logo_file` in student_orgs.csv names each org's original logo file. Those single files aren't included; the app uses org-logos.webp. 11 orgs have no logo.
- The CSVs are UTF-8 and open cleanly in Google Sheets and Excel.
- locistoa.sqlite is a copy. After changing a CSV, rebuild it with `python build_sqlite.py` in this folder instead of editing it.
- The JSON files on the `directory-contacts` branch are an older version of this data.

## Keeping copies in sync

These files exist in three places: here, the Swift app, and the web prototype. Pick one place where the team makes edits, and copy changed files to the others.
