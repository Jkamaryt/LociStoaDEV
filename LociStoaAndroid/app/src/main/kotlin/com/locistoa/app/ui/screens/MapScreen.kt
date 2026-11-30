package com.locistoa.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.locistoa.app.data.Contact
import com.locistoa.app.data.ContactRepository
import com.locistoa.app.data.LatLngCoord
import com.locistoa.app.data.MTUBuilding
import com.locistoa.app.data.MTUCampusData
import com.locistoa.app.data.MTUFloorRoom
import com.locistoa.app.data.MTULocationCategory
import com.locistoa.app.ui.theme.LociBrandState

data class OfficeSearchMatch(
    val building: MTUBuilding,
    val floorCode: String,
    val room: MTUFloorRoom
)

data class AndroidCampusZonePreset(
    val id: String,
    val title: String,
    val centerLat: Double,
    val centerLon: Double,
    val targetZoom: Float
)

private val androidCampusZones = listOf(
    AndroidCampusZonePreset("core", "Core Mall", 47.11855, -88.54710, 1.75f),
    AndroidCampusZonePreset("eng", "North Eng Row", 47.11945, -88.54710, 1.85f),
    AndroidCampusZonePreset("west", "West Admin & MUB", 47.11985, -88.55060, 1.85f),
    AndroidCampusZonePreset("east", "East Arts & Dorms", 47.11685, -88.54220, 1.70f),
    AndroidCampusZonePreset("waterfront", "GLRC Waterfront", 47.12085, -88.54580, 1.85f),
    AndroidCampusZonePreset("south", "South SDC & Forestry", 47.11350, -88.54680, 1.55f),
    AndroidCampusZonePreset("all", "Full Campus", 47.11740, -88.54700, 1.05f)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    focusedContact: Contact? = null,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lociBackground = LociBrandState.background
    val lociAccent = LociBrandState.accent

    val initialMatch = remember(focusedContact) {
        focusedContact?.let { MTUCampusData.matchBuilding(it) }
    }

    var contacts by remember { mutableStateOf(ContactRepository.fallbackContacts) }
    var searchText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MTULocationCategory.ALL) }

    var selectedBuilding by remember(initialMatch) {
        mutableStateOf(initialMatch?.building ?: MTUCampusData.buildings.first())
    }
    var winterSkywalkMode by remember { mutableStateOf(false) }
    var showActiveWalkingRoute by remember { mutableStateOf(true) }
    var showReferenceLandmarks by remember { mutableStateOf(true) }
    var satelliteAtmosphericMode by remember { mutableStateOf(true) }
    var selectedZoneId by remember { mutableStateOf("core") }

    var showingIndoorMap by remember(initialMatch) {
        mutableStateOf(initialMatch != null)
    }
    var openedDirectlyToIndoor by remember(initialMatch) {
        mutableStateOf(initialMatch != null)
    }
    var indoorTargetFloor by remember(initialMatch) {
        mutableStateOf(initialMatch?.floorCode ?: "3F")
    }
    var indoorTargetRoom by remember(initialMatch) {
        mutableStateOf(initialMatch?.room)
    }

    // Pan & Zoom state for the Campus Map (default centered on Core Academic Mall at 1.65x zoom)
    var mapZoom by remember { mutableFloatStateOf(1.65f) }
    var mapPanX by remember { mutableFloatStateOf(0f) }
    var mapPanY by remember { mutableFloatStateOf(40f) }

    LaunchedEffect(Unit) {
        ContactRepository.fetchContacts().onSuccess { fetched ->
            contacts = fetched
        }
    }

    val filteredBuildings = remember(selectedCategory, searchText, contacts) {
        MTUCampusData.buildings.filter { building ->
            val matchesCategory = (selectedCategory == MTULocationCategory.ALL) || (building.category == selectedCategory)
            val query = searchText.trim()
            if (query.isEmpty()) {
                matchesCategory
            } else {
                val matchesBuildingText =
                    building.name.contains(query, ignoreCase = true) ||
                        building.shortName.contains(query, ignoreCase = true) ||
                        building.primaryHighlight.contains(query, ignoreCase = true) ||
                        building.secondaryHighlight.contains(query, ignoreCase = true) ||
                        building.floors.flatMap { it.rooms }.any { room ->
                            room.title.contains(query, ignoreCase = true) ||
                                room.roomNumber.contains(query, ignoreCase = true) ||
                                room.subtitle.contains(query, ignoreCase = true)
                        }
                val matchesServerContact = contacts.any { contact ->
                    (contact.name.contains(query, ignoreCase = true) ||
                        contact.department.contains(query, ignoreCase = true) ||
                        (contact.office ?: "").contains(query, ignoreCase = true)) &&
                        building.matchingOfficePrefixes.any { prefix ->
                            (contact.office ?: "").contains(prefix, ignoreCase = true)
                        }
                }
                matchesCategory && (matchesBuildingText || matchesServerContact)
            }
        }
    }

    val matchingOfficeResults = remember(searchText) {
        val query = searchText.trim()
        if (query.isEmpty()) {
            emptyList()
        } else {
            val results = mutableListOf<OfficeSearchMatch>()
            for (building in MTUCampusData.buildings) {
                for (floor in building.floors) {
                    for (room in floor.rooms) {
                        if (room.title.contains(query, ignoreCase = true) ||
                            room.roomNumber.contains(query, ignoreCase = true) ||
                            room.subtitle.contains(query, ignoreCase = true) ||
                            room.roleBadge.contains(query, ignoreCase = true)
                        ) {
                            results.add(OfficeSearchMatch(building, floor.levelCode, room))
                        }
                    }
                }
            }
            results.take(8)
        }
    }

    fun openOfficeDirectly(building: MTUBuilding, floorCode: String, room: MTUFloorRoom) {
        selectedBuilding = building
        indoorTargetFloor = floorCode
        indoorTargetRoom = room
        openedDirectlyToIndoor = false
        showingIndoorMap = true
    }

    fun focusOnBuilding(building: MTUBuilding) {
        selectedBuilding = building
        showActiveWalkingRoute = true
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
        } else {
            Scaffold(
                containerColor = lociBackground,
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = "Live Interactive Map",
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
                            TextButton(
                                onClick = {
                                    indoorTargetFloor = selectedBuilding.floors.firstOrNull()?.levelCode ?: "1F"
                                    indoorTargetRoom = selectedBuilding.floors.firstOrNull()?.rooms?.firstOrNull()
                                    openedDirectlyToIndoor = false
                                    showingIndoorMap = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Apartment,
                                    contentDescription = null,
                                    tint = lociAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Indoor Map", color = lociAccent, fontWeight = FontWeight.Bold)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = lociBackground)
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. Search Bar + Instant Direct-to-Office Results Strip
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            placeholder = {
                                Text(
                                    text = "Search any office, room #, professor, or building...",
                                    fontSize = 13.sp
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = lociAccent)
                            },
                            trailingIcon = {
                                if (searchText.isNotEmpty()) {
                                    IconButton(onClick = { searchText = "" }) {
                                        Icon(Icons.Default.Cancel, contentDescription = "Clear", tint = Color.Gray)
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
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (matchingOfficeResults.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                matchingOfficeResults.forEach { match ->
                                    Surface(
                                        onClick = {
                                            openOfficeDirectly(match.building, match.floorCode, match.room)
                                        },
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.96f),
                                        shadowElevation = 2.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(match.room.kind.color),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Apartment,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(10.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = "${match.room.title} • ${match.room.roomNumber}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF1A1A2E)
                                                )
                                                Text(
                                                    text = "${match.building.shortName} (${match.floorCode}) • Tap to route inside",
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = lociAccent
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.NorthEast,
                                                contentDescription = null,
                                                tint = lociAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Horizontal Category Filter Pills + Campus Zone Quick-Jump Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MTULocationCategory.entries.forEach { category ->
                            val isSelected = (selectedCategory == category)
                            Surface(
                                onClick = {
                                    selectedCategory = category
                                    val first = MTUCampusData.buildings.firstOrNull {
                                        category == MTULocationCategory.ALL || it.category == category
                                    }
                                    if (first != null && (category != MTULocationCategory.ALL && selectedBuilding.category != category)) {
                                        focusOnBuilding(first)
                                    }
                                },
                                shape = CircleShape,
                                color = if (isSelected) category.tintColor else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.border(
                                    width = 1.dp,
                                    color = if (isSelected) Color.Transparent else category.tintColor.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                            ) {
                                Text(
                                    text = category.rawValue,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else category.tintColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    // 2B. Campus Zone Quick-Jump Strip (Instant Neighborhood Focus & Spacing)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Zones:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.DarkGray
                        )
                        androidCampusZones.forEach { zone ->
                            val isZoneSelected = (selectedZoneId == zone.id)
                            Surface(
                                onClick = {
                                    selectedZoneId = zone.id
                                    mapZoom = zone.targetZoom
                                    val normX = ((zone.centerLon - (-88.5568)) / ((-88.5380) - (-88.5568))).toFloat()
                                    val normY = (1.0 - (zone.centerLat - 47.1105) / (47.1220 - 47.1105)).toFloat()
                                    mapPanX = (0.5f - (0.08f + normX * 0.84f)) * 750f * zone.targetZoom
                                    mapPanY = (0.5f - (0.10f + normY * 0.80f)) * 450f * zone.targetZoom
                                },
                                shape = CircleShape,
                                color = if (isZoneSelected) lociAccent else Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.border(
                                    width = 1.dp,
                                    color = if (isZoneSelected) lociAccent else Color.LightGray,
                                    shape = CircleShape
                                )
                            ) {
                                Text(
                                    text = zone.title,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isZoneSelected) Color.White else Color(0xFF1A1A2E),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // 3. Winter Skywalk & Course Schedule Sync Card
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = Color.White.copy(alpha = 0.90f),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AcUnit,
                                        contentDescription = null,
                                        tint = lociAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Winter Skywalk & Indoor Route",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1A1A2E)
                                        )
                                        Text(
                                            text = if (winterSkywalkMode) "Heated skywalks & tunnels highlighted" else "Toggle for snow-free indoor building connectors",
                                            fontSize = 10.sp,
                                            color = Color.DarkGray
                                        )
                                    }
                                }
                                Switch(
                                    checked = winterSkywalkMode,
                                    onCheckedChange = { winterSkywalkMode = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = lociAccent
                                    )
                                )
                            }

                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarToday,
                                        contentDescription = null,
                                        tint = lociAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Next Class: 10:13 - 11:07 • Rekhi Hall 214",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = lociAccent
                                    )
                                }
                                Surface(
                                    onClick = {
                                        val rekhi = MTUCampusData.buildings.firstOrNull { it.id == "rekhi" }
                                        val floor2 = rekhi?.floors?.firstOrNull { it.levelCode == "2F" }
                                        val room214 = floor2?.rooms?.firstOrNull { it.roomNumber == "Rm 214" }
                                        if (rekhi != null && room214 != null) {
                                            winterSkywalkMode = true
                                            showActiveWalkingRoute = true
                                            openOfficeDirectly(rekhi, "2F", room214)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = lociAccent.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "Route to Rm 214",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = lociAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 4. Interactive Campus Map with Differentiated Building Pins, Landmarks & Routes
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .shadow(4.dp, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (satelliteAtmosphericMode) Color(0xFF17281F) else Color(0xFFEAF2E8))
                            .border(
                                width = if (winterSkywalkMode) 2.5.dp else 1.dp,
                                color = if (winterSkywalkMode) lociAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    mapZoom = (mapZoom * zoom).coerceIn(0.85f, 3.4f)
                                    mapPanX = (mapPanX + pan.x).coerceIn(-650f, 650f)
                                    mapPanY = (mapPanY + pan.y).coerceIn(-550f, 550f)
                                }
                            }
                    ) {
                        val wPx = constraints.maxWidth.toFloat()
                        val hPx = constraints.maxHeight.toFloat()

                        // Geographic bounding box covering all 25 MTU buildings & 17 landmarks (Lakeshore west to Prince's Point east, Gates Tennis/SDC south to Portage Lake north)
                        val minLon = -88.5568
                        val maxLon = -88.5380
                        val minLat = 47.1105
                        val maxLat = 47.1220

                        fun project(coord: LatLngCoord): Offset {
                            val normX = ((coord.longitude - minLon) / (maxLon - minLon)).toFloat()
                            val normY = (1.0 - (coord.latitude - minLat) / (maxLat - minLat)).toFloat()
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
                            val secondaryRoadColor = if (satelliteAtmosphericMode) Color(0xFF6B7785) else Color.White.copy(alpha = 0.9f)
                            val footprintFill = if (satelliteAtmosphericMode) Color(0xFF394656).copy(alpha = 0.85f) else Color(0xFFCFD8DC).copy(alpha = 0.85f)

                            // 1. Curved Portage Lake Waterway along North & East Shoreline (GLRC to Prince's Point)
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

                            // 2. Campus Mall Greenspace + Walker Lawn Broomball Rinks + Kearly Stadium
                            val mallTL = project(LatLngCoord(47.1194, -88.5495))
                            val mallBR = project(LatLngCoord(47.1177, -88.5450))
                            drawRoundRect(
                                color = lawnColor,
                                topLeft = mallTL,
                                size = Size(
                                    (mallBR.x - mallTL.x).coerceAtLeast(36f),
                                    (mallBR.y - mallTL.y).coerceAtLeast(28f)
                                ),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(20f, 20f)
                            )

                            // Walker Lawn & 3 Lighted IRHC Broomball Rinks
                            val rinkCenter = project(LatLngCoord(47.11735, -88.54410))
                            val rinkW = 8.dp.toPx() * (mapZoom * 0.7f).coerceIn(0.8f, 1.8f)
                            val rinkH = 14.dp.toPx() * (mapZoom * 0.7f).coerceIn(0.8f, 1.8f)
                            for (i in -1..1) {
                                drawRoundRect(
                                    color = Color(0xFFB3E5FC).copy(alpha = 0.85f),
                                    topLeft = Offset(rinkCenter.x + i * (rinkW + 4f) - rinkW / 2f, rinkCenter.y - rinkH / 2f),
                                    size = Size(rinkW, rinkH),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                                )
                            }

                            // Kearly Stadium Oval (East of SDC)
                            val stadiumPt = project(LatLngCoord(47.11280, -88.54410))
                            drawOval(
                                color = if (satelliteAtmosphericMode) Color(0xFF2E6B3F) else Color(0xFFA5D6A7),
                                topLeft = Offset(stadiumPt.x - 24f * mapZoom, stadiumPt.y - 15f * mapZoom),
                                size = Size(48f * mapZoom, 30f * mapZoom)
                            )

                            // 3. U.S. Highway 41 (College Ave -> Townsend Dr) & Secondary Roads (MacInnes Dr, Cliff Dr)
                            val macInnesPath = Path().apply {
                                val m1 = project(LatLngCoord(47.1190, -88.5504))
                                val m2 = project(LatLngCoord(47.1162, -88.5480))
                                val m3 = project(LatLngCoord(47.1130, -88.5478))
                                val m4 = project(LatLngCoord(47.1105, -88.5472))
                                moveTo(m1.x, m1.y)
                                lineTo(m2.x, m2.y)
                                lineTo(m3.x, m3.y)
                                lineTo(m4.x, m4.y)
                            }
                            drawPath(
                                path = macInnesPath,
                                color = secondaryRoadColor,
                                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )

                            val cliffPath = Path().apply {
                                val c1 = project(LatLngCoord(47.1174, -88.5448))
                                val c2 = project(LatLngCoord(47.1158, -88.5425))
                                val c3 = project(LatLngCoord(47.1152, -88.5392))
                                moveTo(c1.x, c1.y)
                                lineTo(c2.x, c2.y)
                                lineTo(c3.x, c3.y)
                            }
                            drawPath(
                                path = cliffPath,
                                color = secondaryRoadColor,
                                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )

                            val us41Path = Path().apply {
                                val p1 = project(LatLngCoord(47.1213, -88.5565))
                                val p2 = project(LatLngCoord(47.1202, -88.5510))
                                val p3 = project(LatLngCoord(47.1194, -88.5470))
                                val p4 = project(LatLngCoord(47.1180, -88.5442))
                                val p5 = project(LatLngCoord(47.1165, -88.5410))
                                moveTo(p1.x, p1.y)
                                lineTo(p2.x, p2.y)
                                lineTo(p3.x, p3.y)
                                lineTo(p4.x, p4.y)
                                lineTo(p5.x, p5.y)
                            }
                            drawPath(
                                path = us41Path,
                                color = highwayColor,
                                style = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )

                            // 4. Proportional Architectural Building Rooftop Footprints beneath every building pin
                            MTUCampusData.buildings.forEach { b ->
                                val bPt = project(b.coordinate)
                                val fw = (if (b.id == "wads" || b.id == "sdc") 26f else 17f) * (mapZoom * 0.75f).coerceIn(0.75f, 1.9f)
                                val fh = 12f * (mapZoom * 0.75f).coerceIn(0.75f, 1.9f)
                                drawRoundRect(
                                    color = if (b.id == selectedBuilding.id) lociAccent.copy(alpha = 0.45f) else footprintFill,
                                    topLeft = Offset(bPt.x - fw / 2f, bPt.y - fh / 2f),
                                    size = Size(fw, fh),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                                )
                            }

                            // A. Heated Skywalk Network Polylines
                            if (winterSkywalkMode) {
                                MTUCampusData.skywalkSegments.forEach { seg ->
                                    val fromPt = project(seg.fromCoord)
                                    val toPt = project(seg.toCoord)
                                    drawLine(
                                        color = Color(0xFF00E5FF),
                                        start = fromPt,
                                        end = toPt,
                                        strokeWidth = 4.5.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                                    )
                                }
                            }

                            // B. Active Campus Walking Route Polyline from Central Hub to Selected Building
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
                                        color = lociAccent.copy(alpha = 0.32f),
                                        style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                    drawPath(
                                        path = routePath,
                                        color = lociAccent,
                                        style = Stroke(
                                            width = 4.5.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 12f), 0f)
                                        )
                                    )
                                }
                            }
                        }

                        // C. Spatial Reference Landmarks & Shuttle Stops
                        if (showReferenceLandmarks) {
                            MTUCampusData.campusLandmarks.forEach { landmark ->
                                val pt = project(landmark.coordinate)
                                val xDp = with(androidx.compose.ui.platform.LocalDensity.current) { pt.x.toDp() } - 42.dp
                                val yDp = with(androidx.compose.ui.platform.LocalDensity.current) { pt.y.toDp() } - 10.dp
                                Surface(
                                    shape = CircleShape,
                                    color = if (satelliteAtmosphericMode) Color(0xFF1E293B).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .offset(x = xDp, y = yDp)
                                        .border(1.dp, Color(0xFFFFB300).copy(alpha = 0.65f), CircleShape)
                                ) {
                                    Text(
                                        text = if (mapZoom >= 1.45f) "★ ${landmark.name}" else "★",
                                        fontSize = 7.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (satelliteAtmosphericMode) Color(0xFFFFD54F) else Color(0xFFE65100),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            MTUCampusData.shuttleStops.forEach { stop ->
                                val pt = project(stop.coordinate)
                                val xDp = with(androidx.compose.ui.platform.LocalDensity.current) { pt.x.toDp() } - 22.dp
                                val yDp = with(androidx.compose.ui.platform.LocalDensity.current) { pt.y.toDp() } - 10.dp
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
                                        Icon(
                                            imageVector = Icons.Default.DirectionsBus,
                                            contentDescription = null,
                                            tint = Color(0xFF1976D2),
                                            modifier = Modifier.size(9.dp)
                                        )
                                        Text(
                                            text = "${stop.etaMinutes}m",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF1976D2)
                                        )
                                    }
                                }
                            }
                        }

                        // D. Differentiated Campus Building Pins with Adaptive Zoom Decluttering
                        filteredBuildings.forEach { building ->
                            val isSelected = (selectedBuilding.id == building.id)
                            val showFullLabel = isSelected || mapZoom >= 1.38f || searchText.isNotEmpty()
                            val catColor = building.category.tintColor
                            val pt = project(building.coordinate)
                            val xOffset = if (showFullLabel) 46.dp else 16.dp
                            val xDp = with(androidx.compose.ui.platform.LocalDensity.current) { pt.x.toDp() } - xOffset
                            val yDp = with(androidx.compose.ui.platform.LocalDensity.current) { pt.y.toDp() } - 13.dp
                            val scale by animateFloatAsState(
                                targetValue = if (isSelected) 1.10f else 1.0f,
                                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                label = "PinScale"
                            )

                            Surface(
                                onClick = { focusOnBuilding(building) },
                                shape = CircleShape,
                                color = if (isSelected) lociAccent else Color.White,
                                shadowElevation = if (isSelected) 6.dp else 3.dp,
                                modifier = Modifier
                                    .offset(x = xDp, y = yDp)
                                    .scale(scale)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) Color.White else catColor.copy(alpha = 0.65f),
                                        shape = CircleShape
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = if (showFullLabel) 7.dp else 5.dp, vertical = 3.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) Color.White.copy(alpha = 0.25f) else catColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "#${building.buildingNumber}",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (isSelected) Color.White else catColor,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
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

                        // Top Floating Map Controls (Landmarks Toggle + Satellite/Topo Mode Toggle + Shuttle Pill)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    onClick = { showReferenceLandmarks = !showReferenceLandmarks },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.94f),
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
                                            tint = lociAccent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (showReferenceLandmarks) "17 Landmarks" else "Landmarks Off",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = lociAccent
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { satelliteAtmosphericMode = !satelliteAtmosphericMode },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.94f),
                                    shadowElevation = 3.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Explore,
                                            contentDescription = null,
                                            tint = lociAccent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (satelliteAtmosphericMode) "Satellite Hybrid" else "Daylight Topo",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = lociAccent
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.94f),
                                shadowElevation = 3.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Shuttle • 2m 🚌",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1A1A2E)
                                    )
                                }
                            }
                        }

                        // Bottom-Right Map Zoom & Route Toggle Controls
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Surface(
                                onClick = { showActiveWalkingRoute = !showActiveWalkingRoute },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.94f),
                                shadowElevation = 3.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (showActiveWalkingRoute) lociAccent else Color.Gray)
                                    )
                                    Text(
                                        text = if (showActiveWalkingRoute) "Route to #${selectedBuilding.buildingNumber} Active" else "Show Campus Route",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = lociAccent
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.94f),
                                shadowElevation = 4.dp
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(
                                        onClick = { mapZoom = (mapZoom * 1.25f).coerceAtMost(2.8f) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Zoom In", modifier = Modifier.size(16.dp))
                                    }
                                    HorizontalDivider(modifier = Modifier.width(24.dp))
                                    IconButton(
                                        onClick = {
                                            mapZoom = (mapZoom * 0.8f).coerceAtLeast(0.75f)
                                            if (mapZoom <= 1.0f) {
                                                mapPanX = 0f
                                                mapPanY = 0f
                                            }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Zoom Out", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    // 5. Bottom Building / Spatial Reference / Indoor Floor Plan Card
                    val totalRoomsCount = selectedBuilding.floors.sumOf { it.rooms.size }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = selectedBuilding.category.tintColor.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = "Bldg #${selectedBuilding.buildingNumber}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = selectedBuilding.category.tintColor,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = selectedBuilding.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1A1A2E),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = selectedBuilding.relativeCampusDescription,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = lociAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF2E7D32).copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${selectedBuilding.floors.size} Floors • $totalRoomsCount Rooms",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D32),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (winterSkywalkMode) {
                                Surface(
                                    shape = RoundedCornerShape(11.dp),
                                    color = lociBackground.copy(alpha = 0.38f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(9.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "❄️ Winter Indoor/Connector Route",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = lociAccent
                                            )
                                            Text(
                                                text = "${selectedBuilding.walkMinutesIndoor} min walk • Avoids snow",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = lociAccent
                                            )
                                        }
                                        Text(
                                            text = selectedBuilding.skywalkRouteSummary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1A1A2E)
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(11.dp),
                                    color = Color.LightGray.copy(alpha = 0.22f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(9.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = selectedBuilding.primaryHighlight,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1A1A2E)
                                        )
                                        Text(
                                            text = selectedBuilding.secondaryHighlight,
                                            fontSize = 11.sp,
                                            color = Color.DarkGray
                                        )
                                    }
                                }
                            }

                            // 4-Direction Atmospheric Campus Neighbor Strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "N ↑" to selectedBuilding.northReference,
                                    "S ↓" to selectedBuilding.southReference,
                                    "W ←" to selectedBuilding.westReference,
                                    "E →" to selectedBuilding.eastReference
                                ).forEach { (dir, label) ->
                                    Surface(
                                        shape = CircleShape,
                                        color = lociBackground.copy(alpha = 0.5f),
                                        modifier = Modifier.border(1.dp, Color.LightGray.copy(alpha = 0.6f), CircleShape)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = dir,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Black,
                                                color = lociAccent
                                            )
                                            Text(
                                                text = label,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF1A1A2E),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // Action Row: Open Indoor Floor Plan & Route + Google Maps GPS
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        indoorTargetFloor = selectedBuilding.floors.firstOrNull()?.levelCode ?: "1F"
                                        indoorTargetRoom = selectedBuilding.floors.firstOrNull()?.rooms?.firstOrNull()
                                        openedDirectlyToIndoor = false
                                        showingIndoorMap = true
                                    },
                                    shape = CircleShape,
                                    color = lociAccent,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Apartment,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Explore Indoor Floor Plan ($totalRoomsCount Offices)",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { openWalkingDirections(selectedBuilding) },
                                    shape = CircleShape,
                                    color = lociAccent.copy(alpha = 0.15f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NearMe,
                                            contentDescription = "GPS",
                                            tint = lociAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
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
        }
    }
}
