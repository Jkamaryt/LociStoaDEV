package com.locistoa.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stairs
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wc
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.locistoa.app.data.Contact
import com.locistoa.app.data.LociKeywordSearch
import com.locistoa.app.data.MTUBuilding
import com.locistoa.app.data.MTUCampusData
import com.locistoa.app.data.MTUFloorLandmarkKind
import com.locistoa.app.data.MTUFloorRoom
import com.locistoa.app.ui.theme.LociBrandState
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MTUIndoorMapScreen(
    building: MTUBuilding,
    initialFloorCode: String? = null,
    initialRoom: MTUFloorRoom? = null,
    directoryContacts: List<Contact> = emptyList(),
    onBackToCampusMap: (() -> Unit)? = null,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lociBackground = LociBrandState.background
    val lociAccent = LociBrandState.accent

    var activeBuilding by remember(building.id) { mutableStateOf(building) }
    var showBuildingMenu by remember { mutableStateOf(false) }

    var selectedFloorCode by remember(activeBuilding.id, initialFloorCode) {
        mutableStateOf(
            if (activeBuilding.id == building.id && initialFloorCode != null) initialFloorCode
            else activeBuilding.floors.firstOrNull()?.levelCode ?: "1F"
        )
    }

    val currentFloor = remember(activeBuilding, selectedFloorCode) {
        activeBuilding.floors.firstOrNull { it.levelCode == selectedFloorCode } ?: activeBuilding.floors.first()
    }

    var selectedRoom by remember(activeBuilding.id, initialRoom) {
        mutableStateOf(
            if (activeBuilding.id == building.id && initialRoom != null) initialRoom
            else currentFloor.rooms.firstOrNull()
        )
    }

    val availablePortals = remember(activeBuilding, currentFloor) {
        currentFloor.entryPortals(activeBuilding)
    }

    var selectedPortalID by remember(activeBuilding.id, currentFloor.levelCode) {
        mutableStateOf(availablePortals.firstOrNull()?.id ?: "elevator")
    }

    val activePortal = remember(availablePortals, selectedPortalID) {
        availablePortals.firstOrNull { it.id == selectedPortalID } ?: availablePortals.first()
    }

    var showAnimatedPath by remember { mutableStateOf(true) }
    var showTurnByTurnSteps by remember { mutableStateOf(false) }
    var blueprintDarkMode by remember { mutableStateOf(false) }
    var showingRoomSearch by remember { mutableStateOf(false) }
    var roomSearchText by remember { mutableStateOf("") }

    // Smooth Pinch-to-Zoom & Pan state
    var canvasZoom by remember { mutableFloatStateOf(1f) }
    var canvasPanX by remember { mutableFloatStateOf(0f) }
    var canvasPanY by remember { mutableFloatStateOf(0f) }

    fun resetZoom() {
        canvasZoom = 1f
        canvasPanX = 0f
        canvasPanY = 0f
    }

    LaunchedEffect(building.id, initialFloorCode, initialRoom) {
        activeBuilding = building
        val startFloor = initialFloorCode ?: building.floors.firstOrNull()?.levelCode ?: "1F"
        selectedFloorCode = startFloor
        val floorObj = building.floors.firstOrNull { it.levelCode == startFloor } ?: building.floors.first()
        selectedRoom = initialRoom ?: floorObj.rooms.firstOrNull()
        selectedPortalID = floorObj.entryPortals(building).firstOrNull()?.id ?: "elevator"
        resetZoom()
    }

    val buildingRoomSearchResults = remember(activeBuilding, roomSearchText) {
        val q = roomSearchText.trim()
        if (q.isEmpty()) emptyList()
        else {
            val prefixText = activeBuilding.matchingOfficePrefixes.joinToString(" ")
            val hits = mutableListOf<Triple<Pair<String, MTUFloorRoom>, Int, Int>>()
            var order = 0
            for (fl in activeBuilding.floors) {
                for (rm in fl.rooms) {
                    val extraKw = LociKeywordSearch.personExtraKeywords(name = rm.title, email = rm.email, fac = null)
                    val s = LociKeywordSearch.score(
                        query = q,
                        primary = "${rm.title} ${rm.roomNumber}",
                        secondary = "${rm.subtitle} ${rm.roleBadge} ${rm.email} ${rm.phone} ${fl.levelCode} ${activeBuilding.name} ${activeBuilding.shortName}",
                        keywords = "$prefixText $extraKw"
                    )
                    if (s != null) {
                        hits.add(Triple(fl.levelCode to rm, s, order++))
                    }
                }
            }
            hits.sortWith(compareByDescending<Triple<Pair<String, MTUFloorRoom>, Int, Int>> { it.second }.thenBy { it.third })
            hits.take(10).map { it.first }
        }
    }

    val floorContacts = remember(directoryContacts, activeBuilding, selectedFloorCode) {
        directoryContacts.filter { contact ->
            val office = contact.office ?: return@filter false
            val matchesBuilding = activeBuilding.matchingOfficePrefixes.any { office.contains(it, ignoreCase = true) }
            if (!matchesBuilding) return@filter false
            if (selectedFloorCode == "GF") {
                return@filter office.contains("G0", ignoreCase = true)
            }
            val floorDigit = selectedFloorCode.take(1)
            val roomNumbers = office.split(Regex("[^0-9]+")).filter { it.isNotEmpty() }
            val num = roomNumbers.firstOrNull()
            if (num != null) num.startsWith(floorDigit) else selectedFloorCode == "1F"
        }
    }

    val bgSurface = if (blueprintDarkMode) Color(0xFF0E1726) else lociBackground
    val topBarTint = if (blueprintDarkMode) Color(0xFF00E5FF) else lociAccent

    Scaffold(
        containerColor = bgSurface,
        topBar = {
            TopAppBar(
                title = {
                    Box {
                        Surface(
                            onClick = { showBuildingMenu = true },
                            shape = CircleShape,
                            color = if (blueprintDarkMode) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.92f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${activeBuilding.shortName} #${activeBuilding.buildingNumber}",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (blueprintDarkMode) Color.White else Color(0xFF1A1A2E),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Switch building",
                                    tint = topBarTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showBuildingMenu,
                            onDismissRequest = { showBuildingMenu = false }
                        ) {
                            MTUCampusData.buildings.forEach { candidate ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "#${candidate.buildingNumber} · ${candidate.shortName}",
                                            fontWeight = if (candidate.id == activeBuilding.id) FontWeight.Bold else FontWeight.Medium,
                                            color = if (candidate.id == activeBuilding.id) lociAccent else Color(0xFF1A1A2E)
                                        )
                                    },
                                    onClick = {
                                        showBuildingMenu = false
                                        activeBuilding = candidate
                                        val firstFloor = candidate.floors.first()
                                        selectedFloorCode = firstFloor.levelCode
                                        selectedRoom = firstFloor.rooms.firstOrNull()
                                        selectedPortalID = firstFloor.entryPortals(candidate).firstOrNull()?.id ?: "elevator"
                                        showTurnByTurnSteps = false
                                        resetZoom()
                                    }
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    if (onBackToCampusMap != null) {
                        TextButton(onClick = onBackToCampusMap) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = null,
                                    tint = topBarTint
                                )
                                Text(
                                    text = "Map",
                                    color = topBarTint,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        showingRoomSearch = !showingRoomSearch
                        if (!showingRoomSearch) roomSearchText = ""
                    }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search rooms",
                            tint = topBarTint
                        )
                    }
                    IconButton(onClick = { blueprintDarkMode = !blueprintDarkMode }) {
                        Icon(
                            imageVector = if (blueprintDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle CAD mode",
                            tint = topBarTint
                        )
                    }
                    TextButton(onClick = onClose) {
                        Text("Done", color = topBarTint, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bgSurface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 1. Optional Room Search Bar (searches across ALL floors of the active building)
            AnimatedVisibility(visible = showingRoomSearch) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = roomSearchText,
                        onValueChange = { roomSearchText = it },
                        placeholder = { Text("Find room or office in ${activeBuilding.shortName}...", fontSize = 12.5.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = lociAccent, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (roomSearchText.isNotEmpty()) {
                                IconButton(onClick = { roomSearchText = "" }) {
                                    Icon(Icons.Default.Cancel, contentDescription = "Clear", tint = Color.Gray, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = lociAccent,
                            unfocusedBorderColor = LociBrandState.line
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (buildingRoomSearchResults.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            buildingRoomSearchResults.forEach { (flCode, rm) ->
                                Surface(
                                    onClick = {
                                        selectedFloorCode = flCode
                                        selectedRoom = rm
                                        showAnimatedPath = true
                                        showingRoomSearch = false
                                        roomSearchText = ""
                                        resetZoom()
                                    },
                                    shape = CircleShape,
                                    color = Color.White
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Surface(shape = CircleShape, color = lociAccent.copy(alpha = 0.14f)) {
                                            Text(
                                                text = flCode,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black,
                                                color = lociAccent,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = "${rm.roomNumber} · ${rm.title}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF1A1A2E),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Slim Start Portal + Route Toggle Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(shape = CircleShape, color = lociAccent) {
                    Text(
                        text = currentFloor.levelCode,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = "From:",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (blueprintDarkMode) Color.White.copy(alpha = 0.7f) else Color.DarkGray
                )

                availablePortals.forEach { portal ->
                    val isSelected = (activePortal.id == portal.id)
                    Surface(
                        onClick = {
                            selectedPortalID = portal.id
                            showAnimatedPath = true
                        },
                        shape = CircleShape,
                        color = if (isSelected) lociAccent
                        else if (blueprintDarkMode) Color.White.copy(alpha = 0.14f)
                        else Color.White.copy(alpha = 0.92f)
                    ) {
                        Text(
                            text = portal.shortLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else if (blueprintDarkMode) Color.White else Color(0xFF1A1A2E),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                selectedRoom?.let { room ->
                    val summary = currentFloor.routeSummary(activePortal, room)
                    Surface(
                        onClick = { showAnimatedPath = !showAnimatedPath },
                        shape = CircleShape,
                        color = if (showAnimatedPath) Color(0xFF2E7D32).copy(alpha = 0.18f) else Color.White.copy(alpha = 0.9f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                contentDescription = null,
                                tint = if (showAnimatedPath) (if (blueprintDarkMode) Color(0xFF69F0AE) else Color(0xFF2E7D32)) else Color.Gray,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (showAnimatedPath) "${summary.distanceFeet} ft" else "Route Off",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (showAnimatedPath) (if (blueprintDarkMode) Color(0xFF69F0AE) else Color(0xFF2E7D32)) else Color.Gray
                            )
                        }
                    }
                }
            }

            // 3. Hero Interactive Floor Plan Canvas (Pinch-to-Zoom + Drag-to-Pan + Floor Switcher)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
            ) {
                val wPx = constraints.maxWidth.toFloat()
                val hPx = constraints.maxHeight.toFloat()
                val wDp = maxWidth
                val hDp = maxHeight

                val infiniteTransition = rememberInfiniteTransition(label = "IndoorPathDash")
                val dashPhase by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = -56f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1200, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "DashPhase"
                )

                // Zoomable & Pannable Blueprint Content
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(wPx, hPx) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextZoom = (canvasZoom * zoom).coerceIn(1f, 2.6f)
                                canvasZoom = nextZoom
                                if (nextZoom <= 1.02f) {
                                    canvasPanX = 0f
                                    canvasPanY = 0f
                                } else {
                                    val maxX = max(0f, wPx * (nextZoom - 1f) * 0.52f)
                                    val maxY = max(0f, hPx * (nextZoom - 1f) * 0.52f)
                                    canvasPanX = (canvasPanX + pan.x).coerceIn(-maxX, maxX)
                                    canvasPanY = (canvasPanY + pan.y).coerceIn(-maxY, maxY)
                                }
                            }
                        }
                        .graphicsLayer {
                            scaleX = canvasZoom
                            scaleY = canvasZoom
                            translationX = canvasPanX
                            translationY = canvasPanY
                        }
                ) {
                    // A. Clean Architectural Blueprint Canvas
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val shellW = wPx * 0.86f
                        val shellH = hPx * 0.88f
                        val shellLeft = wPx * 0.46f - shellW / 2f
                        val shellTop = hPx * 0.50f - shellH / 2f

                        drawRoundRect(
                            color = if (blueprintDarkMode) Color(0xFF132238) else Color.White.copy(alpha = 0.82f),
                            topLeft = Offset(shellLeft, shellTop),
                            size = Size(shellW, shellH),
                            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                        )

                        // Subtle CAD Grid
                        val gridStep = 24.dp.toPx()
                        val gridColor = if (blueprintDarkMode) Color(0xFF00E5FF).copy(alpha = 0.08f) else Color(0xFF1A1A2E).copy(alpha = 0.04f)
                        var gx = shellLeft + gridStep
                        while (gx < shellLeft + shellW) {
                            drawLine(gridColor, Offset(gx, shellTop), Offset(gx, shellTop + shellH), strokeWidth = 1f)
                            gx += gridStep
                        }
                        var gy = shellTop + gridStep
                        while (gy < shellTop + shellH) {
                            drawLine(gridColor, Offset(shellLeft, gy), Offset(shellLeft + shellW, gy), strokeWidth = 1f)
                            gy += gridStep
                        }

                        drawRoundRect(
                            color = if (blueprintDarkMode) Color(0xFF00E5FF).copy(alpha = 0.45f) else Color(0xFF1A1A2E).copy(alpha = 0.24f),
                            topLeft = Offset(shellLeft, shellTop),
                            size = Size(shellW, shellH),
                            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                            style = Stroke(width = 1.8.dp.toPx())
                        )

                        // Wing Backgrounds
                        val wingFill = if (blueprintDarkMode) Color(0xFF1B2E4B).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.55f)
                        val westW = wPx * 0.27f
                        val westH = hPx * 0.82f
                        drawRoundRect(
                            color = wingFill,
                            topLeft = Offset(wPx * 0.205f - westW / 2f, hPx * 0.50f - westH / 2f),
                            size = Size(westW, westH),
                            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                        )

                        val eastW = wPx * 0.29f
                        val eastH = hPx * 0.82f
                        drawRoundRect(
                            color = wingFill,
                            topLeft = Offset(wPx * 0.73f - eastW / 2f, hPx * 0.50f - eastH / 2f),
                            size = Size(eastW, eastH),
                            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                        )

                        // Hallway Corridors
                        val corridorColor = if (blueprintDarkMode) Color(0xFF0B1422) else lociBackground.copy(alpha = 0.85f)
                        val corrH = hPx * 0.80f
                        val westCorrW = wPx * 0.048f
                        drawRoundRect(
                            color = corridorColor,
                            topLeft = Offset(wPx * currentFloor.westHallwaySpineX - westCorrW / 2f, hPx * 0.50f - corrH / 2f),
                            size = Size(westCorrW, corrH),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )

                        val eastCorrW = wPx * 0.052f
                        drawRoundRect(
                            color = corridorColor,
                            topLeft = Offset(wPx * currentFloor.hallwaySpineX - eastCorrW / 2f, hPx * 0.50f - corrH / 2f),
                            size = Size(eastCorrW, corrH),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )

                        val crossW = wPx * 0.24f
                        drawRoundRect(
                            color = corridorColor,
                            topLeft = Offset(wPx * 0.46f - crossW / 2f, hPx * currentFloor.northCrossHallY - hPx * 0.022f),
                            size = Size(crossW, hPx * 0.044f),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                        drawRoundRect(
                            color = corridorColor,
                            topLeft = Offset(wPx * 0.46f - crossW / 2f, hPx * currentFloor.southCrossHallY - hPx * 0.025f),
                            size = Size(crossW, hPx * 0.050f),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )

                        if (activeBuilding.hasSkywalkAccess && (currentFloor.levelCode == "1F" || currentFloor.levelCode == "2F")) {
                            val skyW = wPx * 0.28f
                            val skyH = hPx * 0.044f
                            drawRoundRect(
                                color = Color(0xFF00BCD4).copy(alpha = if (blueprintDarkMode) 0.25f else 0.16f),
                                topLeft = Offset(wPx * 0.22f - skyW / 2f, hPx * 0.50f - skyH / 2f),
                                size = Size(skyW, skyH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }

                        // Doorway dots (and connector line ONLY for selected room to eliminate spiderweb clutter)
                        currentFloor.rooms.forEach { room ->
                            val isSel = (selectedRoom?.id == room.id)
                            val doorCenter = Offset(wPx * room.doorwayPoint.x, hPx * room.doorwayPoint.y)
                            if (isSel) {
                                val roomCenter = Offset(wPx * room.rect.midX, hPx * room.rect.midY)
                                drawLine(
                                    color = lociAccent.copy(alpha = 0.7f),
                                    start = roomCenter,
                                    end = doorCenter,
                                    strokeWidth = 4f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                )
                            }
                            drawCircle(
                                color = if (isSel) lociAccent else room.kind.color.copy(alpha = 0.72f),
                                radius = (if (isSel) 4.dp else 2.5.dp).toPx(),
                                center = doorCenter
                            )
                        }

                        // Animated Walking Path
                        val targetRoom = selectedRoom
                        if (showAnimatedPath && targetRoom != null) {
                            val waypoints = currentFloor.routeWaypoints(activePortal, targetRoom)
                            if (waypoints.size >= 2) {
                                val path = Path().apply {
                                    moveTo(wPx * waypoints.first().x, hPx * waypoints.first().y)
                                    waypoints.drop(1).forEach { pt -> lineTo(wPx * pt.x, hPx * pt.y) }
                                }
                                drawPath(
                                    path = path,
                                    color = lociAccent.copy(alpha = 0.28f),
                                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawPath(
                                    path = path,
                                    color = lociAccent,
                                    style = Stroke(
                                        width = 3.8.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 18f), dashPhase)
                                    )
                                )
                                val startOffset = Offset(wPx * waypoints.first().x, hPx * waypoints.first().y)
                                drawCircle(Color.White, 6.dp.toPx(), startOffset)
                                drawCircle(Color(0xFF2E7D32), 4.5.dp.toPx(), startOffset)

                                val endOffset = Offset(wPx * waypoints.last().x, hPx * waypoints.last().y)
                                drawCircle(Color.White, 7.dp.toPx(), endOffset)
                                drawCircle(lociAccent, 5.5.dp.toPx(), endOffset)
                            }
                        }
                    }

                    // Clean Exterior North & South Labels (outside the room area)
                    Surface(
                        shape = CircleShape,
                        color = bgSurface.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp, end = 24.dp)
                    ) {
                        Text(
                            text = "▲ N · ${activeBuilding.northReference}",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (blueprintDarkMode) Color(0xFF00E5FF) else Color.DarkGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = bgSurface.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp, end = 24.dp)
                    ) {
                        Text(
                            text = "▼ S · ${activeBuilding.southReference}",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (blueprintDarkMode) Color(0xFF00E5FF) else Color.DarkGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    // Well-Spaced Central Core Landmarks
                    currentFloor.landmarks(activeBuilding).forEach { landmark ->
                        val isPortalOrigin = (activePortal.point == landmark.point) ||
                            (activePortal.id == "elevator" && landmark.kind == MTUFloorLandmarkKind.ELEVATOR) ||
                            (activePortal.id == "main-entrance" && landmark.kind == MTUFloorLandmarkKind.ENTRANCE) ||
                            (activePortal.id == "north-stairs" && landmark.id == "lm-stairs-n") ||
                            (activePortal.id == "skywalk-portal" && landmark.kind == MTUFloorLandmarkKind.SKYWALK)
                        val xOff = wDp * landmark.point.x - 30.dp
                        val yOff = hDp * landmark.point.y - 11.dp

                        Surface(
                            shape = CircleShape,
                            color = if (isPortalOrigin) lociAccent
                            else if (blueprintDarkMode) Color(0xFF1E3252)
                            else Color.White.copy(alpha = 0.95f),
                            modifier = Modifier
                                .offset(x = xOff, y = yOff)
                                .border(
                                    width = if (isPortalOrigin) 1.5.dp else 1.dp,
                                    color = if (isPortalOrigin) Color.White else landmark.kind.tint.copy(alpha = 0.45f),
                                    shape = CircleShape
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = when (landmark.kind) {
                                        MTUFloorLandmarkKind.ELEVATOR -> Icons.Default.SwapVert
                                        MTUFloorLandmarkKind.STAIRS -> Icons.Default.Stairs
                                        MTUFloorLandmarkKind.RESTROOM -> Icons.Default.Wc
                                        MTUFloorLandmarkKind.WATER -> Icons.Default.WaterDrop
                                        MTUFloorLandmarkKind.SKYWALK -> Icons.Default.AcUnit
                                        MTUFloorLandmarkKind.ENTRANCE -> Icons.Default.MeetingRoom
                                        MTUFloorLandmarkKind.LOUNGE -> Icons.Default.Apartment
                                    },
                                    contentDescription = null,
                                    tint = if (isPortalOrigin) Color.White else landmark.kind.tint,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = landmark.title,
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPortalOrigin) Color.White else if (blueprintDarkMode) Color.White else Color(0xFF1A1A2E),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // B. Interactive Rooms on Current Floor (CAD Dark Mode properly supported!)
                    currentFloor.rooms.forEach { room ->
                        val isSelected = (selectedRoom?.id == room.id)
                        val roomW = (wDp * room.rect.width - 3.5.dp).coerceAtLeast(24.dp)
                        val roomH = (hDp * room.rect.height - 3.dp).coerceAtLeast(20.dp)
                        val leftX = wDp * room.rect.x + 1.75.dp
                        val topY = hDp * room.rect.y + 1.5.dp
                        val isCompact = (roomH < 42.dp)
                        val kindColor = room.kind.color
                        val cornerShape = RoundedCornerShape(if (isCompact) 7.dp else 10.dp)
                        val cardBg = when {
                            isSelected && blueprintDarkMode -> lociAccent.copy(alpha = 0.45f)
                            isSelected -> Color(0xFFEDE4FF)
                            blueprintDarkMode -> Color(0xFF1B2E4B)
                            else -> Color.White.copy(alpha = 0.97f)
                        }
                        val titleColor = if (blueprintDarkMode) Color.White else Color(0xFF1A1A2E)

                        Surface(
                            onClick = {
                                selectedRoom = room
                                showAnimatedPath = true
                            },
                            shape = cornerShape,
                            color = cardBg,
                            shadowElevation = if (isSelected) 5.dp else 1.dp,
                            modifier = Modifier
                                .offset(x = leftX, y = topY)
                                .size(width = roomW, height = roomH)
                                .border(
                                    width = if (isSelected) 2.2.dp else 1.1.dp,
                                    color = if (isSelected) lociAccent else kindColor.copy(alpha = 0.55f),
                                    shape = cornerShape
                                )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 3.dp, top = 3.dp, bottom = 3.dp)
                                        .width(3.5.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (isSelected) lociAccent else kindColor)
                                )

                                if (isCompact) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = room.roomNumber.replace("Rm ", ""),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (isSelected) (if (blueprintDarkMode) Color.White else lociAccent) else kindColor,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = room.title,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = titleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 5.dp, vertical = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = room.roomNumber,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (isSelected) (if (blueprintDarkMode) Color.White else lociAccent) else titleColor,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = room.title,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = titleColor.copy(alpha = 0.88f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (roomH > 60.dp) {
                                            Text(
                                                text = room.roleBadge,
                                                fontSize = 7.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = kindColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Zoom Pill (Bottom-Left)
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val next = (canvasZoom - 0.35f).coerceAtLeast(1f)
                                canvasZoom = next
                                if (next <= 1.02f) {
                                    canvasPanX = 0f; canvasPanY = 0f
                                }
                            },
                            enabled = canvasZoom > 1.02f,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Zoom out", modifier = Modifier.size(14.dp))
                        }
                        Text(
                            text = "${(canvasZoom * 100).roundToInt()}%",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = lociAccent,
                            modifier = Modifier
                                .clickable { resetZoom() }
                                .padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = {
                                canvasZoom = (canvasZoom + 0.35f).coerceAtMost(2.6f)
                            },
                            enabled = canvasZoom < 2.55f,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Zoom in", modifier = Modifier.size(14.dp))
                        }
                    }
                }

                // Vertical Floor Switcher Pill on Right Side
                if (activeBuilding.floors.size > 1) {
                    val isManyFloors = activeBuilding.floors.size > 4
                    val btnSize = if (isManyFloors) 32.dp else 38.dp
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.92f),
                        shadowElevation = 5.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 10.dp, bottom = 10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(5.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isManyFloors) 4.dp else 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            activeBuilding.floors.reversed().forEach { floor ->
                                val isSel = (floor.levelCode == selectedFloorCode)
                                Box(
                                    modifier = Modifier
                                        .size(btnSize)
                                        .clip(CircleShape)
                                        .background(if (isSel) lociAccent else Color.White)
                                        .clickable {
                                            selectedFloorCode = floor.levelCode
                                            selectedRoom = floor.rooms.firstOrNull()
                                            showTurnByTurnSteps = false
                                            selectedPortalID = floor.entryPortals(activeBuilding).firstOrNull()?.id ?: "elevator"
                                            resetZoom()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = floor.levelCode,
                                        fontSize = if (isManyFloors) 10.5.sp else 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) Color.White else Color(0xFF1A1A2E)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Slim Room Quick-Jump Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                currentFloor.rooms.forEach { room ->
                    val isSelected = (selectedRoom?.id == room.id)
                    Surface(
                        onClick = {
                            selectedRoom = room
                            showAnimatedPath = true
                        },
                        shape = CircleShape,
                        color = if (isSelected) lociAccent
                        else if (blueprintDarkMode) Color.White.copy(alpha = 0.12f)
                        else Color.White.copy(alpha = 0.94f),
                        modifier = Modifier.border(
                            width = 1.dp,
                            color = if (isSelected) Color.Transparent else room.kind.color.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.5.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) Color.White else room.kind.color)
                            )
                            Text(
                                text = "${room.roomNumber} · ${room.title}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else if (blueprintDarkMode) Color.White else Color(0xFF1A1A2E),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 5. Clean Compact Bottom Room Inspector Card
            selectedRoom?.let { room ->
                val routeInfo = currentFloor.routeSummary(activePortal, room)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${room.roomNumber} · ${room.title}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = Color(0xFF1A1A2E),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${room.wingName} · ${room.officeHours}",
                                    fontSize = 11.5.sp,
                                    color = Color.DarkGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(shape = CircleShape, color = room.kind.color) {
                                Text(
                                    text = room.roleBadge,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Expandable Turn-by-Turn Indoor Steps + Floor Contacts
                        AnimatedVisibility(visible = showTurnByTurnSteps) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = lociBackground.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(9.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        routeInfo.steps.forEachIndexed { idx, step ->
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(lociAccent),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "${idx + 1}",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                }
                                                Text(
                                                    text = step,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Color(0xFF1A1A2E)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (floorContacts.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        floorContacts.forEach { person ->
                                            Surface(
                                                onClick = {
                                                    MTUCampusData.matchBuilding(person)?.let { m ->
                                                        if (m.building.id != activeBuilding.id) {
                                                            activeBuilding = m.building
                                                        }
                                                        if (m.floorCode != null) {
                                                            selectedFloorCode = m.floorCode
                                                        }
                                                        if (m.room != null) {
                                                            selectedRoom = m.room
                                                        }
                                                        showAnimatedPath = true
                                                    }
                                                },
                                                shape = CircleShape,
                                                color = lociBackground.copy(alpha = 0.45f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Default.Person, contentDescription = null, tint = lociAccent, modifier = Modifier.size(12.dp))
                                                    Text(person.name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1A2E))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Action Buttons: Directions Steps + Phone Icon + Email Icon
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    showAnimatedPath = true
                                    showTurnByTurnSteps = !showTurnByTurnSteps
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = lociAccent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.Route, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (showTurnByTurnSteps) "Hide Steps" else "Directions · ${routeInfo.distanceFeet} ft (~${routeInfo.seconds}s)",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${room.phone}")))
                                    } catch (_: Exception) {
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = lociAccent.copy(alpha = 0.14f)
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp, 38.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Phone, contentDescription = "Call ${room.phone}", tint = lociAccent, modifier = Modifier.size(16.dp))
                                }
                            }

                            Surface(
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${room.email}")))
                                    } catch (_: Exception) {
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = lociAccent.copy(alpha = 0.14f)
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp, 38.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Email, contentDescription = "Email ${room.email}", tint = lociAccent, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
