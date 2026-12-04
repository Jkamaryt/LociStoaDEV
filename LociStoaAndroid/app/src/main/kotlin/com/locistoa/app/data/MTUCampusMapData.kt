package com.locistoa.app.data

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class MTULocationCategory(val rawValue: String) {
    ALL("All Campus"),
    LEARNING_CENTERS("Learning Centers"),
    FACULTY_OFFICES("Faculty Offices"),
    STUDENT_SUPPORT("Student Support"),
    TRANSIT_DINING("Dining & Shuttle");

    val tintColor: Color
        get() = when (this) {
            ALL -> Color(0xFF734FC2)
            LEARNING_CENTERS -> Color(0xFFE0751F)
            FACULTY_OFFICES -> Color(0xFF734FC2)
            STUDENT_SUPPORT -> Color(0xFF219487)
            TRANSIT_DINING -> Color(0xFF2E70D1)
        }
}

enum class MTURoomKind(val rawValue: String) {
    FACULTY_OFFICE("Faculty Office"),
    DEPARTMENT_HUB("Dept / Advising"),
    LEARNING_LAB("Lab / Classroom"),
    STUDENT_SUPPORT("Student Service"),
    CAMPUS_AMENITY("Commons / Event");

    val color: Color
        get() = when (this) {
            FACULTY_OFFICE -> Color(0xFF734FC2)   // Purple
            DEPARTMENT_HUB -> Color(0xFF1F7AD6)   // Blue
            LEARNING_LAB -> Color(0xFFE0751A)     // Amber
            STUDENT_SUPPORT -> Color(0xFF1F9973)  // Emerald
            CAMPUS_AMENITY -> Color(0xFFC7428A)   // Magenta
        }
}

data class NormalizedPoint(val x: Float, val y: Float)

data class NormalizedRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) {
    val midX: Float get() = x + width / 2f
    val midY: Float get() = y + height / 2f
}

data class MTUFloorEntryPortal(
    val id: String,
    val label: String,
    val shortLabel: String,
    val iconKey: String,
    val point: NormalizedPoint,
    val referenceNote: String
)

enum class MTUFloorLandmarkKind(val rawValue: String) {
    ELEVATOR("Elevator"),
    STAIRS("Stairs"),
    RESTROOM("Restrooms"),
    WATER("Water Station"),
    SKYWALK("Skywalk / Tunnel"),
    ENTRANCE("Main Entrance"),
    LOUNGE("Study Lounge");

    val tint: Color
        get() = when (this) {
            ELEVATOR -> Color(0xFF734FC2)
            STAIRS -> Color(0xFF596175)
            RESTROOM -> Color(0xFF2985C7)
            WATER -> Color(0xFF1AA6D9)
            SKYWALK -> Color(0xFF387AEB)
            ENTRANCE -> Color(0xFF249E61)
            LOUNGE -> Color(0xFFD97A29)
        }
}

data class MTUFloorLandmark(
    val id: String,
    val title: String,
    val kind: MTUFloorLandmarkKind,
    val point: NormalizedPoint
)

data class MTUFloorRoom(
    val id: String,
    val roomNumber: String,
    val title: String,
    val subtitle: String,
    val roleBadge: String,
    val officeHours: String,
    val phone: String,
    val email: String,
    val rect: NormalizedRect,
    val doorwayPoint: NormalizedPoint
) {
    val kind: MTURoomKind
        get() {
            val lowerBadge = roleBadge.lowercase()
            val lowerTitle = title.lowercase()
            val lowerSub = subtitle.lowercase()
            return when {
                lowerBadge.contains("advisor") || lowerBadge.contains("chair") || lowerBadge.contains("dean") || lowerBadge.contains("director") || lowerTitle.contains("dept") -> MTURoomKind.DEPARTMENT_HUB
                lowerBadge.contains("learning") || lowerBadge.contains("classroom") || lowerBadge.contains("lab") || lowerBadge.contains("makerspace") || lowerBadge.contains("study") || lowerBadge.contains("quiet") || lowerSub.contains("lab") || lowerSub.contains("classroom") -> MTURoomKind.LEARNING_LAB
                lowerBadge.contains("support") || lowerBadge.contains("financial") || lowerBadge.contains("career") || lowerBadge.contains("health") || lowerBadge.contains("it ") || lowerBadge.contains("parking") || lowerBadge.contains("international") || lowerBadge.contains("grad") || lowerBadge.contains("housing") || lowerBadge.contains("safety") || lowerBadge.contains("admissions") || lowerBadge.contains("hr") || lowerBadge.contains("disability") || lowerBadge.contains("registrar") -> MTURoomKind.STUDENT_SUPPORT
                lowerBadge.contains("winter") || lowerBadge.contains("event") || lowerBadge.contains("dining") || lowerBadge.contains("store") || lowerBadge.contains("athletics") || lowerBadge.contains("library") -> MTURoomKind.CAMPUS_AMENITY
                else -> MTURoomKind.FACULTY_OFFICE
            }
        }

    val wingName: String
        get() = when {
            rect.midX < 0.36f -> "West Wing"
            rect.midX > 0.55f -> "East Wing"
            else -> "Central Core"
        }

    val relativeReferenceText: String
        get() {
            val verticalZone = when {
                rect.midY < 0.30f -> "North End (near North Stairwell)"
                rect.midY < 0.62f -> "Mid-Corridor (across from Central Core & Restrooms)"
                else -> "South End (near Main Elevator & Lobby)"
            }
            return "$wingName • $verticalZone"
        }
}

data class RouteSummaryInfo(
    val distanceFeet: Int,
    val seconds: Int,
    val steps: List<String>
)

data class MTUFloorLevel(
    val levelCode: String,
    val levelTitle: String,
    val elevatorPoint: NormalizedPoint,
    val hallwaySpineX: Float,
    val rooms: List<MTUFloorRoom>
) {
    val westHallwaySpineX: Float get() = 0.36f
    val northCrossHallY: Float get() = 0.22f
    val southCrossHallY: Float get() = 0.78f

    fun entryPortals(building: MTUBuilding): List<MTUFloorEntryPortal> {
        val portals = mutableListOf(
            MTUFloorEntryPortal(
                id = "elevator",
                label = "Central Elevator",
                shortLabel = "Elevator",
                iconKey = "elevator",
                point = elevatorPoint,
                referenceNote = "South-Central Core Elevator Bank"
            ),
            MTUFloorEntryPortal(
                id = "north-stairs",
                label = "North Stairwell",
                shortLabel = "N. Stairs",
                iconKey = "stairs",
                point = NormalizedPoint(0.45f, 0.16f),
                referenceNote = "North Core Stairwell by Restrooms"
            )
        )

        if (levelCode == "1F" || levelCode == "GF") {
            portals.add(
                0,
                MTUFloorEntryPortal(
                    id = "main-entrance",
                    label = "Main Entrance Doors",
                    shortLabel = "Main Door",
                    iconKey = "door",
                    point = NormalizedPoint(0.46f, 0.89f),
                    referenceNote = "South Main Plaza Entrance (${building.southReference})"
                )
            )
        }

        if (building.hasSkywalkAccess && (levelCode == "1F" || levelCode == "2F")) {
            portals.add(
                MTUFloorEntryPortal(
                    id = "skywalk-portal",
                    label = "Heated Skywalk / Tunnel",
                    shortLabel = "Skywalk",
                    iconKey = "snowflake",
                    point = NormalizedPoint(0.10f, 0.50f),
                    referenceNote = "Indoor Heated Connector (${building.westReference})"
                )
            )
        }

        return portals
    }

    fun landmarks(building: MTUBuilding): List<MTUFloorLandmark> {
        val items = mutableListOf(
            MTUFloorLandmark(id = "lm-stairs-n", title = "N. Stairs", kind = MTUFloorLandmarkKind.STAIRS, point = NormalizedPoint(0.455f, 0.16f)),
            MTUFloorLandmark(id = "lm-rest", title = "Restrooms", kind = MTUFloorLandmarkKind.RESTROOM, point = NormalizedPoint(0.455f, 0.36f)),
            MTUFloorLandmark(id = "lm-water", title = "Water", kind = MTUFloorLandmarkKind.WATER, point = NormalizedPoint(0.455f, 0.52f)),
            MTUFloorLandmark(id = "lm-elev", title = "Elevator", kind = MTUFloorLandmarkKind.ELEVATOR, point = NormalizedPoint(elevatorPoint.x, min(0.70f, elevatorPoint.y)))
        )
        if (levelCode == "1F" || levelCode == "GF") {
            items.add(MTUFloorLandmark(id = "lm-door", title = "Main Entry", kind = MTUFloorLandmarkKind.ENTRANCE, point = NormalizedPoint(0.455f, 0.87f)))
        } else {
            items.add(MTUFloorLandmark(id = "lm-stairs-s", title = "S. Stairs", kind = MTUFloorLandmarkKind.STAIRS, point = NormalizedPoint(0.455f, 0.86f)))
        }
        if (building.hasSkywalkAccess && (levelCode == "1F" || levelCode == "2F")) {
            items.add(MTUFloorLandmark(id = "lm-sky", title = "Skywalk", kind = MTUFloorLandmarkKind.SKYWALK, point = NormalizedPoint(0.11f, 0.50f)))
        }
        return items
    }

    fun routeWaypoints(from: MTUFloorEntryPortal, to: MTUFloorRoom): List<NormalizedPoint> {
        val start = from.point
        val end = to.doorwayPoint
        val targetSpineX = if (end.x <= 0.43f) westHallwaySpineX else hallwaySpineX

        val pts = mutableListOf(start)

        if (start.x < 0.20f) {
            val entryCorridorPt = NormalizedPoint(westHallwaySpineX, start.y)
            pts.add(entryCorridorPt)
            if (abs(targetSpineX - westHallwaySpineX) > 0.04f) {
                val crossY = if (end.y < 0.50f) northCrossHallY else southCrossHallY
                pts.add(NormalizedPoint(westHallwaySpineX, crossY))
                pts.add(NormalizedPoint(targetSpineX, crossY))
            }
            pts.add(NormalizedPoint(targetSpineX, end.y))
            pts.add(end)
            return pts
        }

        val crossY = if (abs(start.y - northCrossHallY) < abs(start.y - southCrossHallY)) {
            northCrossHallY
        } else {
            southCrossHallY
        }

        if (abs(start.y - crossY) > 0.015f) {
            pts.add(NormalizedPoint(start.x, crossY))
        }
        pts.add(NormalizedPoint(targetSpineX, crossY))
        pts.add(NormalizedPoint(targetSpineX, end.y))
        pts.add(end)
        return pts
    }

    fun routeSummary(from: MTUFloorEntryPortal, to: MTUFloorRoom): RouteSummaryInfo {
        val pts = routeWaypoints(from, to)
        var totalNormDist = 0f
        for (i in 1 until pts.size) {
            val dx = pts[i].x - pts[i - 1].x
            val dy = pts[i].y - pts[i - 1].y
            totalNormDist += hypot(dx, dy)
        }
        val feet = max(35, (totalNormDist * 210f).roundToInt())
        val seconds = max(10, (feet / 4.2).roundToInt())

        val steps = mutableListOf<String>()
        if (levelCode != "1F" && levelCode != "GF" && from.id == "elevator") {
            val floorPrefix = levelTitle.split("•").firstOrNull()?.trim() ?: levelCode
            steps.add("Take Central Elevator or Stairs up to $levelCode ($floorPrefix)")
        } else {
            steps.add("Start at ${from.label} (${from.referenceNote})")
        }

        val corridorSide = if (to.doorwayPoint.x <= 0.43f) "West Corridor" else "East Main Corridor"
        val heading = if (to.doorwayPoint.y < from.point.y) "North" else "South"
        val passLandmark = if (to.doorwayPoint.y < 0.42f) "past Central Restrooms" else "along Main Hallway"
        steps.add("Walk $heading down $corridorSide ($feet ft) $passLandmark")

        val doorSide = if (to.rect.midX > to.doorwayPoint.x) "on your Right (East Wall)" else "on your Left (West Wall)"
        steps.add("Arrive at ${to.roomNumber} (${to.title}) $doorSide")

        return RouteSummaryInfo(distanceFeet = feet, seconds = seconds, steps = steps)
    }
}

data class LatLngCoord(val latitude: Double, val longitude: Double)

data class MTUBuilding(
    val id: String,
    val name: String,
    val shortName: String,
    val buildingNumber: Int,
    val category: MTULocationCategory,
    val latitude: Double,
    val longitude: Double,
    val primaryHighlight: String,
    val secondaryHighlight: String,
    val openHoursText: String,
    val isOpenNow: Boolean,
    val walkMinutesOutdoor: Int,
    val walkMinutesIndoor: Int,
    val hasSkywalkAccess: Boolean,
    val skywalkRouteSummary: String,
    val phone: String,
    val email: String,
    val officialURL: String,
    val matchingOfficePrefixes: List<String>,
    val floors: List<MTUFloorLevel>
) {
    val coordinate: LatLngCoord get() = LatLngCoord(latitude, longitude)

    val northReference: String
        get() = when (id) {
            "rekhi" -> "Campus Mall, EERC (#7) & Library (#17)"
            "admin" -> "Academic Office Bldg (#5) & College Ave"
            "library" -> "EERC (#7), H-STEM (#114) & Chem Sci (#19)"
            "eerc" -> "Dow Building (#8) & US-41 Overpass to GLRC"
            "mub" -> "ME-EM Tower (#20), Chem Sci (#19) & US-41"
            "glrc" -> "Portage Lake Waterway & R/V Agassiz Dock"
            "aob" -> "Portage Lake Overlook & West College Ave"
            "wads" -> "US-41 / Townsend Dr & Walker Lawn (#11)"
            "mcallister" -> "Administration Bldg (#1) & College Ave"
            "sdc" -> "MacInnes Drive, Lot 24 & Forestry (#18)"
            "hillside" -> "Fisher Hall (#15) & US-41 / Townsend Dr"
            "meese" -> "US-41 / College Ave & Portage Waterway"
            "lakeshore" -> "Portage Lake Waterfront Dock & Bridge View"
            "fisher" -> "Dillman Hall (#14), M&M (#12) & Campus Mall"
            "dillman" -> "Dow Building (#8) & US-41 North Walk"
            "meem" -> "ROTC (#6) & US-41 Overlook"
            "dow" -> "US-41 Pedestrian Overpass & GLRC (#102)"
            "chemsci" -> "US-41 Corridor & Portage Overlook"
            "hstem" -> "Chemical Sciences (#19) North Wing"
            "mm" -> "US-41 East Corridor & Portage Waterway"
            "walker" -> "Douglass Houghton Hall (#31) & Broomball Rinks"
            "rozsa" -> "Walker Lawn & East US-41 Entrance"
            "dhh" -> "US-41 & Portage Lake Shoreline"
            "noblet" -> "Hillside Place (#38) & Townsend Drive"
            "mcnair" -> "Wadsworth Hall (#32) & Cliff Drive"
            "wellness" -> "Academic Office Bldg (#5) & ROTC (#6)"
            else -> "Portage Lake / North Campus"
        }

    val southReference: String
        get() = when (id) {
            "rekhi" -> "Townsend Drive & Hillside Place (#38)"
            "admin" -> "McAllister Welcome Center (#97) & Townsend Dr"
            "library" -> "Townsend Drive & Rekhi Hall Plaza"
            "eerc" -> "Rekhi Hall (#28) & Fisher Hall (#15)"
            "mub" -> "Campus Mall West Plaza & Townsend Dr"
            "glrc" -> "US-41 Pedestrian Overpass to Dow (#8)"
            "aob" -> "Administration Bldg (#1) & Hamawand Wellness (#3)"
            "wads" -> "Cliff Drive & West/East McNair Halls (#40)"
            "mcallister" -> "7th Street & South Campus Entry"
            "sdc" -> "Kearly Stadium, Sherman Field & Gates Tennis"
            "hillside" -> "Noblet Forestry (#18) & MacInnes Drive"
            "meese" -> "Administration Bldg (#1) & West 7th St"
            "lakeshore" -> "Shelden Ave & Downtown Houghton"
            "fisher" -> "Townsend Drive & Alumni Way"
            "dillman" -> "Fisher Hall (#15) & Campus Mall"
            "meem" -> "Memorial Union Building (#34)"
            "dow" -> "EERC (#7) & Dillman Hall (#14)"
            "chemsci" -> "H-STEM Complex (#114) & Library Mall"
            "hstem" -> "Van Pelt and Opie Library (#17)"
            "mm" -> "DHH (#31) & Walker Lawn Broomball Rinks"
            "walker" -> "Townsend Drive & Wadsworth Hall (#32)"
            "rozsa" -> "East Hall & Cliff Drive"
            "dhh" -> "Walker Lawn Broomball Rinks & Walker (#11)"
            "noblet" -> "Student Development Complex (#24) & Ski Trails"
            "mcnair" -> "South Woods & Upper Cliff Drive"
            "wellness" -> "McAllister Welcome Center (#97)"
            else -> "Townsend Drive Main Corridor"
        }

    val westReference: String
        get() = when (id) {
            "rekhi" -> "Van Pelt and Opie Library (#17)"
            "admin" -> "Harold Meese Center (#4) & West Entry"
            "library" -> "Memorial Union Building (#34) & Husky Statue"
            "eerc" -> "H-STEM Complex (#114) & Chem Sci (#19)"
            "mub" -> "Hamawand Wellness (#3) & Admin (#1)"
            "glrc" -> "Lakeshore Center (#100) Waterfront Trail"
            "aob" -> "Harold Meese Center (#4)"
            "wads" -> "Hillside Place (#38) & Fisher Hall (#15)"
            "mcallister" -> "Administration Bldg (#1) & 7th St"
            "sdc" -> "U. J. Noblet Forestry Building (#18)"
            "hillside" -> "MacInnes Drive & Lot 10"
            "meese" -> "West College Ave Gateway"
            "lakeshore" -> "Portage Lift Bridge & Downtown Houghton"
            "fisher" -> "Kanwal and Ann Rekhi Hall (#28 • Skywalk)"
            "dillman" -> "Electrical Energy Resources Center (#7)"
            "meem" -> "ROTC Building (#6) & AOB (#5)"
            "dow" -> "Chem Sci (#19) & EERC (#7)"
            "chemsci" -> "R. L. Smith ME-EM Building (#20)"
            "hstem" -> "ME-EM (#20) & MUB Plaza (#34)"
            "mm" -> "Dillman Hall (#14) & Dow (#8)"
            "walker" -> "Fisher Hall (#15) & Alumni Way"
            "rozsa" -> "Walker Arts & Humanities Center (#11)"
            "dhh" -> "Minerals & Materials M&M (#12)"
            "noblet" -> "MacInnes Drive & Lot 22"
            "mcnair" -> "Wadsworth Hall (#32)"
            "wellness" -> "Administration Building (#1)"
            else -> "West Campus Core"
        }

    val eastReference: String
        get() = when (id) {
            "rekhi" -> "Fisher Hall (#15 • Skywalk Bridge)"
            "admin" -> "Hamawand Wellness (#3) & MUB (#34)"
            "library" -> "Kanwal and Ann Rekhi Hall (#28)"
            "eerc" -> "Grover C. Dillman Hall (#14)"
            "mub" -> "Husky Statue Plaza & Van Pelt Library (#17)"
            "glrc" -> "U.S. Coast Guard Boathouse & Prince's Point"
            "aob" -> "ROTC (#6) & ME-EM Tower (#20)"
            "wads" -> "McNair Halls (#40) & East Hall"
            "mcallister" -> "Memorial Union Building (#34)"
            "sdc" -> "John MacInnes Ice Arena & Kearly Stadium"
            "hillside" -> "Wadsworth Hall (#32)"
            "meese" -> "Academic Office Bldg (#5) & Admin (#1)"
            "lakeshore" -> "Great Lakes Research Center (#102)"
            "fisher" -> "Alumni Way, DHH (#31) & Walker Lawn"
            "dillman" -> "Minerals & Materials M&M (#12)"
            "meem" -> "Chemical Sciences & Engineering (#19)"
            "dow" -> "Minerals & Materials M&M (#12)"
            "chemsci" -> "EERC (#7) & Dow Building (#8)"
            "hstem" -> "Electrical Energy Resources Center (#7)"
            "mm" -> "Douglass Houghton Hall (#31)"
            "walker" -> "Rozsa Center for the Performing Arts (#10)"
            "rozsa" -> "East Hall & Lot 9"
            "dhh" -> "Rozsa Center (#10)"
            "noblet" -> "SDC (#24) & Forestry Greenhouse"
            "mcnair" -> "Upper Cliff Drive Woods"
            "wellness" -> "Memorial Union Building (#34)"
            else -> "East Campus Core"
        }

    val relativeCampusDescription: String
        get() = "Bldg #$buildingNumber • West: $westReference • East: $eastReference"
}

data class MTUCampusLandmark(
    val id: String,
    val name: String,
    val subtitle: String,
    val coordinate: LatLngCoord
)

data class MTUSkywalkSegment(
    val id: String,
    val title: String,
    val fromCoord: LatLngCoord,
    val toCoord: LatLngCoord
)

data class MTUShuttleStop(
    val id: String,
    val name: String,
    val routeName: String,
    val etaMinutes: Int,
    val coordinate: LatLngCoord
)

data class BuildingRoomMatch(
    val building: MTUBuilding,
    val floorCode: String?,
    val room: MTUFloorRoom?
)

object MTUCampusData {
    val campusCenter = LatLngCoord(latitude = 47.1185, longitude = -88.5468)

    val campusLandmarks: List<MTUCampusLandmark> = listOf(
        MTUCampusLandmark(
            id = "husky-plaza",
            name = "The Husky Statue Plaza",
            subtitle = "Iconic Bronze Husky on Baraga Sandstone • Campus Mall",
            coordinate = LatLngCoord(latitude = 47.11878, longitude = -88.54815)
        ),
        MTUCampusLandmark(
            id = "float-copper",
            name = "Presque Isle Float Copper Boulder",
            subtitle = "21-Ton Glacial Native Copper Specimen • Outside Dow & M&M",
            coordinate = LatLngCoord(latitude = 47.11905, longitude = -88.54535)
        ),
        MTUCampusLandmark(
            id = "velodrome-coffee",
            name = "Velodrome Coffee Company Cafe",
            subtitle = "Espresso, Matcha & Pastries • Van Pelt Library 1F Lobby",
            coordinate = LatLngCoord(latitude = 47.11852, longitude = -88.54785)
        ),
        MTUCampusLandmark(
            id = "north-coast-grill",
            name = "North Coast Grill & Deli + MUB Market",
            subtitle = "Burgers, Pasties, Subs & Convenience Store • MUB Ground Floor",
            coordinate = LatLngCoord(latitude = 47.11925, longitude = -88.54935)
        ),
        MTUCampusLandmark(
            id = "war-memorial",
            name = "Michigan Tech War Memorial Wall",
            subtitle = "Historic Honor Plaza • Between ROTC & Campus Mall",
            coordinate = LatLngCoord(latitude = 47.11998, longitude = -88.54995)
        ),
        MTUCampusLandmark(
            id = "teaching-greenhouse",
            name = "Biological Sciences Teaching Greenhouse",
            subtitle = "Glass Botanical Conservatory • South Wing of Dow Building (#8)",
            coordinate = LatLngCoord(latitude = 47.11942, longitude = -88.54605)
        ),
        MTUCampusLandmark(
            id = "husky-fan-pantry",
            name = "Husky FAN Food Pantry",
            subtitle = "Free Student Grocery & Nutrition Resource • Hamawand Wellness (#3)",
            coordinate = LatLngCoord(latitude = 47.11975, longitude = -88.55045)
        ),
        MTUCampusLandmark(
            id = "broomball-rinks",
            name = "Walker Lawn & IRHC Broomball Rinks",
            subtitle = "3 Lighted Winter Ice Rinks (Black, Gold, Silver) + Warming Shelter",
            coordinate = LatLngCoord(latitude = 47.11735, longitude = -88.54410)
        ),
        MTUCampusLandmark(
            id = "campus-cafe-wads",
            name = "Campus Cafe & WMTU 91.9 FM Studio",
            subtitle = "Late-Night Burgers, Shakes & Student Radio • Wadsworth Ground Fl",
            coordinate = LatLngCoord(latitude = 47.11622, longitude = -88.54255)
        ),
        MTUCampusLandmark(
            id = "copper-corner",
            name = "Copper Corner Market & Grill",
            subtitle = "Grab-and-Go Market & Residential Dining • West McNair Hall (#40)",
            coordinate = LatLngCoord(latitude = 47.11548, longitude = -88.54095)
        ),
        MTUCampusLandmark(
            id = "alumni-way-arch",
            name = "Alumni Way & Class of 1928 Gateway Arch",
            subtitle = "Pedestrian Promenade between Fisher Hall & Walker Lawn",
            coordinate = LatLngCoord(latitude = 47.11755, longitude = -88.54505)
        ),
        MTUCampusLandmark(
            id = "us41-overpass",
            name = "U.S. 41 Enclosed Skywalk Overpass",
            subtitle = "Heated Bridge from Dow Building (#8) to GLRC Waterfront (#102)",
            coordinate = LatLngCoord(latitude = 47.12028, longitude = -88.54612)
        ),
        MTUCampusLandmark(
            id = "rv-agassiz-dock",
            name = "R/V Agassiz & Polar Research Slips",
            subtitle = "Great Lakes Research Vessels & Marine Autonomy Dock • GLRC",
            coordinate = LatLngCoord(latitude = 47.12132, longitude = -88.54530)
        ),
        MTUCampusLandmark(
            id = "princes-point",
            name = "Prince's Point Waterfront Park & Fire Pits",
            subtitle = "Portage Lake Shoreline Trail, Gazebo & Sunset Hammock Grove",
            coordinate = LatLngCoord(latitude = 47.11940, longitude = -88.53820)
        ),
        MTUCampusLandmark(
            id = "kearly-stadium",
            name = "Kearly Stadium & Sherman Field",
            subtitle = "Husky Football, Track & Field Complex • East of SDC (#24)",
            coordinate = LatLngCoord(latitude = 47.11280, longitude = -88.54410)
        ),
        MTUCampusLandmark(
            id = "gates-tennis",
            name = "Gates Tennis Center & Tech Trails Trailhead",
            subtitle = "Indoor Courts, Nordic Ski Waxing Cabins & MTB Singletrack",
            coordinate = LatLngCoord(latitude = 47.11035, longitude = -88.54715)
        ),
        MTUCampusLandmark(
            id = "seaman-mineral-museum",
            name = "A.E. Seaman Mineral Museum",
            subtitle = "Official Mineralogical Museum of Michigan • Sharon Ave Uphill",
            coordinate = LatLngCoord(latitude = 47.11120, longitude = -88.55350)
        )
    )

    val skywalkSegments: List<MTUSkywalkSegment> = listOf(
        MTUSkywalkSegment(
            id = "sky-1",
            title = "ME-EM (#20) ↔ Chem Sci (#19) ↔ H-STEM (#114) Lab Spine",
            fromCoord = LatLngCoord(latitude = 47.11976, longitude = -88.54935),
            toCoord = LatLngCoord(latitude = 47.11912, longitude = -88.54802)
        ),
        MTUSkywalkSegment(
            id = "sky-2",
            title = "Chem Sci (#19) ↔ EERC (#7) ↔ Dow (#8) Enclosed Bridge",
            fromCoord = LatLngCoord(latitude = 47.11969, longitude = -88.54837),
            toCoord = LatLngCoord(latitude = 47.11970, longitude = -88.54627)
        ),
        MTUSkywalkSegment(
            id = "sky-3",
            title = "Dow (#8) ↔ Dillman (#14) ↔ M&M (#12) East Engineering Spine",
            fromCoord = LatLngCoord(latitude = 47.11970, longitude = -88.54627),
            toCoord = LatLngCoord(latitude = 47.11847, longitude = -88.54463)
        ),
        MTUSkywalkSegment(
            id = "sky-4",
            title = "Rekhi Hall (#28) ↔ Fisher Hall (#15) 2nd-Floor Glass Skywalk",
            fromCoord = LatLngCoord(latitude = 47.11801, longitude = -88.54695),
            toCoord = LatLngCoord(latitude = 47.11761, longitude = -88.54586)
        ),
        MTUSkywalkSegment(
            id = "sky-5",
            title = "Library (#17) ↔ Rekhi (#28) ↔ EERC (#7) Mall Concourse",
            fromCoord = LatLngCoord(latitude = 47.11859, longitude = -88.54798),
            toCoord = LatLngCoord(latitude = 47.11906, longitude = -88.54714)
        ),
        MTUSkywalkSegment(
            id = "sky-6",
            title = "Dow (#8) → U.S. 41 Skywalk Overpass → GLRC Waterfront (#102)",
            fromCoord = LatLngCoord(latitude = 47.11970, longitude = -88.54627),
            toCoord = LatLngCoord(latitude = 47.12095, longitude = -88.54572)
        ),
        MTUSkywalkSegment(
            id = "sky-7",
            title = "Walker Center (#11) ↔ Rozsa Performing Arts (#10) Indoor Concourse",
            fromCoord = LatLngCoord(latitude = 47.11695, longitude = -88.54251),
            toCoord = LatLngCoord(latitude = 47.11711, longitude = -88.54165)
        )
    )

    val shuttleStops: List<MTUShuttleStop> = listOf(
        MTUShuttleStop(
            id = "stop-mub",
            name = "MUB Husky Shuttle Hub",
            routeName = "Campus Core & Shopping Loop",
            etaMinutes = 2,
            coordinate = LatLngCoord(latitude = 47.11905, longitude = -88.54940)
        ),
        MTUShuttleStop(
            id = "stop-rekhi",
            name = "Rekhi / Fisher / Library Stop",
            routeName = "Academic Mall Loop",
            etaMinutes = 4,
            coordinate = LatLngCoord(latitude = 47.11775, longitude = -88.54650)
        ),
        MTUShuttleStop(
            id = "stop-wads",
            name = "Wadsworth / Walker Stop",
            routeName = "East Residence Express",
            etaMinutes = 3,
            coordinate = LatLngCoord(latitude = 47.11655, longitude = -88.54295)
        ),
        MTUShuttleStop(
            id = "stop-mcnair",
            name = "McNair / Cliff Drive Stop",
            routeName = "Upper Residence & Daniell Heights",
            etaMinutes = 6,
            coordinate = LatLngCoord(latitude = 47.11570, longitude = -88.54090)
        ),
        MTUShuttleStop(
            id = "stop-sdc",
            name = "SDC / MacInnes Ice Arena Stop",
            routeName = "Uphill Athletics & Lot 24 Shuttle",
            etaMinutes = 5,
            coordinate = LatLngCoord(latitude = 47.11350, longitude = -88.54820)
        ),
        MTUShuttleStop(
            id = "stop-lakeshore",
            name = "Downtown Lakeshore Center Stop",
            routeName = "City of Houghton Commuter",
            etaMinutes = 8,
            coordinate = LatLngCoord(latitude = 47.12140, longitude = -88.56250)
        )
    )

    fun campusRouteCoordinates(to: MTUBuilding, winterMode: Boolean): List<LatLngCoord> {
        val mubHub = LatLngCoord(latitude = 47.11932, longitude = -88.54935)
        val libraryHub = LatLngCoord(latitude = 47.11859, longitude = -88.54798)
        val rekhiHub = LatLngCoord(latitude = 47.11801, longitude = -88.54695)
        val eercHub = LatLngCoord(latitude = 47.11906, longitude = -88.54714)
        val dowHub = LatLngCoord(latitude = 47.11970, longitude = -88.54627)
        val townsendMid = LatLngCoord(latitude = 47.11820, longitude = -88.54840)

        return when (to.id) {
            "mub" -> listOf(townsendMid, mubHub)
            "library" -> listOf(mubHub, libraryHub)
            "rekhi" -> if (winterMode) listOf(mubHub, libraryHub, rekhiHub) else listOf(mubHub, townsendMid, rekhiHub)
            "fisher" -> if (winterMode) listOf(mubHub, libraryHub, rekhiHub, to.coordinate) else listOf(mubHub, townsendMid, to.coordinate)
            "eerc", "hstem", "chemsci", "meem" -> if (winterMode) listOf(mubHub, libraryHub, eercHub, to.coordinate) else listOf(mubHub, to.coordinate)
            "dow", "dillman", "mm" -> if (winterMode) listOf(mubHub, libraryHub, eercHub, dowHub, to.coordinate) else listOf(mubHub, libraryHub, to.coordinate)
            "glrc" -> {
                val overpass = LatLngCoord(latitude = 47.12028, longitude = -88.54612)
                listOf(mubHub, libraryHub, dowHub, overpass, to.coordinate)
            }
            else -> listOf(mubHub, townsendMid, to.coordinate)
        }
    }

    val buildings: List<MTUBuilding> = listOf(
        // 1. Kanwal and Ann Rekhi Hall (Bldg #28)
        MTUBuilding(
            id = "rekhi",
            name = "Kanwal and Ann Rekhi Hall",
            shortName = "Rekhi Hall",
            buildingNumber = 28,
            category = MTULocationCategory.FACULTY_OFFICES,
            latitude = 47.11801,
            longitude = -88.54695,
            primaryHighlight = "CS Main Office & Advising • Rm 322",
            secondaryHighlight = "CCLC Tutoring Center (Rm 209) & Lecture Hall 214",
            openHoursText = "Open Now • 7:00 AM – 11:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 4,
            walkMinutesIndoor = 3,
            hasSkywalkAccess = true,
            skywalkRouteSummary = "MUB 2F Skywalk → Library 1F East Tunnel → Rekhi Hall West Portal (3 min heated walk)",
            phone = "906-487-2209",
            email = "cs@mtu.edu",
            officialURL = "https://www.mtu.edu/cs/",
            matchingOfficePrefixes = listOf("Rekhi"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Computing Labs, IT Dir & Associate Dean",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "rekhi-102", roomNumber = "Rm 102", title = "Stella Otoo", subtitle = "Computer Science • Rekhi Hall 102", roleBadge = "Teaching Prof", officeHours = "Mon/Wed 1:30–3:30 PM", phone = "906-487-3602", email = "sotoo@mtu.edu", rect = NormalizedRect(0.59f, 0.12f, 0.27f, 0.16f), doorwayPoint = NormalizedPoint(0.59f, 0.20f)),
                        MTUFloorRoom(id = "rekhi-103", roomNumber = "Rm 103", title = "Todd O. Arney", subtitle = "Applied Computing • Rekhi Hall 103", roleBadge = "IT Program Dir", officeHours = "Mon/Wed 1:00–3:00 PM", phone = "906-487-1085", email = "toarney@mtu.edu", rect = NormalizedRect(0.59f, 0.31f, 0.27f, 0.16f), doorwayPoint = NormalizedPoint(0.59f, 0.39f)),
                        MTUFloorRoom(id = "rekhi-104", roomNumber = "Rm 104", title = "Serein Al-Ratrout", subtitle = "Computer Science • Rekhi Hall 104", roleBadge = "Assoc Teaching Prof", officeHours = "Tue/Thu 2:00–4:00 PM", phone = "906-487-2518", email = "salratro@mtu.edu", rect = NormalizedRect(0.59f, 0.50f, 0.27f, 0.16f), doorwayPoint = NormalizedPoint(0.59f, 0.58f)),
                        MTUFloorRoom(id = "rekhi-107", roomNumber = "Rm 107", title = "Dr. Ronghua (Sam) Xu", subtitle = "Applied Computing • Rekhi Hall 107", roleBadge = "Assistant Prof", officeHours = "Tue/Thu 10:00–12:00 PM", phone = "906-487-3386", email = "ronghuax@mtu.edu", rect = NormalizedRect(0.59f, 0.69f, 0.27f, 0.16f), doorwayPoint = NormalizedPoint(0.59f, 0.77f)),
                        MTUFloorRoom(id = "rekhi-108", roomNumber = "Rm 108", title = "Tim Van Wagner", subtitle = "Applied Computing • Rekhi Hall 108", roleBadge = "Assoc Teaching Prof", officeHours = "Mon/Wed 10:00–12:00 PM", phone = "906-487-2230", email = "tavanwag@mtu.edu", rect = NormalizedRect(0.08f, 0.12f, 0.25f, 0.16f), doorwayPoint = NormalizedPoint(0.33f, 0.20f)),
                        MTUFloorRoom(id = "rekhi-110", roomNumber = "Rm 110", title = "Dr. Yu Cai", subtitle = "College of Computing • Rekhi Hall 110", roleBadge = "Associate Dean", officeHours = "Open 8:30 AM – 4:30 PM", phone = "906-487-1471", email = "cai@mtu.edu", rect = NormalizedRect(0.08f, 0.31f, 0.25f, 0.16f), doorwayPoint = NormalizedPoint(0.33f, 0.39f)),
                        MTUFloorRoom(id = "rekhi-112", roomNumber = "Rm 112", title = "Systems & Linux Lab", subtitle = "Undergraduate Computing Lab • Rekhi 112", roleBadge = "Computer Lab", officeHours = "24/7 HuskyCard Access", phone = "906-487-2209", email = "cs@mtu.edu", rect = NormalizedRect(0.08f, 0.56f, 0.25f, 0.24f), doorwayPoint = NormalizedPoint(0.33f, 0.68f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "2F",
                    levelTitle = "2nd Floor • CCLC Tutoring, Dean's Suite & CS Faculty",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "rekhi-202", roomNumber = "Rm 202", title = "Dr. Anwar Walid", subtitle = "ICC Director & CS • Rekhi Hall 202", roleBadge = "ICC Exec Dir", officeHours = "By Appointment", phone = "906-487-2514", email = "aiwalid@mtu.edu", rect = NormalizedRect(0.59f, 0.09f, 0.27f, 0.105f), doorwayPoint = NormalizedPoint(0.59f, 0.14f)),
                        MTUFloorRoom(id = "rekhi-203", roomNumber = "Rm 203", title = "Dr. Jianhui Yue", subtitle = "Computer Science • Rekhi Hall 203", roleBadge = "Associate Prof", officeHours = "Tue/Thu 1:00–3:00 PM", phone = "906-487-1726", email = "jyue@mtu.edu", rect = NormalizedRect(0.59f, 0.205f, 0.27f, 0.105f), doorwayPoint = NormalizedPoint(0.59f, 0.255f)),
                        MTUFloorRoom(id = "rekhi-204", roomNumber = "Rm 204", title = "Dr. Robert Pastel", subtitle = "HCI & Usability • Rekhi Hall 204", roleBadge = "Associate Prof", officeHours = "Mon/Wed 2:00–4:00 PM", phone = "906-487-1639", email = "pastel@mtu.edu", rect = NormalizedRect(0.59f, 0.32f, 0.27f, 0.105f), doorwayPoint = NormalizedPoint(0.59f, 0.37f)),
                        MTUFloorRoom(id = "rekhi-205", roomNumber = "Rm 205", title = "Dr. Charles Wallace", subtitle = "Software Engineering • Rekhi Hall 205", roleBadge = "Professor", officeHours = "Tue/Thu 11:00–1:00 PM", phone = "906-487-3431", email = "wallace@mtu.edu", rect = NormalizedRect(0.59f, 0.435f, 0.27f, 0.105f), doorwayPoint = NormalizedPoint(0.59f, 0.485f)),
                        MTUFloorRoom(id = "rekhi-206", roomNumber = "Rm 206", title = "Dr. Ali Ebnenasir", subtitle = "Dependable Systems • Rekhi Hall 206", roleBadge = "Associate Prof", officeHours = "Mon/Wed 3:00–4:30 PM", phone = "906-487-4372", email = "aebnenas@mtu.edu", rect = NormalizedRect(0.59f, 0.55f, 0.27f, 0.105f), doorwayPoint = NormalizedPoint(0.59f, 0.60f)),
                        MTUFloorRoom(id = "rekhi-207", roomNumber = "Rm 207", title = "Dr. Jie Wu", subtitle = "Computer Science • Rekhi Hall 207", roleBadge = "Assistant Prof", officeHours = "Wed/Fri 1:00–3:00 PM", phone = "906-487-2320", email = "jie.jw.wu@mtu.edu", rect = NormalizedRect(0.59f, 0.665f, 0.27f, 0.105f), doorwayPoint = NormalizedPoint(0.59f, 0.715f)),
                        MTUFloorRoom(id = "rekhi-208", roomNumber = "Rm 208", title = "Dr. Keith Vertanen", subtitle = "Accessible Computing • Rekhi Hall 208", roleBadge = "Dave House Prof", officeHours = "Tue/Thu 2:00–3:30 PM", phone = "906-487-2331", email = "vertanen@mtu.edu", rect = NormalizedRect(0.59f, 0.78f, 0.27f, 0.105f), doorwayPoint = NormalizedPoint(0.59f, 0.83f)),
                        MTUFloorRoom(id = "rekhi-209", roomNumber = "Rm 209", title = "CCLC & Dr. Leo Ureel II", subtitle = "CS Learning Center • Rekhi Hall 209", roleBadge = "Learning Center", officeHours = "Open Now • Walk-in Tutoring", phone = "906-487-1816", email = "ureel@mtu.edu", rect = NormalizedRect(0.08f, 0.09f, 0.25f, 0.12f), doorwayPoint = NormalizedPoint(0.33f, 0.15f)),
                        MTUFloorRoom(id = "rekhi-210", roomNumber = "Rm 210", title = "Dr. Scott A. Kuhl", subtitle = "Graphics & VR • Rekhi Hall 210", roleBadge = "Associate Prof", officeHours = "Mon/Wed 11:00–12:30 PM", phone = "906-487-2798", email = "kuhl@mtu.edu", rect = NormalizedRect(0.08f, 0.22f, 0.25f, 0.11f), doorwayPoint = NormalizedPoint(0.33f, 0.275f)),
                        MTUFloorRoom(id = "rekhi-211", roomNumber = "Rm 211", title = "Dr. Briana Bettin", subtitle = "CS Education & UX • Rekhi Hall 211", roleBadge = "Associate Prof", officeHours = "Open until 4:00 PM", phone = "906-487-1833", email = "bcbettin@mtu.edu", rect = NormalizedRect(0.08f, 0.34f, 0.25f, 0.11f), doorwayPoint = NormalizedPoint(0.33f, 0.395f)),
                        MTUFloorRoom(id = "rekhi-212", roomNumber = "Rm 212", title = "Dr. Michael Walker", subtitle = "Human-Robot Interaction • Rekhi Hall 212", roleBadge = "Assistant Prof", officeHours = "Tue/Thu 3:00–4:30 PM", phone = "906-487-3392", email = "miwalker@mtu.edu", rect = NormalizedRect(0.08f, 0.54f, 0.25f, 0.11f), doorwayPoint = NormalizedPoint(0.33f, 0.595f)),
                        MTUFloorRoom(id = "rekhi-214", roomNumber = "Rm 214", title = "Rekhi 214 Lecture Hall", subtitle = "Main Computing Auditorium • 2nd Floor", roleBadge = "Classroom", officeHours = "Next Class: 10:13 – 11:07", phone = "906-487-2209", email = "cs@mtu.edu", rect = NormalizedRect(0.08f, 0.66f, 0.25f, 0.11f), doorwayPoint = NormalizedPoint(0.33f, 0.715f)),
                        MTUFloorRoom(id = "rekhi-221", roomNumber = "Rm 221", title = "Dr. Dennis Livesay", subtitle = "College of Computing • Rekhi Hall 221", roleBadge = "Dean of Computing", officeHours = "Open 8:00 AM – 5:00 PM", phone = "906-487-2316", email = "dlivesay@mtu.edu", rect = NormalizedRect(0.08f, 0.78f, 0.25f, 0.11f), doorwayPoint = NormalizedPoint(0.33f, 0.835f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "3F",
                    levelTitle = "3rd Floor • CS & Applied Computing Chairs, Advising & Faculty",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "rekhi-322", roomNumber = "Rm 322", title = "CS Main Office (Wang, Landsberg, Chittick)", subtitle = "Dr. Zhenlin Wang (Chair), Denise Landsberg (Advisor), Janna Chittick", roleBadge = "CS Dept & Advising", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-3643", email = "dllandsb@mtu.edu", rect = NormalizedRect(0.59f, 0.09f, 0.27f, 0.13f), doorwayPoint = NormalizedPoint(0.59f, 0.155f)),
                        MTUFloorRoom(id = "rekhi-323", roomNumber = "Rm 323", title = "Dr. Daniel R. Fuhrmann", subtitle = "Applied Computing Chair • Rekhi Hall 323", roleBadge = "AC Dept Chair", officeHours = "Open 8:30 AM – 4:30 PM", phone = "906-487-2871", email = "fuhrmann@mtu.edu", rect = NormalizedRect(0.59f, 0.23f, 0.27f, 0.12f), doorwayPoint = NormalizedPoint(0.59f, 0.29f)),
                        MTUFloorRoom(id = "rekhi-301", roomNumber = "Rm 301", title = "Dr. Bo Chen", subtitle = "Cybersecurity Director • Rekhi Hall 301", roleBadge = "Associate Prof", officeHours = "Wed/Fri 10:00–12:00 PM", phone = "906-487-3149", email = "bchen@mtu.edu", rect = NormalizedRect(0.59f, 0.36f, 0.27f, 0.12f), doorwayPoint = NormalizedPoint(0.59f, 0.42f)),
                        MTUFloorRoom(id = "rekhi-302", roomNumber = "Rm 302", title = "Dr. Ruihong Zhang", subtitle = "Computer Science • Rekhi Hall 302", roleBadge = "Teaching Prof", officeHours = "Mon/Wed 1:00–3:00 PM", phone = "906-487-1638", email = "ruihong@mtu.edu", rect = NormalizedRect(0.59f, 0.49f, 0.27f, 0.12f), doorwayPoint = NormalizedPoint(0.59f, 0.55f)),
                        MTUFloorRoom(id = "rekhi-303", roomNumber = "Rm 303", title = "Dr. Soner Onder", subtitle = "Computer Architecture • Rekhi Hall 303", roleBadge = "Professor", officeHours = "Tue/Thu 2:00–4:00 PM", phone = "906-487-2123", email = "soner@mtu.edu", rect = NormalizedRect(0.59f, 0.62f, 0.27f, 0.12f), doorwayPoint = NormalizedPoint(0.59f, 0.68f)),
                        MTUFloorRoom(id = "rekhi-304", roomNumber = "Rm 304", title = "Dr. Jean Mayo", subtitle = "CS Grad Program Director • Rekhi Hall 304", roleBadge = "Grad Director", officeHours = "Mon/Wed 2:00–4:00 PM", phone = "906-487-3157", email = "jmayo@mtu.edu", rect = NormalizedRect(0.59f, 0.75f, 0.27f, 0.13f), doorwayPoint = NormalizedPoint(0.59f, 0.815f)),
                        MTUFloorRoom(id = "rekhi-307", roomNumber = "Rm 307", title = "Dr. Bo Zhang", subtitle = "Machine Learning & AI • Rekhi Hall 307", roleBadge = "Assistant Prof", officeHours = "Tue/Thu 1:30–3:30 PM", phone = "906-487-2364", email = "bo.zhang@mtu.edu", rect = NormalizedRect(0.08f, 0.10f, 0.25f, 0.14f), doorwayPoint = NormalizedPoint(0.33f, 0.17f)),
                        MTUFloorRoom(id = "rekhi-308", roomNumber = "Rm 308", title = "Dr. Gorkem Asilioglu", subtitle = "Computer Science • Rekhi Hall 308", roleBadge = "Assoc Teaching Prof", officeHours = "Mon/Wed 2:00–4:00 PM", phone = "906-487-1643", email = "galolu@mtu.edu", rect = NormalizedRect(0.08f, 0.26f, 0.25f, 0.14f), doorwayPoint = NormalizedPoint(0.33f, 0.33f)),
                        MTUFloorRoom(id = "rekhi-309", roomNumber = "Rm 309", title = "Dr. Nilufer Onder", subtitle = "Undergrad Program Dir • Rekhi Hall 309", roleBadge = "Undergrad Dir", officeHours = "Open until 3:30 PM", phone = "906-487-1641", email = "nilufer@mtu.edu", rect = NormalizedRect(0.08f, 0.42f, 0.25f, 0.14f), doorwayPoint = NormalizedPoint(0.33f, 0.49f)),
                        MTUFloorRoom(id = "rekhi-310", roomNumber = "Rm 310", title = "Dr. Koloud Al Khamaiseh", subtitle = "Computer Science • Rekhi Hall 310", roleBadge = "Teaching Prof", officeHours = "Tue/Thu 1:00–3:00 PM", phone = "906-487-3619", email = "kalkhama@mtu.edu", rect = NormalizedRect(0.08f, 0.58f, 0.25f, 0.14f), doorwayPoint = NormalizedPoint(0.33f, 0.65f)),
                        MTUFloorRoom(id = "rekhi-311", roomNumber = "Rm 311", title = "Dr. Yakov Nekrich", subtitle = "Algorithms & Data Structures • Rekhi Hall 311", roleBadge = "Associate Prof", officeHours = "Mon/Wed 11:00–1:00 PM", phone = "906-487-2271", email = "yakov@mtu.edu", rect = NormalizedRect(0.08f, 0.74f, 0.25f, 0.14f), doorwayPoint = NormalizedPoint(0.33f, 0.81f))
                    )
                )
            )
        ),

        // 2. Administration Building (Bldg #1)
        MTUBuilding(
            id = "admin",
            name = "Administration Building",
            shortName = "Admin Building",
            buildingNumber = 1,
            category = MTULocationCategory.STUDENT_SUPPORT,
            latitude = 47.11991,
            longitude = -88.55138,
            primaryHighlight = "Waino Wahtera Center, Registrar & Dean • Rm 130",
            secondaryHighlight = "Financial Aid (103) • Career Services (220) • Grad School (414)",
            openHoursText = "Open Now • 8:00 AM – 5:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 3,
            walkMinutesIndoor = 3,
            hasSkywalkAccess = false,
            skywalkRouteSummary = "Exit MUB West Doors → 1 min cleared plaza walk across to Admin South Entrance",
            phone = "906-487-3558",
            email = "success@mtu.edu",
            officialURL = "https://www.mtu.edu/success/",
            matchingOfficePrefixes = listOf("Administration Building"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Student Success, Registrar, Financial Aid & Parking",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "admin-130", roomNumber = "Rm 130", title = "Waino Wahtera Center for Student Success", subtitle = "Academic Support, Coaching & Orientation • Admin 130", roleBadge = "Academic Support", officeHours = "Open Now • 8:00 AM – 5:00 PM", phone = "906-487-3558", email = "success@mtu.edu", rect = NormalizedRect(0.59f, 0.10f, 0.27f, 0.18f), doorwayPoint = NormalizedPoint(0.59f, 0.19f)),
                        MTUFloorRoom(id = "admin-130-reg", roomNumber = "Rm 130A", title = "Registrar's Office", subtitle = "Student Affairs & Enrollment • Administration Building 130", roleBadge = "Registrar", officeHours = "Open Now • 8:00 AM – 5:00 PM", phone = "906-487-2319", email = "registrar@mtu.edu", rect = NormalizedRect(0.59f, 0.30f, 0.27f, 0.18f), doorwayPoint = NormalizedPoint(0.59f, 0.39f)),
                        MTUFloorRoom(id = "admin-130-dean", roomNumber = "Rm 130B", title = "Dean of Students Office", subtitle = "Student Affairs & Advocacy • Administration Building 130", roleBadge = "Dean of Students", officeHours = "Open Now • 8:00 AM – 5:00 PM", phone = "906-487-2212", email = "deanofstudents@mtu.edu", rect = NormalizedRect(0.59f, 0.50f, 0.27f, 0.18f), doorwayPoint = NormalizedPoint(0.59f, 0.59f)),
                        MTUFloorRoom(id = "admin-130-sds", roomNumber = "Rm 130C", title = "Student Disability Services", subtitle = "Accommodations & Testing • Administration Building 130", roleBadge = "Accessibility", officeHours = "Open Now • 8:00 AM – 5:00 PM", phone = "906-487-2345", email = "sds@mtu.edu", rect = NormalizedRect(0.59f, 0.70f, 0.27f, 0.18f), doorwayPoint = NormalizedPoint(0.59f, 0.79f)),
                        MTUFloorRoom(id = "admin-103", roomNumber = "Rm 103", title = "Student Financial Services & Financial Aid", subtitle = "Billing, Scholarships & Loans • Admin 103", roleBadge = "Financial Aid", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-2622", email = "finaid@mtu.edu", rect = NormalizedRect(0.08f, 0.14f, 0.25f, 0.26f), doorwayPoint = NormalizedPoint(0.33f, 0.27f)),
                        MTUFloorRoom(id = "admin-100", roomNumber = "Rm 100", title = "Transportation & Parking Services", subtitle = "Permits, Lot Assignments & Shuttle • Admin 100", roleBadge = "Parking & Transit", officeHours = "Open 8:00 AM – 4:30 PM", phone = "906-487-1441", email = "parking@mtu.edu", rect = NormalizedRect(0.08f, 0.46f, 0.25f, 0.26f), doorwayPoint = NormalizedPoint(0.33f, 0.59f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "2F",
                    levelTitle = "2nd Floor • Career Services & International Programs",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "admin-220", roomNumber = "Rm 220", title = "Career Services", subtitle = "Career Fair Prep, Co-ops & Resume Reviews • Admin 220", roleBadge = "Career Advising", officeHours = "Open Now • Drop-in Hours", phone = "906-487-2313", email = "career@mtu.edu", rect = NormalizedRect(0.59f, 0.14f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.30f)),
                        MTUFloorRoom(id = "admin-200", roomNumber = "Rm 200", title = "International Programs and Services", subtitle = "Global Campus, Visas & Study Abroad • Admin 200", roleBadge = "International", officeHours = "Open 8:00 AM – 5:00 PM", phone = "906-487-2160", email = "ips@mtu.edu", rect = NormalizedRect(0.59f, 0.52f, 0.27f, 0.30f), doorwayPoint = NormalizedPoint(0.59f, 0.67f)),
                        MTUFloorRoom(id = "admin-210", roomNumber = "Rm 210", title = "Employer Interview Suites", subtitle = "On-Campus Recruiting Rooms • Admin 210", roleBadge = "Interview Rooms", officeHours = "8:00 AM – 5:00 PM", phone = "906-487-2313", email = "career@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.32f), doorwayPoint = NormalizedPoint(0.33f, 0.34f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "3F",
                    levelTitle = "3rd Floor • Center for Student Mental Health & Well-being",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "admin-301", roomNumber = "Rm 301", title = "Center for Student Mental Health and Well-being", subtitle = "Counseling & Wellness Services • Admin 301", roleBadge = "Counseling", officeHours = "Open Now • 8:00 AM – 5:00 PM", phone = "906-487-2538", email = "counseling@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.36f), doorwayPoint = NormalizedPoint(0.59f, 0.34f)),
                        MTUFloorRoom(id = "admin-310", roomNumber = "Rm 310", title = "Mindfulness & Group Wellness Suite", subtitle = "Peer Wellness Workshops • Admin 310", roleBadge = "Wellness Lab", officeHours = "Open 9:00 AM – 4:30 PM", phone = "906-487-2538", email = "counseling@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.32f), doorwayPoint = NormalizedPoint(0.33f, 0.34f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "4F",
                    levelTitle = "4th Floor • Graduate School & Academic Leadership",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "admin-414", roomNumber = "Rm 414", title = "Graduate School Office", subtitle = "Graduate Programs, Theses & Fellowships • Admin 414", roleBadge = "Grad School", officeHours = "Open 8:00 AM – 5:00 PM", phone = "906-487-2327", email = "gradschool@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.36f), doorwayPoint = NormalizedPoint(0.59f, 0.34f)),
                        MTUFloorRoom(id = "admin-405", roomNumber = "Rm 405", title = "Provost & Academic Affairs Suite", subtitle = "University Academic Administration • Admin 405", roleBadge = "Administration", officeHours = "Open 8:00 AM – 5:00 PM", phone = "906-487-2440", email = "provost@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.32f), doorwayPoint = NormalizedPoint(0.33f, 0.34f))
                    )
                )
            )
        ),

        // 3. Van Pelt and Opie Library (Bldg #17)
        MTUBuilding(
            id = "library",
            name = "Van Pelt and Opie Library",
            shortName = "Van Pelt & Opie Library",
            buildingNumber = 17,
            category = MTULocationCategory.LEARNING_CENTERS,
            latitude = 47.11859,
            longitude = -88.54798,
            primaryHighlight = "IT Service Center & HuskyCard • Rm 101",
            secondaryHighlight = "Library Service Center & 24/7 Commons • 1st Floor",
            openHoursText = "Open 24 Hours • IT Desk until 6:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 3,
            walkMinutesIndoor = 2,
            hasSkywalkAccess = true,
            skywalkRouteSummary = "Direct Skywalk from MUB 2F → Library Concourse → East Tunnel to Rekhi Hall",
            phone = "906-487-2508",
            email = "library@mtu.edu",
            officialURL = "https://www.mtu.edu/library/",
            matchingOfficePrefixes = listOf("Van Pelt", "Library"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • IT Helpdesk, Service Center & Writing Center",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "lib-101", roomNumber = "Rm 101", title = "Information Technology (IT) Service Center", subtitle = "Tech Support, Wi-Fi & HuskyCard ID • Library 101", roleBadge = "IT & HuskyCard", officeHours = "Open Now • 8:00 AM – 6:00 PM", phone = "906-487-1111", email = "it-help@mtu.edu", rect = NormalizedRect(0.59f, 0.14f, 0.27f, 0.28f), doorwayPoint = NormalizedPoint(0.59f, 0.28f)),
                        MTUFloorRoom(id = "lib-svc", roomNumber = "1st Fl", title = "Van Pelt and Opie Library Service Center", subtitle = "Library Service Center, 1st Floor • Reserves & Printing", roleBadge = "Library Services", officeHours = "Open 24 Hours", phone = "906-487-2508", email = "library@mtu.edu", rect = NormalizedRect(0.59f, 0.48f, 0.27f, 0.28f), doorwayPoint = NormalizedPoint(0.59f, 0.62f)),
                        MTUFloorRoom(id = "lib-118", roomNumber = "Rm 118", title = "MTU Writing Center", subtitle = "Peer Writing & Communication Tutoring • 1st Floor West", roleBadge = "Learning Center", officeHours = "Open 10:00 AM – 8:00 PM", phone = "906-487-3251", email = "writing@mtu.edu", rect = NormalizedRect(0.08f, 0.16f, 0.25f, 0.26f), doorwayPoint = NormalizedPoint(0.33f, 0.29f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "2F",
                    levelTitle = "2nd Floor • Collaborative Study Pods & MUB Skywalk Bridge",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "lib-201", roomNumber = "Rm 201", title = "Group Study Suites (East Wing)", subtitle = "Reservable Collaboration Pods • Overlooking Husky Plaza", roleBadge = "Study Space", officeHours = "Reservable 24/7", phone = "906-487-2508", email = "library@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.30f), doorwayPoint = NormalizedPoint(0.59f, 0.31f)),
                        MTUFloorRoom(id = "lib-220", roomNumber = "Rm 220", title = "West Skywalk Concourse to MUB", subtitle = "Heated Bridge to Memorial Union Building 2F", roleBadge = "Winter Route", officeHours = "Open 24 Hours", phone = "906-487-2508", email = "library@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.28f), doorwayPoint = NormalizedPoint(0.33f, 0.32f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "3F",
                    levelTitle = "3rd Floor • Quiet Study Zone & Historical Archives",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "lib-301", roomNumber = "Rm 301", title = "Silent Reading Room", subtitle = "Portage Lake Overlook Quiet Study Zone", roleBadge = "Quiet Study", officeHours = "Open 24 Hours", phone = "906-487-2508", email = "library@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.30f), doorwayPoint = NormalizedPoint(0.59f, 0.31f)),
                        MTUFloorRoom(id = "lib-320", roomNumber = "Rm 320", title = "Copper Country Historical Archives", subtitle = "Special Collections & Reading Room • 3rd Floor West", roleBadge = "Archives", officeHours = "Mon–Fri 10:00 AM – 5:00 PM", phone = "906-487-2505", email = "copper@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.28f), doorwayPoint = NormalizedPoint(0.33f, 0.32f))
                    )
                )
            )
        ),

        // 4. Electrical Energy Resources Center (EERC • Bldg #7)
        MTUBuilding(
            id = "eerc",
            name = "Electrical Energy Resources Center",
            shortName = "EERC",
            buildingNumber = 7,
            category = MTULocationCategory.FACULTY_OFFICES,
            latitude = 47.11906,
            longitude = -88.54714,
            primaryHighlight = "ECE Dept Chair (Rm 121) & Advising (Rm 520)",
            secondaryHighlight = "The Alley Makerspace (Rm 518) & Applied Computing (4F)",
            openHoursText = "Open Now • 7:00 AM – 10:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 5,
            walkMinutesIndoor = 4,
            hasSkywalkAccess = true,
            skywalkRouteSummary = "MUB Skywalk → Library → Rekhi Hall → EERC West Indoor Walkway (4 min heated walk)",
            phone = "906-487-2550",
            email = "ece@mtu.edu",
            officialURL = "https://www.mtu.edu/ece/",
            matchingOfficePrefixes = listOf("EERC"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • ECE Department Main Office & Energy Labs",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "eerc-121", roomNumber = "Rm 121", title = "Dr. Wayne W. Weaver", subtitle = "Electrical & Computer Engineering • EERC 121", roleBadge = "ECE Dept Chair", officeHours = "Open until 4:30 PM", phone = "906-487-1461", email = "wwweaver@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "eerc-101", roomNumber = "Rm 101", title = "Power & Energy Systems Lab", subtitle = "High-Bay Microgrid Research Lab • EERC 101", roleBadge = "Research Lab", officeHours = "8:00 AM – 6:00 PM", phone = "906-487-2550", email = "ece@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "2F",
                    levelTitle = "2nd Floor • ECE Grad Studies, Optics & Computing Faculty",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "eerc-220", roomNumber = "Rm 220", title = "Dr. Yunlong Xing", subtitle = "Applied Computing & CS • EERC 220", roleBadge = "Assistant Prof", officeHours = "Mon/Wed 1:30–3:30 PM", phone = "906-487-2638", email = "yuxing@mtu.edu", rect = NormalizedRect(0.59f, 0.14f, 0.27f, 0.22f), doorwayPoint = NormalizedPoint(0.59f, 0.25f)),
                        MTUFloorRoom(id = "eerc-234", roomNumber = "Rm 234", title = "Dr. Aurenice M. Oliveira", subtitle = "ECE Grad Studies Director • EERC 234", roleBadge = "Associate Chair", officeHours = "Tue/Thu 1:30–3:30 PM", phone = "906-487-2494", email = "oliveira@mtu.edu", rect = NormalizedRect(0.59f, 0.40f, 0.27f, 0.22f), doorwayPoint = NormalizedPoint(0.59f, 0.51f)),
                        MTUFloorRoom(id = "eerc-236", roomNumber = "Rm 236", title = "Dr. Jeremy P. Bos", subtitle = "Autonomous Robotics & Optics • EERC 236", roleBadge = "Associate Prof", officeHours = "Mon/Wed 2:00–4:00 PM", phone = "906-487-3161", email = "jpbos@mtu.edu", rect = NormalizedRect(0.59f, 0.66f, 0.27f, 0.22f), doorwayPoint = NormalizedPoint(0.59f, 0.77f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "4F",
                    levelTitle = "4th Floor • Applied Computing & Mechatronics Faculty",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "eerc-411", roomNumber = "Rm 411", title = "Dr. Nathir A. Rawashdeh", subtitle = "Applied Computing • EERC 411", roleBadge = "Assistant Prof", officeHours = "Tue/Thu 11:00–1:00 PM", phone = "906-487-1611", email = "narawash@mtu.edu", rect = NormalizedRect(0.59f, 0.14f, 0.27f, 0.22f), doorwayPoint = NormalizedPoint(0.59f, 0.25f)),
                        MTUFloorRoom(id = "eerc-412", roomNumber = "Rm 412", title = "Dr. Ashraf I. Saleem", subtitle = "Mechatronics Co-Director • EERC 412", roleBadge = "Assistant Prof", officeHours = "Mon/Wed 10:00–12:00 PM", phone = "906-487-2384", email = "ashraf@mtu.edu", rect = NormalizedRect(0.59f, 0.40f, 0.27f, 0.22f), doorwayPoint = NormalizedPoint(0.59f, 0.51f)),
                        MTUFloorRoom(id = "eerc-413", roomNumber = "Rm 413", title = "Dr. Aleksandr Sergeyev", subtitle = "Applied Computing Grad Dir • EERC 413", roleBadge = "Grad Program Dir", officeHours = "Mon/Wed 2:00–4:00 PM", phone = "906-487-2258", email = "avsergue@mtu.edu", rect = NormalizedRect(0.59f, 0.66f, 0.27f, 0.22f), doorwayPoint = NormalizedPoint(0.59f, 0.77f)),
                        MTUFloorRoom(id = "eerc-417", roomNumber = "Rm 417", title = "Dr. Nader Abu-Alrub", subtitle = "Applied Computing • EERC 417", roleBadge = "Teaching Prof", officeHours = "Tue/Thu 1:00–3:00 PM", phone = "906-487-4305", email = "nabualru@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.26f), doorwayPoint = NormalizedPoint(0.33f, 0.31f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "5F",
                    levelTitle = "5th Floor • The Alley Makerspace & ECE Undergrad Advising",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "eerc-518", roomNumber = "Rm 518", title = "Dr. Shane Oberloier", subtitle = "The Alley Makerspace Director • EERC 518", roleBadge = "Makerspace Dir", officeHours = "Open Now • Prototyping Lab", phone = "906-487-2941", email = "swoberlo@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.30f), doorwayPoint = NormalizedPoint(0.59f, 0.31f)),
                        MTUFloorRoom(id = "eerc-520", roomNumber = "Rm 520", title = "Christopher (Kit) Cischke", subtitle = "ECE Undergraduate Advising • EERC 520", roleBadge = "Associate Chair", officeHours = "Open until 4:00 PM", phone = "906-487-2011", email = "cmcischk@mtu.edu", rect = NormalizedRect(0.59f, 0.50f, 0.27f, 0.30f), doorwayPoint = NormalizedPoint(0.59f, 0.65f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "6F",
                    levelTitle = "6th Floor • Microelectronics & Power Grid Faculty",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "eerc-612", roomNumber = "Rm 612", title = "Dr. Chee-Wooi Ten", subtitle = "Power Grid Cybersecurity • EERC 612", roleBadge = "Professor", officeHours = "Mon/Wed 1:00–3:00 PM", phone = "906-487-0397", email = "ten@mtu.edu", rect = NormalizedRect(0.59f, 0.14f, 0.27f, 0.22f), doorwayPoint = NormalizedPoint(0.59f, 0.25f)),
                        MTUFloorRoom(id = "eerc-629", roomNumber = "Rm 629", title = "Glen E. Archer", subtitle = "Electrical & Computer Engineering • EERC 629", roleBadge = "Teaching Prof", officeHours = "Tue/Thu 1:00–3:00 PM", phone = "906-487-2789", email = "gearcher@mtu.edu", rect = NormalizedRect(0.59f, 0.40f, 0.27f, 0.22f), doorwayPoint = NormalizedPoint(0.59f, 0.51f)),
                        MTUFloorRoom(id = "eerc-630", roomNumber = "Rm 630", title = "Dr. Paul L. Bergstrom", subtitle = "Microfabrication & MEMS • EERC 630", roleBadge = "Professor", officeHours = "Tue/Thu 10:00–12:00 PM", phone = "906-487-2058", email = "paulb@mtu.edu", rect = NormalizedRect(0.59f, 0.66f, 0.27f, 0.22f), doorwayPoint = NormalizedPoint(0.59f, 0.77f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "7F",
                    levelTitle = "7th Floor • Senior Design & Neuromorphic Computing",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "eerc-710", roomNumber = "Rm 710", title = "Dr. Hongyu An", subtitle = "Neuromorphic & VLSI Systems • EERC 710", roleBadge = "Assistant Prof", officeHours = "Mon/Wed 2:00–4:00 PM", phone = "906-487-3382", email = "hongyua@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.30f), doorwayPoint = NormalizedPoint(0.59f, 0.31f)),
                        MTUFloorRoom(id = "eerc-731", roomNumber = "Rm 731", title = "Dr. Anthony (Tony) Pinar", subtitle = "Senior Design Coordinator • EERC 731", roleBadge = "Senior Design Dir", officeHours = "Open until 4:00 PM", phone = "906-487-0024", email = "ajpinar@mtu.edu", rect = NormalizedRect(0.59f, 0.50f, 0.27f, 0.30f), doorwayPoint = NormalizedPoint(0.59f, 0.65f))
                    )
                )
            )
        ),

        // 5. Memorial Union Building (MUB • Bldg #34)
        MTUBuilding(
            id = "mub",
            name = "Memorial Union Building (MUB)",
            shortName = "MUB",
            buildingNumber = 34,
            category = MTULocationCategory.TRANSIT_DINING,
            latitude = 47.11932,
            longitude = -88.54935,
            primaryHighlight = "Student Leadership & Involvement • Rm 112",
            secondaryHighlight = "Husky Den Food Court (2F) & Skywalk Hub",
            openHoursText = "Open Now • 7:00 AM – 11:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 2,
            walkMinutesIndoor = 1,
            hasSkywalkAccess = true,
            skywalkRouteSummary = "Central Skywalk Hub connecting directly to Van Pelt Library 2F & East Campus",
            phone = "906-487-1963",
            email = "activities@mtu.edu",
            officialURL = "https://www.mtu.edu/union/",
            matchingOfficePrefixes = listOf("Memorial Union"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Student Leadership, Bookstore & Bowling",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "mub-112", roomNumber = "Rm 112", title = "Student Leadership and Involvement", subtitle = "Student Orgs, Greek Life & Events • MUB 112", roleBadge = "Student Orgs", officeHours = "Open Now • 8:00 AM – 5:00 PM", phone = "906-487-1963", email = "activities@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "mub-101", roomNumber = "Rm 101", title = "MTU Campus Bookstore", subtitle = "Textbooks, Tech Gear & Husky Apparel • MUB 101", roleBadge = "Campus Store", officeHours = "Open 8:30 AM – 5:00 PM", phone = "906-487-2410", email = "bookstore@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "2F",
                    levelTitle = "2nd Floor • Husky Den Food Court & Library Skywalk",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "mub-sky", roomNumber = "Skywalk", title = "MUB → Library Heated Skywalk Entrance", subtitle = "Indoor Bridge over Townsend Drive to Library 2F", roleBadge = "Winter Route", officeHours = "Open 24 Hours", phone = "906-487-1963", email = "activities@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.30f), doorwayPoint = NormalizedPoint(0.59f, 0.31f)),
                        MTUFloorRoom(id = "mub-201", roomNumber = "Rm 201", title = "Husky Den Food Court & Commons", subtitle = "Main Campus Dining & Lounge • MUB 2F", roleBadge = "Dining Hub", officeHours = "Open 7:30 AM – 9:00 PM", phone = "906-487-1963", email = "dining@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "3F",
                    levelTitle = "3rd Floor • MUB Ballroom & Conference Suites",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "mub-ballroom", roomNumber = "Rm 300", title = "MUB Ballroom", subtitle = "Career Fair, Employer Booths & Campus Banquets", roleBadge = "Event Space", officeHours = "Event Hours", phone = "906-487-1963", email = "activities@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.34f), doorwayPoint = NormalizedPoint(0.59f, 0.33f))
                    )
                )
            )
        ),

        // 6. Great Lakes Research Center (GLRC • Bldg #102)
        MTUBuilding(
            id = "glrc",
            name = "Great Lakes Research Center",
            shortName = "GLRC",
            buildingNumber = 102,
            category = MTULocationCategory.LEARNING_CENTERS,
            latitude = 47.12095,
            longitude = -88.54572,
            primaryHighlight = "GLRC Director (Dr. Timothy Havens) • Rm 307",
            secondaryHighlight = "Data Science & Sensing (Dr. Evan Lucas) • Rm 211",
            openHoursText = "Open Now • 8:00 AM – 6:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 6,
            walkMinutesIndoor = 5,
            hasSkywalkAccess = false,
            skywalkRouteSummary = "Exit Library North Door → Cross U.S. 41 Pedestrian Overpass to Portage Lake Waterfront",
            phone = "906-487-3115",
            email = "thavens@mtu.edu",
            officialURL = "https://www.mtu.edu/greatlakes/",
            matchingOfficePrefixes = listOf("GLRC"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Marine Autonomous Vessels & Waterfront Dock",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "glrc-101", roomNumber = "Rm 101", title = "Boathouse & Waterfront Lab", subtitle = "Portage Lake Research Dock • GLRC 1F", roleBadge = "Research Lab", officeHours = "Open 8:00 AM – 5:00 PM", phone = "906-487-3115", email = "thavens@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "2F",
                    levelTitle = "2nd Floor • Data Science & Environmental Sensing",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "glrc-211", roomNumber = "Rm 211", title = "Dr. Evan Lucas", subtitle = "Data Science & Computer Science • GLRC 211", roleBadge = "Assistant Prof", officeHours = "Mon/Wed 1:00–3:00 PM", phone = "906-487-2094", email = "eglucas@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "3F",
                    levelTitle = "3rd Floor • GLRC Executive Suite & AI Labs",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "glrc-307", roomNumber = "Rm 307", title = "Dr. Timothy C. Havens", subtitle = "GLRC Executive Director & CS Prof • GLRC 307", roleBadge = "GLRC Director", officeHours = "Open until 4:30 PM", phone = "906-487-3115", email = "thavens@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f))
                    )
                )
            )
        ),

        // 7. Academic Office Building (AOB • Bldg #5)
        MTUBuilding(
            id = "aob",
            name = "Academic Office Building (College of Business)",
            shortName = "AOB • Business",
            buildingNumber = 5,
            category = MTULocationCategory.FACULTY_OFFICES,
            latitude = 47.12046,
            longitude = -88.55084,
            primaryHighlight = "Business Advising (Ryan Neely) • Rm 108",
            secondaryHighlight = "Dean's Suite (Rm 103) & MIS / Finance Faculty (GF & 1F)",
            openHoursText = "Open Now • 8:00 AM – 5:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 4,
            walkMinutesIndoor = 4,
            hasSkywalkAccess = false,
            skywalkRouteSummary = "Walk west from Admin Building along Townsend Drive sidewalk (4 min)",
            phone = "906-487-2668",
            email = "business@mtu.edu",
            officialURL = "https://www.mtu.edu/business/",
            matchingOfficePrefixes = listOf("Academic Office Building"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "GF",
                    levelTitle = "Ground Floor • Assistant Dean, MIS Analytics & Trading Lab",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "aob-g002", roomNumber = "Rm G002", title = "Dr. Jonathan Leinonen", subtitle = "Assistant Dean & Teaching Prof • AOB G002", roleBadge = "Assistant Dean", officeHours = "Open 8:30 AM – 4:30 PM", phone = "906-487-2598", email = "jeleinon@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.28f), doorwayPoint = NormalizedPoint(0.59f, 0.30f)),
                        MTUFloorRoom(id = "aob-g010", roomNumber = "Rm G010", title = "Dr. Jeffrey Wall", subtitle = "MIS & Business Analytics • AOB G010", roleBadge = "Associate Prof", officeHours = "Mon/Wed 1:30–3:30 PM", phone = "906-487-1707", email = "jdwall@mtu.edu", rect = NormalizedRect(0.59f, 0.48f, 0.27f, 0.28f), doorwayPoint = NormalizedPoint(0.59f, 0.62f)),
                        MTUFloorRoom(id = "aob-g014", roomNumber = "Rm G014", title = "APMP Financial Trading Lab", subtitle = "Bloomberg Terminals & Portfolio Lab • AOB GF", roleBadge = "Finance Lab", officeHours = "Open 8:00 AM – 9:00 PM", phone = "906-487-2668", email = "business@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Business Dean's Suite, Advising & Faculty",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "aob-103", roomNumber = "Rm 103", title = "Dr. Sri Beldona", subtitle = "Dean of College of Business • AOB 103", roleBadge = "Business Dean", officeHours = "Open 8:00 AM – 5:00 PM", phone = "906-487-2668", email = "sbeldona@mtu.edu", rect = NormalizedRect(0.59f, 0.10f, 0.27f, 0.17f), doorwayPoint = NormalizedPoint(0.59f, 0.185f)),
                        MTUFloorRoom(id = "aob-105", roomNumber = "Rm 105", title = "Dr. Manish K. Srivastava", subtitle = "Associate Dean & Professor • AOB 105", roleBadge = "Associate Dean", officeHours = "Open 8:30 AM – 4:30 PM", phone = "906-487-1991", email = "mksrivas@mtu.edu", rect = NormalizedRect(0.59f, 0.29f, 0.27f, 0.17f), doorwayPoint = NormalizedPoint(0.59f, 0.375f)),
                        MTUFloorRoom(id = "aob-108", roomNumber = "Rm 108", title = "Ryan Neely", subtitle = "Undergraduate Academic Advisor • AOB 108", roleBadge = "Academic Advisor", officeHours = "Open Now • Drop-in until 4:00 PM", phone = "906-487-3597", email = "rmneely@mtu.edu", rect = NormalizedRect(0.59f, 0.48f, 0.27f, 0.17f), doorwayPoint = NormalizedPoint(0.59f, 0.565f)),
                        MTUFloorRoom(id = "aob-109", roomNumber = "Rm 109", title = "Marie Cleveland", subtitle = "Student Success & Outreach • AOB 109", roleBadge = "Student Success", officeHours = "Open 8:00 AM – 4:30 PM", phone = "906-487-3055", email = "mlclevel@mtu.edu", rect = NormalizedRect(0.59f, 0.67f, 0.27f, 0.17f), doorwayPoint = NormalizedPoint(0.59f, 0.755f)),
                        MTUFloorRoom(id = "aob-114", roomNumber = "Rm 114", title = "Laura J. Sieders", subtitle = "Accounting • Academic Office Building 114", roleBadge = "Teaching Prof", officeHours = "Tue/Thu 10:00–12:00 PM", phone = "906-487-3259", email = "ljsieder@mtu.edu", rect = NormalizedRect(0.08f, 0.10f, 0.25f, 0.17f), doorwayPoint = NormalizedPoint(0.33f, 0.185f)),
                        MTUFloorRoom(id = "aob-115", roomNumber = "Rm 115", title = "Dr. Dean Johnson", subtitle = "Finance & APMP Director • AOB 115", roleBadge = "Finance Prof", officeHours = "Tue/Thu 1:00–3:00 PM", phone = "906-487-1450", email = "dean@mtu.edu", rect = NormalizedRect(0.08f, 0.29f, 0.25f, 0.17f), doorwayPoint = NormalizedPoint(0.33f, 0.375f)),
                        MTUFloorRoom(id = "aob-121", roomNumber = "Rm 121", title = "Dr. Elham Asgari", subtitle = "Management & Entrepreneurship • AOB 121", roleBadge = "Assistant Prof", officeHours = "Mon/Wed 2:00–4:00 PM", phone = "906-487-2803", email = "easgari@mtu.edu", rect = NormalizedRect(0.08f, 0.48f, 0.25f, 0.17f), doorwayPoint = NormalizedPoint(0.33f, 0.565f)),
                        MTUFloorRoom(id = "aob-123", roomNumber = "Rm 123", title = "Dr. Jenny Apriesnig", subtitle = "Economics • Academic Office Building 123", roleBadge = "Associate Prof", officeHours = "Mon/Wed 10:00–12:00 PM", phone = "906-487-2223", email = "jlapries@mtu.edu", rect = NormalizedRect(0.08f, 0.67f, 0.25f, 0.17f), doorwayPoint = NormalizedPoint(0.33f, 0.755f))
                    )
                )
            )
        ),

        // 8. Wadsworth Hall (Bldg #32)
        MTUBuilding(
            id = "wads",
            name = "Wadsworth Hall",
            shortName = "Wadsworth Hall",
            buildingNumber = 32,
            category = MTULocationCategory.TRANSIT_DINING,
            latitude = 47.11608,
            longitude = -88.54225,
            primaryHighlight = "Residence Education & Housing Services • Rm 153",
            secondaryHighlight = "Wadsworth Dining Hall & Campus Care Clinic",
            openHoursText = "Open Now • Front Desk 7:00 AM – 11:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 6,
            walkMinutesIndoor = 5,
            hasSkywalkAccess = false,
            skywalkRouteSummary = "Take East Campus Shuttle or walk east past EERC along Townsend Drive (5 min)",
            phone = "906-487-2682",
            email = "housing@mtu.edu",
            officialURL = "https://www.mtu.edu/housing/",
            matchingOfficePrefixes = listOf("Wadsworth"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Housing Services Office, Dining & Clinic",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "wads-153", roomNumber = "Rm 153", title = "Residence Education and Housing Services", subtitle = "Campus Housing, Meal Plans & Room Assignments • Wads 153", roleBadge = "Campus Housing", officeHours = "Open Now • 8:00 AM – 5:00 PM", phone = "906-487-2682", email = "housing@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "wads-110", roomNumber = "Rm 110", title = "Wadsworth Dining Hall", subtitle = "East Campus Residential Dining Commons", roleBadge = "Dining Hall", officeHours = "Open 7:00 AM – 8:00 PM", phone = "906-487-2682", email = "dining@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                )
            )
        ),

        // 9. John and Muriel McAllister Welcome Center (Bldg #97)
        MTUBuilding(
            id = "mcallister",
            name = "John and Muriel McAllister Welcome Center",
            shortName = "Welcome Center",
            buildingNumber = 97,
            category = MTULocationCategory.STUDENT_SUPPORT,
            latitude = 47.11942,
            longitude = -88.55046,
            primaryHighlight = "Undergraduate Admissions • Main Suite",
            secondaryHighlight = "Campus Tours & Prospective Student Center",
            openHoursText = "Open Now • 8:00 AM – 5:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 2,
            walkMinutesIndoor = 2,
            hasSkywalkAccess = false,
            skywalkRouteSummary = "Across Townsend Drive south of MUB & Administration Building (2 min walk)",
            phone = "906-487-2335",
            email = "admissions@mtu.edu",
            officialURL = "https://www.mtu.edu/admissions/",
            matchingOfficePrefixes = listOf("McAllister", "Welcome Center"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Undergraduate Admissions & Tour Welcome Lobby",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "mcallister-101", roomNumber = "Rm 101", title = "Undergraduate Admissions", subtitle = "McAllister Welcome Center • Admissions & Campus Visits", roleBadge = "Admissions Office", officeHours = "Open Now • 8:00 AM – 5:00 PM", phone = "906-487-2335", email = "admissions@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.34f), doorwayPoint = NormalizedPoint(0.59f, 0.33f)),
                        MTUFloorRoom(id = "mcallister-110", roomNumber = "Rm 110", title = "Husky Tour Presentation Hall", subtitle = "Daily Campus Tour Departure Lounge", roleBadge = "Visitor Lounge", officeHours = "Tours at 10:00 AM & 1:00 PM", phone = "906-487-2335", email = "admissions@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                )
            )
        ),

        // 10. Harold Meese Center (Public Safety & Police • Bldg #4)
        MTUBuilding(
            id = "meese",
            name = "Harold Meese Center (Public Safety & Police)",
            shortName = "Meese • Public Safety",
            buildingNumber = 4,
            category = MTULocationCategory.STUDENT_SUPPORT,
            latitude = 47.12046,
            longitude = -88.55290,
            primaryHighlight = "Public Safety and Police Services • 24/7 Dispatch",
            secondaryHighlight = "24/7 Campus Dispatch, Escort Service & Lost and Found",
            openHoursText = "Open 24 Hours • 24/7 Emergency Support",
            isOpenNow = true,
            walkMinutesOutdoor = 3,
            walkMinutesIndoor = 3,
            hasSkywalkAccess = false,
            skywalkRouteSummary = "Located on West College Ave right next to Administration Building (3 min walk)",
            phone = "906-487-2216",
            email = "psps@mtu.edu",
            officialURL = "https://www.mtu.edu/publicsafety/",
            matchingOfficePrefixes = listOf("Meese", "Widmaier", "MacInnes", "Public Safety"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Campus Police Headquarters & 24/7 Dispatch",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "widmaier-101", roomNumber = "Rm 101", title = "Public Safety and Police Services", subtitle = "Harold Meese Center • Non-Emergency & 24/7 Safety", roleBadge = "Campus Safety", officeHours = "Open 24 Hours", phone = "906-487-2216", email = "psps@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.34f), doorwayPoint = NormalizedPoint(0.59f, 0.33f))
                    )
                )
            )
        ),

        // 11. Student Development Complex (SDC • Bldg #24)
        MTUBuilding(
            id = "sdc",
            name = "Student Development Complex (SDC)",
            shortName = "SDC • Athletics",
            buildingNumber = 24,
            category = MTULocationCategory.TRANSIT_DINING,
            latitude = 47.11312,
            longitude = -88.54769,
            primaryHighlight = "Student Development Complex Main Office • Rm 100",
            secondaryHighlight = "MacInnes Ice Arena, Fitness Center & Varsity Pool",
            openHoursText = "Open Now • 6:00 AM – 10:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 8,
            walkMinutesIndoor = 7,
            hasSkywalkAccess = false,
            skywalkRouteSummary = "Walk south up MacInnes Drive or ride Husky Shuttle (8 min)",
            phone = "906-487-2578",
            email = "sdc@mtu.edu",
            officialURL = "https://www.michigantechhuskies.com/",
            matchingOfficePrefixes = listOf("Student Development Complex", "SDC"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • SDC Main Office, Ice Arena & Fitness Center",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "sdc-100", roomNumber = "Rm 100", title = "Student Development Complex (SDC)", subtitle = "Athletics, Recreation & Ticket Central • SDC Main Concourse", roleBadge = "Athletics & Rec", officeHours = "Open Now • 6:00 AM – 10:00 PM", phone = "906-487-2578", email = "sdc@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "sdc-120", roomNumber = "Arena", title = "John MacInnes Student Ice Arena", subtitle = "MTU Huskies Hockey & Open Skate • SDC West Wing", roleBadge = "Ice Arena", officeHours = "Event & Rec Hours", phone = "906-487-2073", email = "sdc@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                )
            )
        ),

        // 12. Lakeshore Center (Bldg #100)
        MTUBuilding(
            id = "lakeshore",
            name = "Lakeshore Center",
            shortName = "Lakeshore Center",
            buildingNumber = 100,
            category = MTULocationCategory.STUDENT_SUPPORT,
            latitude = 47.1214,
            longitude = -88.5562,
            primaryHighlight = "Human Resources Office • 2nd Floor (Rm 200)",
            secondaryHighlight = "Student Employment, Payroll & Sponsored Programs",
            openHoursText = "Open Now • 8:00 AM – 5:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 9,
            walkMinutesIndoor = 8,
            hasSkywalkAccess = false,
            skywalkRouteSummary = "Take City/Husky Shuttle west along Lakeshore Drive or walk via Waterfront Trail",
            phone = "906-487-2280",
            email = "hr-help@mtu.edu",
            officialURL = "https://www.mtu.edu/hr/",
            matchingOfficePrefixes = listOf("Lakeshore Center"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Waterfront Lobby & Enterprise Suites",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "lakeshore-100", roomNumber = "Rm 100", title = "Lakeshore Main Lobby & Innovation Hub", subtitle = "Waterfront Atrium • Lakeshore Center 1F", roleBadge = "Atrium Hub", officeHours = "Open 8:00 AM – 5:00 PM", phone = "906-487-2280", email = "hr-help@mtu.edu", rect = NormalizedRect(0.59f, 0.18f, 0.27f, 0.30f), doorwayPoint = NormalizedPoint(0.59f, 0.33f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "2F",
                    levelTitle = "2nd Floor • Human Resources, Payroll & Student Employment",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "lakeshore-200", roomNumber = "2nd Fl", title = "Human Resources Office", subtitle = "Lakeshore Center, 2nd Floor • Student Jobs, I-9 & Benefits", roleBadge = "Human Resources", officeHours = "Open Now • 8:00 AM – 5:00 PM", phone = "906-487-2280", email = "hr-help@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.34f), doorwayPoint = NormalizedPoint(0.59f, 0.33f))
                    )
                )
            )
        ),

        // 13. Hillside Place (Bldg #38)
        MTUBuilding(
            id = "hillside",
            name = "Hillside Place",
            shortName = "Hillside Place",
            buildingNumber = 38,
            category = MTULocationCategory.TRANSIT_DINING,
            latitude = 47.11622,
            longitude = -88.54533,
            primaryHighlight = "Upperclassmen Apartment Living • Rm 100",
            secondaryHighlight = "Hillside Community Lounge & Study Suites",
            openHoursText = "Open 24 Hours • Resident Card Access",
            isOpenNow = true,
            walkMinutesOutdoor = 4,
            walkMinutesIndoor = 4,
            hasSkywalkAccess = false,
            skywalkRouteSummary = "Walk south across Townsend Drive from Rekhi Hall / Fisher Hall (3 min walk)",
            phone = "906-487-2682",
            email = "housing@mtu.edu",
            officialURL = "https://www.mtu.edu/housing/",
            matchingOfficePrefixes = listOf("Hillside"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Hillside Community Center & Study Lounge",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "hillside-101", roomNumber = "Rm 101", title = "Hillside Place Front Desk & Commons", subtitle = "Apartment Style Residence Hall • Hillside 1F", roleBadge = "Campus Housing", officeHours = "Open 24 Hours", phone = "906-487-2682", email = "housing@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.34f), doorwayPoint = NormalizedPoint(0.59f, 0.33f))
                    )
                )
            )
        ),

        // 14. Fisher Hall (Bldg #15)
        MTUBuilding(
            id = "fisher",
            name = "Fisher Hall (Physics & Mathematical Sciences)",
            shortName = "Fisher Hall",
            buildingNumber = 15,
            category = MTULocationCategory.LEARNING_CENTERS,
            latitude = 47.11761,
            longitude = -88.54586,
            primaryHighlight = "Fisher 135 Lecture Auditorium & Math Learning Center • Rm 205",
            secondaryHighlight = "Physics Dept (Rm 118) & Math Sciences Office (Rm 306)",
            openHoursText = "Open Now • 7:00 AM – 11:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 4,
            walkMinutesIndoor = 3,
            hasSkywalkAccess = true,
            skywalkRouteSummary = "MUB → Library → Rekhi Hall 2F → Fisher Hall 2F Glass Skywalk Bridge (3 min heated walk)",
            phone = "906-487-2068",
            email = "mathdept@mtu.edu",
            officialURL = "https://www.mtu.edu/math/",
            matchingOfficePrefixes = listOf("Fisher"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Fisher 135 Main Auditorium & Physics Dept Office",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "fisher-135", roomNumber = "Rm 135", title = "Fisher 135 Lecture Auditorium", subtitle = "Campus Largest 480-Seat Lecture Hall & Film Board Theater", roleBadge = "Classroom", officeHours = "Lectures 8:00 AM – 5:00 PM • Movies Fri/Sat", phone = "906-487-2086", email = "physics@mtu.edu", rect = NormalizedRect(0.08f, 0.14f, 0.25f, 0.34f), doorwayPoint = NormalizedPoint(0.33f, 0.31f)),
                        MTUFloorRoom(id = "fisher-138", roomNumber = "Rm 138", title = "Fisher 138 Lecture Hall", subtitle = "Large Tiered STEM Lecture Hall • Fisher 1F", roleBadge = "Classroom", officeHours = "Lectures 8:00 AM – 5:00 PM", phone = "906-487-2086", email = "physics@mtu.edu", rect = NormalizedRect(0.08f, 0.52f, 0.25f, 0.28f), doorwayPoint = NormalizedPoint(0.33f, 0.66f)),
                        MTUFloorRoom(id = "fisher-118", roomNumber = "Rm 118", title = "Physics Department Main Office", subtitle = "Dr. Ravindra Pandey (Chair) & Advising • Fisher 118", roleBadge = "Physics Dept", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-2086", email = "physics@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.30f), doorwayPoint = NormalizedPoint(0.59f, 0.31f)),
                        MTUFloorRoom(id = "fisher-101", roomNumber = "Rm 128", title = "Physics Learning Center (PLC)", subtitle = "Walk-in Introductory Physics Coaching • Fisher 128", roleBadge = "Learning Center", officeHours = "Sun 7–9 PM; Mon–Thu 12–9 PM; Fri 11–3 PM", phone = "906-487-2086", email = "physics@mtu.edu", rect = NormalizedRect(0.59f, 0.50f, 0.27f, 0.28f), doorwayPoint = NormalizedPoint(0.59f, 0.64f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "2F",
                    levelTitle = "2nd Floor • Math Learning Center (MLC) & Rekhi Skywalk Bridge",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "fisher-205", roomNumber = "Rm 234", title = "Math Learning Center (MLC)", subtitle = "Calculus, Linear Algebra & Diff Eq Walk-in Tutoring • Fisher 234", roleBadge = "Learning Center", officeHours = "Mon–Thu 10 AM–9 PM; Fri 10–5; Sun 6–9", phone = "906-487-2068", email = "mlc@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "fisher-230", roomNumber = "Skywalk", title = "Fisher ↔ Rekhi 2nd-Floor Glass Skywalk", subtitle = "Heated Indoor Connector Bridge to Rekhi Hall 2F", roleBadge = "Winter Route", officeHours = "Open 24 Hours", phone = "906-487-2068", email = "mathdept@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.28f), doorwayPoint = NormalizedPoint(0.33f, 0.32f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "3F",
                    levelTitle = "3rd Floor • Mathematical Sciences Department & Statistics",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "fisher-306", roomNumber = "Rm 306", title = "Mathematical Sciences Main Office", subtitle = "Dr. Jiguang Sun (Chair) & Math Advising • Fisher 306", roleBadge = "Math Dept Hub", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-2068", email = "mathdept@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "fisher-320", roomNumber = "Rm 320", title = "Computational Math & Statistics Seminar Room", subtitle = "Colloquium & Graduate Instruction • Fisher 320", roleBadge = "Classroom", officeHours = "8:00 AM – 5:00 PM", phone = "906-487-2068", email = "mathdept@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.28f), doorwayPoint = NormalizedPoint(0.33f, 0.32f))
                    )
                )
            )
        ),

        // 15. Grover C. Dillman Hall (Bldg #14)
        MTUBuilding(
            id = "dillman",
            name = "Grover C. Dillman Hall (Civil, Env & First-Year Eng)",
            shortName = "Dillman Hall",
            buildingNumber = 14,
            category = MTULocationCategory.FACULTY_OFFICES,
            latitude = 47.11871,
            longitude = -88.54586,
            primaryHighlight = "Engineering Fundamentals & First-Year Learning Center • Rm 112",
            secondaryHighlight = "Civil, Environmental & Geospatial Engineering • Rm 201",
            openHoursText = "Open Now • 7:30 AM – 10:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 4,
            walkMinutesIndoor = 3,
            hasSkywalkAccess = true,
            skywalkRouteSummary = "Connected indoors between Dow Building (#8), EERC (#7), and M&M (#12)",
            phone = "906-487-2520",
            email = "cege@mtu.edu",
            officialURL = "https://www.mtu.edu/cege/",
            matchingOfficePrefixes = listOf("Dillman"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Engineering Fundamentals (ENG 1101/1102) & Learning Center",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "dillman-112", roomNumber = "Rm 112", title = "Engineering Fundamentals Main Office & EFLC", subtitle = "First-Year Engineering Advising & Coaching • Dillman 112", roleBadge = "Learning Center", officeHours = "Open Now • 8:00 AM – 5:00 PM", phone = "906-487-3057", email = "ef@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "dillman-104", roomNumber = "Rm 104", title = "First-Year Design Studio & MATLAB Lab", subtitle = "ENG 1101/1102 Collaborative Classroom • Dillman 104", roleBadge = "Computer Lab", officeHours = "Open 8:00 AM – 9:00 PM", phone = "906-487-3057", email = "ef@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "2F",
                    levelTitle = "2nd Floor • Civil, Environmental & Geospatial Engineering (CEGE)",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "dillman-201", roomNumber = "Rm 201", title = "CEGE Department Main Office & Advising", subtitle = "Dr. Audra Morse (Chair) & Undergrad Advising • Dillman 201", roleBadge = "CEGE Dept Hub", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-2520", email = "cege@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "dillman-214", roomNumber = "Rm 214", title = "Structural & Transportation Design Lab", subtitle = "Civil & Geospatial Senior Capstone Studio • Dillman 214", roleBadge = "Design Lab", officeHours = "Open 8:00 AM – 8:00 PM", phone = "906-487-2520", email = "cege@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                )
            )
        ),

        // 16. R. L. Smith Building (ME-EM • Bldg #20)
        MTUBuilding(
            id = "meem",
            name = "R. L. Smith Building (Mechanical & Aerospace Eng • ME-EM)",
            shortName = "ME-EM Tower",
            buildingNumber = 20,
            category = MTULocationCategory.FACULTY_OFFICES,
            latitude = 47.11976,
            longitude = -88.54935,
            primaryHighlight = "MAE Dept & Undergrad Advising • 2nd Floor (Rm 204)",
            secondaryHighlight = "Senior Capstone & Enterprise Design Studios • 1F & 3F",
            openHoursText = "Open Now • 7:00 AM – 10:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 3,
            walkMinutesIndoor = 2,
            hasSkywalkAccess = true,
            skywalkRouteSummary = "Directly across from MUB North Doors & connected via heated skywalk to Chem Sci (#19)",
            phone = "906-487-2551",
            email = "mae@mtu.edu",
            officialURL = "https://www.mtu.edu/mechanical/",
            matchingOfficePrefixes = listOf("ME-EM", "MEEM", "R. L. Smith", "R.L. Smith"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • ME-EM 111/112 Auditoriums & Machine Shop",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "meem-112", roomNumber = "Rm 112", title = "ME-EM 111 / 112 Lecture Auditoriums", subtitle = "Main Mechanical Engineering Lecture Halls • ME-EM 1F", roleBadge = "Classroom", officeHours = "Classes 8:00 AM – 5:00 PM", phone = "906-487-2551", email = "mae@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "meem-120", roomNumber = "Rm 120", title = " Aerospace & Clean Snowmobile Enterprise Bay", subtitle = "High-Bay Prototyping & Dynamometer Test Cells • ME-EM 1F", roleBadge = "Enterprise Lab", officeHours = "Open 8:00 AM – 9:00 PM", phone = "906-487-2551", email = "mae@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "2F",
                    levelTitle = "2nd Floor • MAE Department Main Office, Advising & Skywalk",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "meem-204", roomNumber = "Rm 204", title = "Mechanical & Aerospace Engineering Main Office", subtitle = "Dr. Jason Blough (Chair) & MAE Advising • ME-EM 204", roleBadge = "MAE Dept & Advising", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-2551", email = "mae@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "meem-215", roomNumber = "Rm 203", title = "ME Learning Center (MELC)", subtitle = "Statics, Mechanics of Materials & Dynamics Coaching • ME-EM 203", roleBadge = "Learning Center", officeHours = "Mon–Wed 10 AM–4 PM; Thu 1–4 PM", phone = "906-487-2551", email = "mae@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                )
            )
        ),

        // 17. Dow Environmental Sciences and Engineering Building (Bldg #8)
        MTUBuilding(
            id = "dow",
            name = "Dow Environmental Sciences and Engineering Building",
            shortName = "Dow Building",
            buildingNumber = 8,
            category = MTULocationCategory.FACULTY_OFFICES,
            latitude = 47.11970,
            longitude = -88.54627,
            primaryHighlight = "Biological Sciences (Rm 740) & Geological/Mining Eng (Rm 630)",
            secondaryHighlight = "Teaching Greenhouse Conservatory & GLRC Skywalk Bridge",
            openHoursText = "Open Now • 7:00 AM – 10:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 4,
            walkMinutesIndoor = 3,
            hasSkywalkAccess = true,
            skywalkRouteSummary = "Connected indoors to EERC (#7), Dillman (#14), and the U.S. 41 Skywalk Overpass to GLRC (#102)",
            phone = "906-487-2025",
            email = "biosci@mtu.edu",
            officialURL = "https://www.mtu.edu/biological/",
            matchingOfficePrefixes = listOf("Dow"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "6F",
                    levelTitle = "6th Floor • Geological & Mining Engineering & US-41 Skywalk",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "dow-630", roomNumber = "Rm 630", title = "Geological & Mining Engineering and Sciences (GMES)", subtitle = "Dr. Aleksey Smirnov (Chair) & Advising • Dow 630", roleBadge = "GMES Dept Hub", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-2531", email = "gmes@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "dow-641", roomNumber = "Rm 641", title = "Dow 641 & 642 Lecture Auditoriums", subtitle = "Main Environmental & Earth Sciences Lecture Halls", roleBadge = "Classroom", officeHours = "Classes 8:00 AM – 5:00 PM", phone = "906-487-2531", email = "gmes@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "7F",
                    levelTitle = "7th Floor • Biological Sciences Department & Pre-Health Advising",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "dow-740", roomNumber = "Rm 740", title = "Biological Sciences Main Office & Pre-Health", subtitle = "Dr. Casey Huckins (Chair) & Biology Advising • Dow 740", roleBadge = "Biology Dept Hub", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-2025", email = "biosci@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "dow-710", roomNumber = "Rm 744", title = "Biological Sciences Learning Center (BLC)", subtitle = "Intro Biology, Anatomy & Microbiology Coaching • Dow 744", roleBadge = "Learning Center", officeHours = "Mon–Thu 11 AM–9 PM; Fri 11–3; Sun 7–9", phone = "906-487-2025", email = "biosci@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                )
            )
        ),

        // 18. Chemical Sciences and Engineering Building (Bldg #19)
        MTUBuilding(
            id = "chemsci",
            name = "Chemical Sciences and Engineering Building",
            shortName = "Chem Sci",
            buildingNumber = 19,
            category = MTULocationCategory.LEARNING_CENTERS,
            latitude = 47.11969,
            longitude = -88.54837,
            primaryHighlight = "Chemistry Learning Center (Rm 208) & Chem Eng Office (Rm 203)",
            secondaryHighlight = "Bridged directly to H-STEM Complex (#114) & ME-EM (#20)",
            openHoursText = "Open Now • 7:30 AM – 10:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 3,
            walkMinutesIndoor = 2,
            hasSkywalkAccess = true,
            skywalkRouteSummary = "Directly connected indoors to H-STEM Complex (#114), ME-EM (#20), and EERC (#7)",
            phone = "906-487-2047",
            email = "chemeng@mtu.edu",
            officialURL = "https://www.mtu.edu/chemical/",
            matchingOfficePrefixes = listOf("Chemical Sciences", "Chem Sci"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Chemistry Department Office & Unit Operations Lab",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "chem-101", roomNumber = "Rm 101", title = "Chemistry Department Main Office", subtitle = "Dr. Athar Ata (Chair) & Chemistry Advising • Chem Sci 101", roleBadge = "Chemistry Dept", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-2048", email = "chemistry@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "chem-115", roomNumber = "Rm 115", title = "Process Control & Unit Operations Pilot Plant", subtitle = "Two-Story Chemical Engineering Pilot Lab • Chem Sci 1F", roleBadge = "Research Lab", officeHours = "8:00 AM – 6:00 PM", phone = "906-487-2047", email = "chemeng@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "2F",
                    levelTitle = "2nd Floor • Chemistry Learning Center (CLC) & Chemical Eng Office",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "chem-208", roomNumber = "Rm 208", title = "Chemistry Learning Center (CLC)", subtitle = "Walk-in Gen Chem & Organic Chem Coaching • Chem Sci 208", roleBadge = "Learning Center", officeHours = "Open Now • 9:00 AM – 5:00 PM", phone = "906-487-2048", email = "clc@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "chem-203", roomNumber = "Rm 203", title = "Chemical Engineering Main Office", subtitle = "Dr. Michael Mullins (Chair) & ChE Advising • Chem Sci 203", roleBadge = "Chem Eng Dept", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-2047", email = "chemeng@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                )
            )
        ),

        // 19. H-STEM Engineering and Health Technologies Complex (Bldg #114)
        MTUBuilding(
            id = "hstem",
            name = "H-STEM Engineering and Health Technologies Complex",
            shortName = "H-STEM Complex",
            buildingNumber = 114,
            category = MTULocationCategory.LEARNING_CENTERS,
            latitude = 47.11912,
            longitude = -88.54802,
            primaryHighlight = "Biomedical Engineering & Kinesiology Research Suites",
            secondaryHighlight = "Newest Campus Facility (2024) • Shared Laser & Cell Labs",
            openHoursText = "Open Now • 7:30 AM – 10:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 3,
            walkMinutesIndoor = 2,
            hasSkywalkAccess = true,
            skywalkRouteSummary = "Directly adjoins Chemical Sciences (#19) on the north edge of the Campus Mall",
            phone = "906-487-2772",
            email = "bme@mtu.edu",
            officialURL = "https://www.mtu.edu/biomedical/",
            matchingOfficePrefixes = listOf("H-STEM", "HSTEM"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Kinesiology & Integrative Physiology (KIP) & Atrium",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "hstem-101", roomNumber = "Rm 101", title = "H-STEM Collaborative Atrium & KIP Labs", subtitle = "Human Biomechanics, Neuromechanics & Exercise Physiology", roleBadge = "Research Lab", officeHours = "Open Now • 8:00 AM – 6:00 PM", phone = "906-487-2772", email = "kip@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "hstem-120", roomNumber = "Rm 120", title = "Shared Laser & Advanced Microscopy Facility", subtitle = "Core Bio-Imaging & Photonics Suite • H-STEM 1F", roleBadge = "Research Lab", officeHours = "Open 8:00 AM – 6:00 PM", phone = "906-487-2772", email = "bme@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "2F",
                    levelTitle = "2nd Floor • Biomedical Engineering (BME) & Tissue Engineering",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "hstem-204", roomNumber = "Rm 204", title = "Biomedical Engineering Department Suite", subtitle = "Dr. Sean Kirkpatrick (Chair) & BME Advising • H-STEM 2F", roleBadge = "BME Dept Hub", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-2772", email = "bme@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f))
                    )
                )
            )
        ),

        // 20. Minerals and Materials Engineering Building (M&M • Bldg #12)
        MTUBuilding(
            id = "mm",
            name = "Minerals and Materials Engineering Building (M&M)",
            shortName = "M&M Building",
            buildingNumber = 12,
            category = MTULocationCategory.FACULTY_OFFICES,
            latitude = 47.11847,
            longitude = -88.54463,
            primaryHighlight = "Materials Science & Engineering (Rm 312) & Foundry Corridor",
            secondaryHighlight = "Presque Isle 21-Ton Float Copper Boulder Outside North Plaza",
            openHoursText = "Open Now • 7:30 AM – 10:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 5,
            walkMinutesIndoor = 4,
            hasSkywalkAccess = true,
            skywalkRouteSummary = "Eastern anchor of the main indoor academic spine via Dillman Hall (#14) and Dow (#8)",
            phone = "906-487-2630",
            email = "mse@mtu.edu",
            officialURL = "https://www.mtu.edu/materials/",
            matchingOfficePrefixes = listOf("M&M", "Minerals and Materials"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Metal Casting Foundry & Materials Characterization",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "mm-u113", roomNumber = "Rm U113", title = "M&M U113 Lecture Auditorium", subtitle = "Main Materials Engineering Lecture Hall • M&M 1F", roleBadge = "Classroom", officeHours = "Classes 8:00 AM – 5:00 PM", phone = "906-487-2630", email = "mse@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "mm-105", roomNumber = "Rm 105", title = "Metal Casting Foundry & Electron Microscopy Lab", subtitle = "Melt Deck, SEM/TEM & Alloy Processing • M&M 1F", roleBadge = "Research Lab", officeHours = "8:00 AM – 5:00 PM", phone = "906-487-2630", email = "mse@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "3F",
                    levelTitle = "3rd Floor • Materials Science & Engineering Main Office",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "mm-312", roomNumber = "Rm 312", title = "Materials Science & Engineering Main Office", subtitle = "MSE Department Chair & Undergraduate Advising • M&M 312", roleBadge = "MSE Dept Hub", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-2630", email = "mse@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f))
                    )
                )
            )
        ),

        // 21. Walker Arts and Humanities Center (Bldg #11)
        MTUBuilding(
            id = "walker",
            name = "Walker Arts and Humanities Center",
            shortName = "Walker Center",
            buildingNumber = 11,
            category = MTULocationCategory.LEARNING_CENTERS,
            latitude = 47.11695,
            longitude = -88.54251,
            primaryHighlight = "MTU Writing Center (Rm 107) & Humanities Dept (Rm 319)",
            secondaryHighlight = "McArdle Black Box Theatre (2F) & Overlooks Broomball Rinks",
            openHoursText = "Open Now • 7:30 AM – 10:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 6,
            walkMinutesIndoor = 5,
            hasSkywalkAccess = true,
            skywalkRouteSummary = "Directly connected indoors to the Rozsa Center for the Performing Arts (#10)",
            phone = "906-487-2007",
            email = "humanities@mtu.edu",
            officialURL = "https://www.mtu.edu/humanities/",
            matchingOfficePrefixes = listOf("Walker"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Michigan Tech Writing Center & Modern Languages",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "walker-107", roomNumber = "Rm 107", title = "Michigan Tech Writing Center", subtitle = "One-on-One Composition, Resume & Thesis Coaching • Walker 107", roleBadge = "Learning Center", officeHours = "Open Now • 10:00 AM – 5:00 PM", phone = "906-487-2582", email = "writingcenter@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "walker-120", roomNumber = "Rm 120", title = "Visual & Performing Arts Main Office", subtitle = "Theatre, Music, Sound Design & Audio Production • Walker 120", roleBadge = "VPA Dept Hub", officeHours = "Open 8:00 AM – 4:30 PM", phone = "906-487-2067", email = "vpa@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "2F",
                    levelTitle = "2nd Floor • McArdle Theatre & Rozsa Center Indoor Concourse",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "walker-207", roomNumber = "Rm 207", title = "McArdle Black Box Theatre", subtitle = "Experimental Theatre & Sound Stage • Walker 207", roleBadge = "Event Space", officeHours = "Performance & Rehearsal Hours", phone = "906-487-2067", email = "vpa@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f))
                    )
                ),
                MTUFloorLevel(
                    levelCode = "3F",
                    levelTitle = "3rd Floor • Humanities Department & College of Sciences & Arts",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "walker-319", roomNumber = "Rm 319", title = "Humanities Department Main Office", subtitle = "Composition, Technical Communication & Philosophy • Walker 319", roleBadge = "Humanities Dept", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-2007", email = "humanities@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f))
                    )
                )
            )
        ),

        // 22. Rozsa Center for the Performing Arts (Bldg #10)
        MTUBuilding(
            id = "rozsa",
            name = "Rozsa Center for the Performing Arts",
            shortName = "Rozsa Center",
            buildingNumber = 10,
            category = MTULocationCategory.TRANSIT_DINING,
            latitude = 47.11711,
            longitude = -88.54165,
            primaryHighlight = "1,100-Seat Concert Hall & Main Stage Auditorium",
            secondaryHighlight = "Rozsa Art Gallery (A-Space) & Box Office Lobby",
            openHoursText = "Open Now • Box Office 11:00 AM – 5:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 7,
            walkMinutesIndoor = 6,
            hasSkywalkAccess = true,
            skywalkRouteSummary = "Connected directly to Walker Arts & Humanities Center (#11) via indoor concourse",
            phone = "906-487-3200",
            email = "rozsa@mtu.edu",
            officialURL = "https://www.mtu.edu/rozsa/",
            matchingOfficePrefixes = listOf("Rozsa"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Rozsa Concert Hall, Art Gallery & Box Office",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "rozsa-100", roomNumber = "Lobby", title = "Rozsa Box Office & A-Space Art Gallery", subtitle = "Performing Arts Tickets & Contemporary Exhibitions • Rozsa 1F", roleBadge = "Event Space", officeHours = "Mon–Fri 11:00 AM – 5:00 PM", phone = "906-487-3200", email = "rozsa@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "rozsa-hall", roomNumber = "Stage", title = "Rozsa Main Concert Auditorium", subtitle = "Keweenaw Symphony Orchestra, Jazz Lab Band & Touring Shows", roleBadge = "Event Space", officeHours = "Show Nights & Rehearsals", phone = "906-487-3200", email = "rozsa@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                )
            )
        ),

        // 23. Douglass Houghton Hall (DHH • Bldg #31)
        MTUBuilding(
            id = "dhh",
            name = "Douglass Houghton Hall (DHH)",
            shortName = "DHH",
            buildingNumber = 31,
            category = MTULocationCategory.TRANSIT_DINING,
            latitude = 47.11805,
            longitude = -88.54354,
            primaryHighlight = "Historic Collegiate Gothic Residence Hall (Est. 1939)",
            secondaryHighlight = "DHH Ballroom, Study Commons & Overlooks Broomball Rinks",
            openHoursText = "Open 24 Hours • Resident HuskyCard Access",
            isOpenNow = true,
            walkMinutesOutdoor = 5,
            walkMinutesIndoor = 5,
            hasSkywalkAccess = false,
            skywalkRouteSummary = "Just east of Fisher Hall (#15) and M&M (#12) bordering the Walker Lawn Broomball Rinks",
            phone = "906-487-2682",
            email = "housing@mtu.edu",
            officialURL = "https://www.mtu.edu/housing/",
            matchingOfficePrefixes = listOf("Douglass Houghton", "DHH"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • DHH Historic Ballroom, Reception Desk & Kitchen",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "dhh-101", roomNumber = "Rm 101", title = "DHH Main Reception & Historic Ballroom", subtitle = "Community Piano Lounge & Resident Services • DHH 1F", roleBadge = "Campus Housing", officeHours = "Open 24 Hours", phone = "906-487-2682", email = "housing@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.34f), doorwayPoint = NormalizedPoint(0.59f, 0.33f))
                    )
                )
            )
        ),

        // 24. U. J. Noblet Forestry Building (Bldg #18)
        MTUBuilding(
            id = "noblet",
            name = "U. J. Noblet Forestry Building (CFRES)",
            shortName = "Noblet Forestry",
            buildingNumber = 18,
            category = MTULocationCategory.FACULTY_OFFICES,
            latitude = 47.11456,
            longitude = -88.54771,
            primaryHighlight = "College of Forest Resources & Environmental Science • Rm 114",
            secondaryHighlight = "Forestry Greenhouse, GIS Spatial Lab & Wood Atrium",
            openHoursText = "Open Now • 7:30 AM – 9:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 6,
            walkMinutesIndoor = 6,
            hasSkywalkAccess = false,
            skywalkRouteSummary = "Walk south up MacInnes Drive past Hillside Place or ride theSDC Shuttle (6 min)",
            phone = "906-487-2454",
            email = "cfres@mtu.edu",
            officialURL = "https://www.mtu.edu/forest/",
            matchingOfficePrefixes = listOf("Noblet", "Forestry"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • CFRES Dean's Suite, Advising & Timber Atrium",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "noblet-114", roomNumber = "Rm 114", title = "CFRES Main Office & Student Advising", subtitle = "Dr. David Flaspohler (Dean) & Forestry/Ecology Advising • Noblet 114", roleBadge = "Forestry Dept Hub", officeHours = "Open Now • 8:00 AM – 4:30 PM", phone = "906-487-2454", email = "cfres@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "noblet-140", roomNumber = "Rm 140", title = "GIS & Remote Sensing Spatial Lab", subtitle = "Environmental Data & LiDAR Mapping Studio • Noblet 140", roleBadge = "Computer Lab", officeHours = "Open 8:00 AM – 8:00 PM", phone = "906-487-2454", email = "cfres@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                )
            )
        ),

        // 25. West & East McNair Residence Halls (Bldg #40)
        MTUBuilding(
            id = "mcnair",
            name = "West and East McNair Residence Halls",
            shortName = "McNair Halls",
            buildingNumber = 40,
            category = MTULocationCategory.TRANSIT_DINING,
            latitude = 47.11552,
            longitude = -88.53967,
            primaryHighlight = "McNair Dining Hall & Copper Corner Market",
            secondaryHighlight = "East Campus Residence Complex on Cliff Drive",
            openHoursText = "Open Now • Dining 7:00 AM – 8:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 8,
            walkMinutesIndoor = 7,
            hasSkywalkAccess = false,
            skywalkRouteSummary = "East of Wadsworth Hall (#32) along Cliff Drive; served by the East Residence Shuttle",
            phone = "906-487-2682",
            email = "housing@mtu.edu",
            officialURL = "https://www.mtu.edu/housing/",
            matchingOfficePrefixes = listOf("McNair"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • McNair Dining Room, Copper Corner & Reception",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "mcnair-101", roomNumber = "Dining", title = "McNair Dining Room & Copper Corner Market", subtitle = "All-You-Care-To-Eat Residential Dining & Market • McNair 1F", roleBadge = "Dining Hall", officeHours = "Open Now • 7:00 AM – 8:00 PM", phone = "906-487-2682", email = "dining@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.34f), doorwayPoint = NormalizedPoint(0.59f, 0.33f))
                    )
                )
            )
        ),

        // 26. Hamawand Health and Wellness Center (Bldg #3)
        MTUBuilding(
            id = "wellness",
            name = "Hamawand Health and Wellness Center",
            shortName = "Hamawand Wellness",
            buildingNumber = 3,
            category = MTULocationCategory.STUDENT_SUPPORT,
            latitude = 47.11975,
            longitude = -88.55045,
            primaryHighlight = "Center for Student Mental Health & Well-Being",
            secondaryHighlight = "Husky FAN Food Pantry & Health Promotion Suite",
            openHoursText = "Open Now • 8:00 AM – 5:00 PM",
            isOpenNow = true,
            walkMinutesOutdoor = 2,
            walkMinutesIndoor = 2,
            hasSkywalkAccess = false,
            skywalkRouteSummary = "Centrally located between Administration Building (#1) and MUB (#34)",
            phone = "906-487-2538",
            email = "counseling@mtu.edu",
            officialURL = "https://www.mtu.edu/well-being/",
            matchingOfficePrefixes = listOf("Hamawand", "Wellness"),
            floors = listOf(
                MTUFloorLevel(
                    levelCode = "1F",
                    levelTitle = "1st Floor • Student Mental Health, Counseling & Husky FAN Pantry",
                    elevatorPoint = NormalizedPoint(0.45f, 0.78f),
                    hallwaySpineX = 0.56f,
                    rooms = listOf(
                        MTUFloorRoom(id = "wellness-101", roomNumber = "Rm 101", title = "Student Mental Health & Well-Being Reception", subtitle = "Confidential Counseling, Workshops & Crisis Care • Bldg #3", roleBadge = "Health & Wellness", officeHours = "Open Now • 8:00 AM – 5:00 PM", phone = "906-487-2538", email = "counseling@mtu.edu", rect = NormalizedRect(0.59f, 0.16f, 0.27f, 0.32f), doorwayPoint = NormalizedPoint(0.59f, 0.32f)),
                        MTUFloorRoom(id = "wellness-110", roomNumber = "Rm 110", title = "Husky FAN (Food Access Network) Pantry", subtitle = "Free Campus Food Pantry for Students • Hamawand Wellness 1F", roleBadge = "Student Support", officeHours = "Open Daily with HuskyCard", phone = "906-487-2538", email = "huskyfan@mtu.edu", rect = NormalizedRect(0.08f, 0.18f, 0.25f, 0.30f), doorwayPoint = NormalizedPoint(0.33f, 0.33f))
                    )
                )
            )
        )
    )

    fun matchLocation(locationText: String): BuildingRoomMatch? {
        val trimmed = locationText.trim()
        if (trimmed.isEmpty()) return null
        for (building in buildings) {
            val matchesName =
                building.matchingOfficePrefixes.any { trimmed.contains(it, ignoreCase = true) } ||
                    trimmed.contains(building.shortName, ignoreCase = true) ||
                    trimmed.contains(building.name, ignoreCase = true) ||
                    trimmed.contains(building.id, ignoreCase = true)
            if (matchesName) {
                for (floor in building.floors) {
                    val roomMatch = floor.rooms.firstOrNull { room ->
                        val cleanNum = room.roomNumber.replace("Rm ", "").trim()
                        cleanNum.isNotEmpty() && trimmed.contains(cleanNum, ignoreCase = true)
                    }
                    if (roomMatch != null) {
                        return BuildingRoomMatch(building, floor.levelCode, roomMatch)
                    }
                }
                val digits = trimmed.split(Regex("[^0-9]+")).firstOrNull { it.length == 3 }
                if (digits != null) {
                    val floorCode = "${digits.first()}F"
                    val floor = building.floors.firstOrNull { it.levelCode == floorCode }
                    if (floor != null) {
                        return BuildingRoomMatch(building, floor.levelCode, floor.rooms.firstOrNull())
                    }
                }
                val fallbackFloor = building.floors.firstOrNull()
                return BuildingRoomMatch(building, fallbackFloor?.levelCode, fallbackFloor?.rooms?.firstOrNull())
            }
        }
        return null
    }

    fun matchBuilding(contact: Contact): BuildingRoomMatch? {
        val office = contact.office ?: return null
        for (building in buildings) {
            if (building.matchingOfficePrefixes.any { office.contains(it, ignoreCase = true) }) {
                // 1. Try matching by exact person/office name or email first
                for (floor in building.floors) {
                    val nameOrEmailMatch = floor.rooms.firstOrNull { room ->
                        room.email.equals(contact.email, ignoreCase = true) ||
                            room.title.contains(contact.name, ignoreCase = true) ||
                            contact.name.contains(room.title, ignoreCase = true) ||
                            room.subtitle.contains(contact.name, ignoreCase = true)
                    }
                    if (nameOrEmailMatch != null) {
                        return BuildingRoomMatch(building, floor.levelCode, nameOrEmailMatch)
                    }
                }
                // 2. Match by exact room token
                for (floor in building.floors) {
                    val roomMatch = floor.rooms.firstOrNull { room ->
                        val cleanNum = room.roomNumber.replace("Rm ", "").trim()
                        office.contains(cleanNum, ignoreCase = true)
                    }
                    if (roomMatch != null) {
                        return BuildingRoomMatch(building, floor.levelCode, roomMatch)
                    }
                }
                // 3. Infer floor code from 3-digit room number if present
                val digits = office.split(Regex("[^0-9]+")).firstOrNull { it.length == 3 }
                if (digits != null) {
                    val floorCode = "${digits.first()}F"
                    val floor = building.floors.firstOrNull { it.levelCode == floorCode }
                    if (floor != null) {
                        return BuildingRoomMatch(building, floor.levelCode, floor.rooms.firstOrNull())
                    }
                }
                val fallbackFloor = building.floors.firstOrNull()
                return BuildingRoomMatch(building, fallbackFloor?.levelCode, fallbackFloor?.rooms?.firstOrNull())
            }
        }
        return null
    }
}
