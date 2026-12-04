package com.locistoa.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.locistoa.app.data.Contact
import com.locistoa.app.data.ContactRepository
import com.locistoa.app.data.LociKeywordSearch
import com.locistoa.app.data.LatLngCoord
import com.locistoa.app.data.MTUBuilding
import com.locistoa.app.data.MTUCampusData
import com.locistoa.app.data.MTUFloorRoom
import com.locistoa.app.data.MTULocationCategory
import com.locistoa.app.ui.theme.LociBrandState
import kotlin.math.max

data class OfficeSearchMatch(
    val id: String,
    val building: MTUBuilding,
    val floorCode: String,
    val room: MTUFloorRoom,
    val label: String
)

data class AndroidCampusZonePreset(
    val id: String,
    val title: String,
    val centerLat: Double,
    val centerLon: Double,
    val targetZoom: Float
)

private val androidCampusZones = listOf(
    AndroidCampusZonePreset("core", "Core Mall", 47.11855, -88.54710, 1.65f),
    AndroidCampusZonePreset("eng", "North Eng Row", 47.11945, -88.54710, 1.85f),
    AndroidCampusZonePreset("west", "West Admin & MUB", 47.11965, -88.55040, 1.85f),
    AndroidCampusZonePreset("east", "East Arts & Dorms", 47.11685, -88.54240, 1.70f),
    AndroidCampusZonePreset("waterfront", "GLRC Waterfront", 47.12065, -88.54620, 1.85f),
    AndroidCampusZonePreset("south", "South SDC & Forestry", 47.11350, -88.54680, 1.50f),
    AndroidCampusZonePreset("all", "Full Campus", 47.11680, -88.54740, 1.0f)
)

private const val MAP_MIN_LON = -88.5568
private const val MAP_MAX_LON = -88.5380
private const val MAP_MIN_LAT = 47.1105
private const val MAP_MAX_LAT = 47.1220

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    focusedContact: Contact? = null,
    initialBuildingId: String? = null,
    nextClassQuickRoute: Pair<String, String>? = null,
    isEmbeddedInTab: Boolean = false,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lociBackground = LociBrandState.background
    val lociAccent = LociBrandState.accent

    val initialMatch = remember(focusedContact) {
        focusedContact?.let { MTUCampusData.matchBuilding(it) }
    }

    val initialBuilding = remember(initialMatch, initialBuildingId) {
        initialMatch?.building
            ?: initialBuildingId?.let { bId ->
                MTUCampusData.buildings.firstOrNull {
                    it.id == bId || (it.id == "library" && bId == "lib") || (it.id == "chemsci" && bId == "chem")
                }
            }
            ?: MTUCampusData.buildings.first()
    }

    var contacts by remember { mutableStateOf(ContactRepository.fallbackContacts) }
    var searchText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MTULocationCategory.ALL) }
    var selectedBuilding by remember(initialBuilding) { mutableStateOf(initialBuilding) }
    var winterSkywalkMode by remember { mutableStateOf(false) }
    var showActiveWalkingRoute by remember { mutableStateOf(false) }
    var showReferenceLandmarks by remember { mutableStateOf(false) }
    var satelliteAtmosphericMode by remember { mutableStateOf(false) }
    var showBuildingDetails by remember { mutableStateOf(false) }
    var showZonesMenu by remember { mutableStateOf(false) }
    var selectedZoneId by remember { mutableStateOf("core") }

    var showingIndoorMap by remember(initialMatch) { mutableStateOf(initialMatch != null) }
    var openedDirectlyToIndoor by remember(initialMatch) { mutableStateOf(initialMatch != null) }
    var indoorTargetFloor by remember(initialMatch, initialBuilding) {
        mutableStateOf(initialMatch?.floorCode ?: initialBuilding.floors.firstOrNull()?.levelCode ?: "1F")
    }
    var indoorTargetRoom by remember(initialMatch, initialBuilding) {
        mutableStateOf(initialMatch?.room ?: initialBuilding.floors.firstOrNull()?.rooms?.firstOrNull())
    }

    // Pan, Zoom & actual viewport dimensions for accurate coordinate centering
    var mapZoom by remember { mutableFloatStateOf(1.55f) }
    var mapPanX by remember { mutableFloatStateOf(0f) }
    var mapPanY by remember { mutableFloatStateOf(0f) }
    var viewportW by remember { mutableFloatStateOf(900f) }
    var viewportH by remember { mutableFloatStateOf(900f) }

    fun clampPan(px: Float, py: Float, zoom: Float): Pair<Float, Float> {
        val maxX = max(60f, viewportW * (zoom - 0.85f) * 0.55f)
        val maxY = max(60f, viewportH * (zoom - 0.85f) * 0.55f)
        return px.coerceIn(-maxX, maxX) to py.coerceIn(-maxY, maxY)
    }

    fun centerOnCoord(lat: Double, lon: Double, zoom: Float) {
        val normX = ((lon - MAP_MIN_LON) / (MAP_MAX_LON - MAP_MIN_LON)).toFloat()
        val normY = (1.0 - (lat - MAP_MIN_LAT) / (MAP_MAX_LAT - MAP_MIN_LAT)).toFloat()
        val baseX = viewportW * (0.08f + normX * 0.84f)
        val baseY = viewportH * (0.10f + normY * 0.80f)
        val rawX = (viewportW / 2f - baseX) * zoom
        val rawY = (viewportH / 2f - baseY) * zoom
        mapZoom = zoom
        val (cx, cy) = clampPan(rawX, rawY, zoom)
        mapPanX = cx
        mapPanY = cy
    }

    LaunchedEffect(Unit) {
        ContactRepository.fetchContacts().onSuccess { fetched ->
            contacts = fetched
        }
    }

    LaunchedEffect(initialBuildingId, viewportW, viewportH) {
        if (initialBuildingId != null && viewportW > 100f) {
            MTUCampusData.buildings.firstOrNull {
                it.id == initialBuildingId || (it.id == "library" && initialBuildingId == "lib") || (it.id == "chemsci" && initialBuildingId == "chem")
            }?.let { b ->
                selectedBuilding = b
                centerOnCoord(b.latitude, b.longitude, 1.8f)
            }
        }
    }

    val trimmedSearch = searchText.trim()

    val filteredBuildings = remember(selectedCategory, trimmedSearch, contacts) {
        val categoryFiltered = MTUCampusData.buildings.filter { building ->
            (selectedCategory == MTULocationCategory.ALL) || (building.category == selectedCategory)
        }
        if (trimmedSearch.isEmpty()) {
            categoryFiltered
        } else {
            val scored = mutableListOf<Triple<MTUBuilding, Int, Int>>()
            categoryFiltered.forEachIndexed { idx, building ->
                val prefixText = building.matchingOfficePrefixes.joinToString(" ")
                var bestScore = LociKeywordSearch.score(
                    query = trimmedSearch,
                    primary = "${building.name} ${building.shortName}",
                    secondary = "#${building.buildingNumber} ${building.buildingNumber} ${building.primaryHighlight} ${building.secondaryHighlight}",
                    keywords = prefixText
                )

                for (floor in building.floors) {
                    for (room in floor.rooms) {
                        val roomExtra = LociKeywordSearch.personExtraKeywords(name = room.title, email = room.email, fac = null)
                        val s = LociKeywordSearch.score(
                            query = trimmedSearch,
                            primary = "${room.title} ${room.roomNumber}",
                            secondary = "${building.name} ${building.shortName} ${room.subtitle} ${room.roleBadge} ${room.email} ${floor.levelCode}",
                            keywords = "$prefixText $roomExtra"
                        )
                        if (s != null && (bestScore == null || s > bestScore)) {
                            bestScore = s
                        }
                    }
                }

                for (contact in contacts) {
                    val office = contact.office.orEmpty()
                    if (building.matchingOfficePrefixes.none { prefix -> office.contains(prefix, ignoreCase = true) }) {
                        continue
                    }
                    val extraKw = LociKeywordSearch.personExtraKeywords(name = contact.name, email = contact.email, fac = null)
                    val s = LociKeywordSearch.score(
                        query = trimmedSearch,
                        primary = contact.name,
                        secondary = "${contact.role} ${contact.department} $office ${contact.email} ${building.name} ${building.shortName}",
                        keywords = "$prefixText $extraKw"
                    )
                    if (s != null && (bestScore == null || s > bestScore)) {
                        bestScore = s
                    }
                }

                if (bestScore != null) {
                    scored.add(Triple(building, bestScore, idx))
                }
            }
            scored.sortWith(compareByDescending<Triple<MTUBuilding, Int, Int>> { it.second }.thenBy { it.third })
            scored.map { it.first }
        }
    }

    val matchingOfficeResults = remember(trimmedSearch, contacts) {
        if (trimmedSearch.isEmpty()) {
            emptyList()
        } else {
            val scoredResults = mutableListOf<Triple<OfficeSearchMatch, Int, Int>>()
            val seen = mutableSetOf<String>()
            var order = 0
            for (building in MTUCampusData.buildings) {
                val prefixText = building.matchingOfficePrefixes.joinToString(" ")
                for (floor in building.floors) {
                    for (room in floor.rooms) {
                        val roomExtra = LociKeywordSearch.personExtraKeywords(name = room.title, email = room.email, fac = null)
                        val s = LociKeywordSearch.score(
                            query = trimmedSearch,
                            primary = "${room.title} ${room.roomNumber}",
                            secondary = "${building.name} ${building.shortName} ${room.subtitle} ${room.roleBadge} ${room.email} ${floor.levelCode}",
                            keywords = "$prefixText $roomExtra"
                        )
                        if (s != null && seen.add(room.id)) {
                            scoredResults.add(
                                Triple(
                                    OfficeSearchMatch(
                                        id = room.id,
                                        building = building,
                                        floorCode = floor.levelCode,
                                        room = room,
                                        label = "${room.title} · ${room.roomNumber}"
                                    ),
                                    s,
                                    order++
                                )
                            )
                        }
                    }
                }
            }
            for (contact in contacts) {
                val extraKw = LociKeywordSearch.personExtraKeywords(name = contact.name, email = contact.email, fac = null)
                val s = LociKeywordSearch.score(
                    query = trimmedSearch,
                    primary = contact.name,
                    secondary = "${contact.role} ${contact.department} ${contact.office.orEmpty()} ${contact.email}",
                    keywords = extraKw
                )
                if (s != null) {
                    val m = MTUCampusData.matchBuilding(contact)
                    if (m != null && m.room != null && seen.add("c-${contact.id}")) {
                        scoredResults.add(
                            Triple(
                                OfficeSearchMatch(
                                    id = "c-${contact.id}",
                                    building = m.building,
                                    floorCode = m.floorCode ?: "1F",
                                    room = m.room,
                                    label = "${contact.name} · ${m.room.roomNumber}"
                                ),
                                s,
                                order++
                            )
                        )
                    }
                }
            }
            scoredResults.sortWith(compareByDescending<Triple<OfficeSearchMatch, Int, Int>> { it.second }.thenBy { it.third })
            scoredResults.take(8).map { it.first }
        }
    }

    fun openOfficeDirectly(building: MTUBuilding, floorCode: String, room: MTUFloorRoom) {
        selectedBuilding = building
        indoorTargetFloor = floorCode
        indoorTargetRoom = room
        openedDirectlyToIndoor = false
        showingIndoorMap = true
    }

    fun openIndoorFloorPlan(building: MTUBuilding) {
        indoorTargetFloor = building.floors.firstOrNull()?.levelCode ?: "1F"
        indoorTargetRoom = building.floors.firstOrNull()?.rooms?.firstOrNull()
        openedDirectlyToIndoor = false
        showingIndoorMap = true
    }

    fun focusOnBuilding(building: MTUBuilding, enableRoute: Boolean = true) {
        selectedBuilding = building
        if (enableRoute) showActiveWalkingRoute = true
        centerOnCoord(building.latitude, building.longitude, max(mapZoom, 1.75f))
    }

    fun shortCategoryLabel(cat: MTULocationCategory): String = when (cat) {
        MTULocationCategory.ALL -> "All"
        MTULocationCategory.LEARNING_CENTERS -> "Learning"
        MTULocationCategory.FACULTY_OFFICES -> "Academic"
        MTULocationCategory.STUDENT_SUPPORT -> "Support"
        MTULocationCategory.TRANSIT_DINING -> "Dining & Bus"
    }

    fun openWalkingDirections(building: MTUBuilding) {
        try {
            val gmmIntentUri = Uri.parse("google.navigation:q=${building.latitude},${building.longitude}&mode=w")
            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
                setPackage("com.google.android.apps.maps")
            }
            if (mapIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mapIntent)
            } else {
                val browserUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${building.latitude},${building.longitude}&travelmode=walking")
                context.startActivity(Intent(Intent.ACTION_VIEW, browserUri))
            }
        } catch (_: Exception) {
        }
    }

    @Composable
    fun MapBodyContent(modifier: Modifier) {
        val hPad = if (isEmbeddedInTab) 12.dp else 14.dp
        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Compact Search Bar + Direct-to-Office Results (only while typing)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = {
                        Text(
                            text = "Search building, #, room, or person...",
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = lociAccent, modifier = Modifier.size(19.dp))
                    },
                    trailingIcon = {
                        if (searchText.isNotEmpty()) {
                            IconButton(onClick = { searchText = "" }) {
                                Icon(Icons.Default.Cancel, contentDescription = "Clear", tint = Color.Gray, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            matchingOfficeResults.firstOrNull()?.let { firstOffice ->
                                openOfficeDirectly(firstOffice.building, firstOffice.floorCode, firstOffice.room)
                            } ?: filteredBuildings.firstOrNull()?.let { firstMatch ->
                                focusOnBuilding(firstMatch)
                            }
                        }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = lociAccent,
                        unfocusedBorderColor = LociBrandState.line
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (trimmedSearch.isNotEmpty()) {
                    if (matchingOfficeResults.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            matchingOfficeResults.forEach { match ->
                                Surface(
                                    onClick = { openOfficeDirectly(match.building, match.floorCode, match.room) },
                                    shape = CircleShape,
                                    color = Color.White,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, LociBrandState.line)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(match.room.kind.color)
                                        )
                                        Text(
                                            text = match.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1A1A2E),
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "· ${match.building.shortName}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = lociAccent,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    } else if (filteredBuildings.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "No buildings or rooms match \"$trimmedSearch\"",
                                    fontSize = 11.5.sp,
                                    color = Color.DarkGray
                                )
                                TextButton(onClick = { searchText = "" }) {
                                    Text("Clear", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = lociAccent)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Single Compact Chip Bar: Skywalks + Real Next Class + Categories
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = hPad),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { winterSkywalkMode = !winterSkywalkMode },
                    shape = CircleShape,
                    color = if (winterSkywalkMode) Color(0xFF00ACC1) else Color.White,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (winterSkywalkMode) Color(0xFF00ACC1) else LociBrandState.line
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AcUnit,
                            contentDescription = null,
                            tint = if (winterSkywalkMode) Color.White else Color(0xFF00ACC1),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Skywalks",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (winterSkywalkMode) Color.White else Color(0xFF1A1A2E)
                        )
                    }
                }

                // Real Next Class Quick-Route Chip (only when user has a scheduled class with a mapped location)
                val nextClassMatch = remember(nextClassQuickRoute) {
                    nextClassQuickRoute?.let { (code, loc) ->
                        MTUCampusData.matchLocation(loc)?.let { code to it }
                    }
                }
                if (nextClassMatch != null) {
                    val (code, match) = nextClassMatch
                    Surface(
                        onClick = {
                            if (match.room != null) {
                                openOfficeDirectly(match.building, match.floorCode ?: "1F", match.room)
                            } else {
                                focusOnBuilding(match.building)
                            }
                        },
                        shape = CircleShape,
                        color = lociAccent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                            Text(
                                text = "Next: $code",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                MTULocationCategory.entries.forEach { category ->
                    val isSelected = (selectedCategory == category)
                    Surface(
                        onClick = {
                            selectedCategory = category
                            val visible = MTUCampusData.buildings.filter {
                                category == MTULocationCategory.ALL || it.category == category
                            }
                            if (visible.isNotEmpty() && visible.none { it.id == selectedBuilding.id }) {
                                focusOnBuilding(visible.first(), enableRoute = false)
                            }
                        },
                        shape = CircleShape,
                        color = if (isSelected) LociBrandState.ink else Color.White,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) LociBrandState.ink else LociBrandState.line
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (category != MTULocationCategory.ALL) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White else category.tintColor)
                                )
                            }
                            Text(
                                text = shortCategoryLabel(category),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else Color(0xFF1A1A2E)
                            )
                        }
                    }
                }
            }

            // 3. Hero Interactive Campus Map (Maximized Viewport + Accurate Pan/Zoom + Minimal Controls)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = hPad)
                    .shadow(3.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (satelliteAtmosphericMode) Color(0xFF17281F) else Color(0xFFEAF2E8))
                    .border(
                        width = if (winterSkywalkMode) 2.dp else 1.dp,
                        color = if (winterSkywalkMode) Color(0xFF00BCD4) else LociBrandState.line,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newZoom = (mapZoom * zoom).coerceIn(0.95f, 3.2f)
                            val scaleRatio = newZoom / mapZoom
                            val nextX = mapPanX * scaleRatio + pan.x
                            val nextY = mapPanY * scaleRatio + pan.y
                            mapZoom = newZoom
                            val (cx, cy) = clampPan(nextX, nextY, newZoom)
                            mapPanX = cx
                            mapPanY = cy
                        }
                    }
            ) {
                val density = LocalDensity.current
                val wPx = constraints.maxWidth.toFloat()
                val hPx = constraints.maxHeight.toFloat()
                if (wPx > 0f && hPx > 0f && (viewportW != wPx || viewportH != hPx)) {
                    viewportW = wPx
                    viewportH = hPx
                }

                fun project(coord: LatLngCoord): Offset {
                    val normX = ((coord.longitude - MAP_MIN_LON) / (MAP_MAX_LON - MAP_MIN_LON)).toFloat()
                    val normY = (1.0 - (coord.latitude - MAP_MIN_LAT) / (MAP_MAX_LAT - MAP_MIN_LAT)).toFloat()
                    val baseX = wPx * (0.08f + normX * 0.84f)
                    val baseY = hPx * (0.10f + normY * 0.80f)
                    val cx = wPx / 2f
                    val cy = hPx / 2f
                    return Offset(
                        x = cx + (baseX - cx) * mapZoom + mapPanX,
                        y = cy + (baseY - cy) * mapZoom + mapPanY
                    )
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val waterColor = if (satelliteAtmosphericMode) Color(0xFF0E2C47) else Color(0xFFB5DCF4)
                    val lawnColor = if (satelliteAtmosphericMode) Color(0xFF234730) else Color(0xFFD5EAD0)
                    val highwayColor = if (satelliteAtmosphericMode) Color(0xFFE0B458) else Color(0xFFF6D992)
                    val secondaryRoadColor = if (satelliteAtmosphericMode) Color(0xFF6B7785) else Color.White.copy(alpha = 0.92f)
                    val footprintFill = if (satelliteAtmosphericMode) Color(0xFF394656).copy(alpha = 0.85f) else Color(0xFFCFD8DC).copy(alpha = 0.88f)

                    // 1. Portage Lake Waterway
                    val waterPath = Path().apply {
                        val s1 = project(LatLngCoord(47.1218, -88.5568))
                        val s2 = project(LatLngCoord(47.1213, -88.5495))
                        val s3 = project(LatLngCoord(47.1208, -88.5450))
                        val s4 = project(LatLngCoord(47.1195, -88.5380))
                        moveTo(0f, 0f)
                        lineTo(wPx, 0f)
                        lineTo(wPx, s4.y)
                        lineTo(s3.x, s3.y)
                        lineTo(s2.x, s2.y)
                        lineTo(s1.x, s1.y)
                        lineTo(0f, s1.y)
                        close()
                    }
                    drawPath(path = waterPath, color = waterColor)

                    // 2. Campus Mall Greenspace + Broomball Rinks + Kearly Stadium
                    val mallTL = project(LatLngCoord(47.1194, -88.5495))
                    val mallBR = project(LatLngCoord(47.1177, -88.5450))
                    drawRoundRect(
                        color = lawnColor,
                        topLeft = mallTL,
                        size = Size((mallBR.x - mallTL.x).coerceAtLeast(36f), (mallBR.y - mallTL.y).coerceAtLeast(28f)),
                        cornerRadius = CornerRadius(20f, 20f)
                    )

                    val rinkCenter = project(LatLngCoord(47.11735, -88.54410))
                    val rinkW = 8.dp.toPx() * (mapZoom * 0.7f).coerceIn(0.8f, 1.8f)
                    val rinkH = 14.dp.toPx() * (mapZoom * 0.7f).coerceIn(0.8f, 1.8f)
                    for (i in -1..1) {
                        drawRoundRect(
                            color = Color(0xFFB3E5FC).copy(alpha = 0.85f),
                            topLeft = Offset(rinkCenter.x + i * (rinkW + 4f) - rinkW / 2f, rinkCenter.y - rinkH / 2f),
                            size = Size(rinkW, rinkH),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }

                    val stadiumPt = project(LatLngCoord(47.11280, -88.54410))
                    drawOval(
                        color = if (satelliteAtmosphericMode) Color(0xFF2E6B3F) else Color(0xFFA5D6A7),
                        topLeft = Offset(stadiumPt.x - 24f * mapZoom, stadiumPt.y - 15f * mapZoom),
                        size = Size(48f * mapZoom, 30f * mapZoom)
                    )

                    // 3. Roads (US-41, MacInnes Dr, Cliff Dr)
                    val macInnesPath = Path().apply {
                        val pts = listOf(
                            project(LatLngCoord(47.1190, -88.5504)),
                            project(LatLngCoord(47.1162, -88.5480)),
                            project(LatLngCoord(47.1130, -88.5478)),
                            project(LatLngCoord(47.1105, -88.5472))
                        )
                        moveTo(pts.first().x, pts.first().y)
                        pts.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(macInnesPath, secondaryRoadColor, style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                    val cliffPath = Path().apply {
                        val pts = listOf(
                            project(LatLngCoord(47.1174, -88.5448)),
                            project(LatLngCoord(47.1158, -88.5425)),
                            project(LatLngCoord(47.1152, -88.5392))
                        )
                        moveTo(pts.first().x, pts.first().y)
                        pts.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(cliffPath, secondaryRoadColor, style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                    val us41Path = Path().apply {
                        val pts = listOf(
                            project(LatLngCoord(47.1213, -88.5565)),
                            project(LatLngCoord(47.1202, -88.5510)),
                            project(LatLngCoord(47.1194, -88.5470)),
                            project(LatLngCoord(47.1180, -88.5442)),
                            project(LatLngCoord(47.1165, -88.5410))
                        )
                        moveTo(pts.first().x, pts.first().y)
                        pts.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(us41Path, highwayColor, style = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                    // 4. Building Footprints
                    MTUCampusData.buildings.forEach { b ->
                        val bPt = project(b.coordinate)
                        val fw = (if (b.id == "wads" || b.id == "sdc") 26f else 17f) * (mapZoom * 0.75f).coerceIn(0.75f, 1.9f)
                        val fh = 12f * (mapZoom * 0.75f).coerceIn(0.75f, 1.9f)
                        drawRoundRect(
                            color = if (b.id == selectedBuilding.id) lociAccent.copy(alpha = 0.45f) else footprintFill,
                            topLeft = Offset(bPt.x - fw / 2f, bPt.y - fh / 2f),
                            size = Size(fw, fh),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }

                    // A. Heated Skywalk Network Polylines
                    if (winterSkywalkMode) {
                        MTUCampusData.skywalkSegments.forEach { seg ->
                            val fromPt = project(seg.fromCoord)
                            val toPt = project(seg.toCoord)
                            drawLine(
                                color = Color(0xFF00BCD4),
                                start = fromPt,
                                end = toPt,
                                strokeWidth = 4.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                            )
                        }
                    }

                    // B. Active Campus Walking Route Polyline
                    if (showActiveWalkingRoute) {
                        val routeCoords = MTUCampusData.campusRouteCoordinates(selectedBuilding, winterSkywalkMode)
                        if (routeCoords.size >= 2) {
                            val routePath = Path().apply {
                                val first = project(routeCoords.first())
                                moveTo(first.x, first.y)
                                routeCoords.drop(1).forEach { c ->
                                    val pt = project(c)
                                    lineTo(pt.x, pt.y)
                                }
                            }
                            drawPath(
                                path = routePath,
                                color = lociAccent.copy(alpha = 0.30f),
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawPath(
                                path = routePath,
                                color = lociAccent,
                                style = Stroke(
                                    width = 4.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                                )
                            )
                        }
                    }
                }

                // C. Optional POIs & Shuttle Stops (OFF by default to prevent visual clutter)
                if (showReferenceLandmarks) {
                    MTUCampusData.campusLandmarks.forEach { landmark ->
                        val pt = project(landmark.coordinate)
                        if (pt.x in -60f..(wPx + 60f) && pt.y in -40f..(hPx + 40f)) {
                            val xDp = with(density) { pt.x.toDp() } - (if (mapZoom >= 1.6f) 38.dp else 10.dp)
                            val yDp = with(density) { pt.y.toDp() } - 10.dp
                            Surface(
                                shape = CircleShape,
                                color = if (satelliteAtmosphericMode) Color(0xFF1E293B).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f),
                                modifier = Modifier
                                    .offset(x = xDp, y = yDp)
                                    .border(1.dp, Color(0xFFFFB300).copy(alpha = 0.6f), CircleShape)
                            ) {
                                Text(
                                    text = if (mapZoom >= 1.6f) "★ ${landmark.name}" else "★",
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (satelliteAtmosphericMode) Color(0xFFFFD54F) else Color(0xFFE65100),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    MTUCampusData.shuttleStops.forEach { stop ->
                        val pt = project(stop.coordinate)
                        if (pt.x in -40f..(wPx + 40f) && pt.y in -30f..(hPx + 30f)) {
                            val xDp = with(density) { pt.x.toDp() } - 20.dp
                            val yDp = with(density) { pt.y.toDp() } - 10.dp
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.94f),
                                modifier = Modifier
                                    .offset(x = xDp, y = yDp)
                                    .border(1.dp, Color(0xFF1976D2).copy(alpha = 0.45f), CircleShape)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = Color(0xFF1976D2), modifier = Modifier.size(9.dp))
                                    Text("${stop.etaMinutes}m", fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color(0xFF1976D2))
                                }
                            }
                        }
                    }
                }

                // D. Adaptive Building Pins
                filteredBuildings.forEach { building ->
                    val isSelected = (selectedBuilding.id == building.id)
                    val showFullLabel = isSelected || mapZoom >= 1.55f || trimmedSearch.isNotEmpty()
                    val catColor = building.category.tintColor
                    val pt = project(building.coordinate)
                    if (pt.x in -90f..(wPx + 90f) && pt.y in -40f..(hPx + 40f)) {
                        val xOffset = if (showFullLabel) 42.dp else 16.dp
                        val xDp = with(density) { pt.x.toDp() } - xOffset
                        val yDp = with(density) { pt.y.toDp() } - 13.dp
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) 1.08f else 1.0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "PinScale"
                        )

                        Surface(
                            onClick = { focusOnBuilding(building) },
                            shape = CircleShape,
                            color = if (isSelected) lociAccent else Color.White,
                            shadowElevation = if (isSelected) 5.dp else 2.dp,
                            modifier = Modifier
                                .offset(x = xDp, y = yDp)
                                .scale(scale)
                                .border(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = if (isSelected) Color.White else catColor.copy(alpha = 0.7f),
                                    shape = CircleShape
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = if (showFullLabel) 7.dp else 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                            ) {
                                Text(
                                    text = "#${building.buildingNumber}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (isSelected) Color.White else catColor
                                )
                                if (showFullLabel) {
                                    Text(
                                        text = building.shortName,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else Color(0xFF1A1A2E),
                                        maxLines = 1
                                    )
                                }
                                if (building.hasSkywalkAccess && winterSkywalkMode) {
                                    Icon(
                                        imageVector = Icons.Default.AcUnit,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else Color(0xFF00BCD4),
                                        modifier = Modifier.size(9.5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Minimal Top Floating Controls: Style + Zones Dropdown + POIs Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = { satelliteAtmosphericMode = !satelliteAtmosphericMode },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.95f),
                            shadowElevation = 3.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Explore, contentDescription = null, tint = lociAccent, modifier = Modifier.size(13.dp))
                                Text(
                                    text = if (satelliteAtmosphericMode) "Satellite" else "Map",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1A1A2E)
                                )
                            }
                        }

                        Box {
                            val activeZoneTitle = androidCampusZones.firstOrNull { it.id == selectedZoneId }?.title ?: "Zones"
                            Surface(
                                onClick = { showZonesMenu = true },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.95f),
                                shadowElevation = 3.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = activeZoneTitle,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1A1A2E)
                                    )
                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = lociAccent, modifier = Modifier.size(14.dp))
                                }
                            }
                            DropdownMenu(
                                expanded = showZonesMenu,
                                onDismissRequest = { showZonesMenu = false }
                            ) {
                                androidCampusZones.forEach { zone ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = zone.title,
                                                fontWeight = if (zone.id == selectedZoneId) FontWeight.Bold else FontWeight.Medium,
                                                color = if (zone.id == selectedZoneId) lociAccent else Color(0xFF1A1A2E)
                                            )
                                        },
                                        onClick = {
                                            selectedZoneId = zone.id
                                            showZonesMenu = false
                                            centerOnCoord(zone.centerLat, zone.centerLon, zone.targetZoom)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = { showReferenceLandmarks = !showReferenceLandmarks },
                        shape = CircleShape,
                        color = if (showReferenceLandmarks) lociAccent else Color.White.copy(alpha = 0.95f),
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (showReferenceLandmarks) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = if (showReferenceLandmarks) Color.White else Color(0xFF1A1A2E),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "POIs",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (showReferenceLandmarks) Color.White else Color(0xFF1A1A2E)
                            )
                        }
                    }
                }

                // Bottom Floating Route Toggle + Zoom/Recenter Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    val walkMins = if (winterSkywalkMode) selectedBuilding.walkMinutesIndoor else selectedBuilding.walkMinutesOutdoor
                    Surface(
                        onClick = { showActiveWalkingRoute = !showActiveWalkingRoute },
                        shape = CircleShape,
                        color = if (showActiveWalkingRoute) lociAccent else Color.White.copy(alpha = 0.95f),
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                contentDescription = null,
                                tint = if (showActiveWalkingRoute) Color.White else lociAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (showActiveWalkingRoute) "Route · ${walkMins}m" else "Show Route",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (showActiveWalkingRoute) Color.White else Color(0xFF1A1A2E)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.95f),
                        shadowElevation = 4.dp
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    val nextZ = (mapZoom * 1.28f).coerceAtMost(3.2f)
                                    val ratio = nextZ / mapZoom
                                    mapZoom = nextZ
                                    val (cx, cy) = clampPan(mapPanX * ratio, mapPanY * ratio, nextZ)
                                    mapPanX = cx; mapPanY = cy
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Zoom In", modifier = Modifier.size(16.dp))
                            }
                            HorizontalDivider(modifier = Modifier.width(22.dp))
                            IconButton(
                                onClick = {
                                    val nextZ = (mapZoom * 0.78f).coerceAtLeast(0.95f)
                                    val ratio = nextZ / mapZoom
                                    mapZoom = nextZ
                                    val (cx, cy) = clampPan(mapPanX * ratio, mapPanY * ratio, nextZ)
                                    mapPanX = cx; mapPanY = cy
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Zoom Out", modifier = Modifier.size(16.dp))
                            }
                            HorizontalDivider(modifier = Modifier.width(22.dp))
                            IconButton(
                                onClick = {
                                    val core = androidCampusZones.first()
                                    selectedZoneId = core.id
                                    centerOnCoord(core.centerLat, core.centerLon, core.targetZoom)
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.MyLocation, contentDescription = "Recenter", tint = lociAccent, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }

            // 4. Compact, Actionable Bottom Building Card
            val totalRoomsCount = selectedBuilding.floors.sumOf { it.rooms.size }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad)
                    .padding(bottom = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = selectedBuilding.category.tintColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "#${selectedBuilding.buildingNumber}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = selectedBuilding.category.tintColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedBuilding.name,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1A1A2E),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (winterSkywalkMode) "❄️ ${selectedBuilding.skywalkRouteSummary}" else selectedBuilding.primaryHighlight,
                                fontSize = 11.sp,
                                color = if (winterSkywalkMode) lociAccent else Color.DarkGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { showBuildingDetails = !showBuildingDetails },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Building details",
                                tint = if (showBuildingDetails) lociAccent else Color.Gray,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showBuildingDetails) {
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = LociBrandState.tint.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(9.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(selectedBuilding.secondaryHighlight, fontSize = 11.sp, color = Color.DarkGray)
                                Text(selectedBuilding.relativeCampusDescription, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1A1A2E))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    listOf(
                                        "N ↑" to selectedBuilding.northReference,
                                        "S ↓" to selectedBuilding.southReference,
                                        "W ←" to selectedBuilding.westReference,
                                        "E →" to selectedBuilding.eastReference
                                    ).forEach { (dir, lbl) ->
                                        Surface(shape = CircleShape, color = Color.White) {
                                            Text(
                                                text = "$dir $lbl",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF1A1A2E),
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { openIndoorFloorPlan(selectedBuilding) },
                            shape = CircleShape,
                            color = lociAccent,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Apartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Indoor Floor Plan (${selectedBuilding.floors.size}F · $totalRoomsCount Rms)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            onClick = { openWalkingDirections(selectedBuilding) },
                            shape = CircleShape,
                            color = lociAccent.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.NearMe, contentDescription = "GPS", tint = lociAccent, modifier = Modifier.size(14.dp))
                                val mins = if (winterSkywalkMode) selectedBuilding.walkMinutesIndoor else selectedBuilding.walkMinutesOutdoor
                                Text(
                                    text = "${mins}m GPS",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = lociAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    AnimatedContent(targetState = showingIndoorMap, label = "CampusOrIndoorMap") { isIndoor ->
        if (isIndoor) {
            MTUIndoorMapScreen(
                building = selectedBuilding,
                initialFloorCode = indoorTargetFloor,
                initialRoom = indoorTargetRoom,
                directoryContacts = contacts,
                onBackToCampusMap = {
                    openedDirectlyToIndoor = false
                    showingIndoorMap = false
                },
                onClose = {
                    if (openedDirectlyToIndoor) {
                        onClose()
                    } else {
                        showingIndoorMap = false
                    }
                }
            )
        } else if (isEmbeddedInTab) {
            MapBodyContent(modifier = Modifier.background(lociBackground))
        } else {
            Scaffold(
                containerColor = lociBackground,
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = "Campus Map",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        },
                        navigationIcon = {
                            TextButton(onClick = onClose) {
                                Text("Close", color = lociAccent, fontWeight = FontWeight.Bold)
                            }
                        },
                        actions = {
                            TextButton(onClick = { openIndoorFloorPlan(selectedBuilding) }) {
                                Icon(Icons.Default.Apartment, contentDescription = null, tint = lociAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Indoor", color = lociAccent, fontWeight = FontWeight.Bold)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = lociBackground)
                    )
                }
            ) { innerPadding ->
                MapBodyContent(modifier = Modifier.padding(innerPadding))
            }
        }
    }
}
