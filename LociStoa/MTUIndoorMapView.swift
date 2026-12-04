import SwiftUI

struct MTUIndoorMapView: View {
    @Environment(\.dismiss) private var dismiss
    
    let building: MTUBuilding
    var initialFloorCode: String? = nil
    var initialRoom: MTUFloorRoom? = nil
    var directoryContacts: [Contact] = []
    var onBackToCampusMap: (() -> Void)? = nil
    var onClose: (() -> Void)? = nil
    
    @State private var overrideBuilding: MTUBuilding? = nil
    @State private var selectedFloorCode: String = "1F"
    @State private var selectedRoom: MTUFloorRoom? = nil
    @State private var selectedPortalID: String = "main-entrance"
    @State private var showAnimatedPath: Bool = true
    @State private var showTurnByTurnSteps: Bool = false
    @State private var blueprintDarkMode: Bool = false
    @State private var showingRoomSearch: Bool = false
    @State private var roomSearchText: String = ""
    
    // Smooth Pinch-to-Zoom + Drag-to-Pan State
    @State private var canvasZoom: CGFloat = 1.0
    @State private var pinchBaseZoom: CGFloat = 1.0
    @State private var canvasOffset: CGSize = .zero
    @State private var lastDragOffset: CGSize = .zero
    
    private var activeBuilding: MTUBuilding {
        overrideBuilding ?? building
    }
    
    private var currentFloor: MTUFloorLevel {
        activeBuilding.floors.first(where: { $0.levelCode == selectedFloorCode }) ?? activeBuilding.floors[0]
    }
    
    private var availablePortals: [MTUFloorEntryPortal] {
        currentFloor.entryPortals(for: activeBuilding)
    }
    
    private var activePortal: MTUFloorEntryPortal {
        availablePortals.first(where: { $0.id == selectedPortalID }) ?? availablePortals[0]
    }
    
    /// Search across ALL floors of the active building
    private var buildingRoomSearchResults: [(floorCode: String, room: MTUFloorRoom)] {
        let q = roomSearchText.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else { return [] }
        let prefixText = activeBuilding.matchingOfficePrefixes.joined(separator: " ")
        var hits: [(floorCode: String, room: MTUFloorRoom, score: Int, order: Int)] = []
        var order = 0
        for floor in activeBuilding.floors {
            for room in floor.rooms {
                let extraKw = LociKeywordSearch.personExtraKeywords(name: room.title, email: room.email, fac: nil)
                if let s = LociKeywordSearch.score(
                    query: q,
                    primary: "\(room.title) \(room.roomNumber)",
                    secondary: "\(room.subtitle) \(room.roleBadge) \(room.email) \(room.phone) \(floor.levelCode) \(activeBuilding.name) \(activeBuilding.shortName)",
                    keywords: "\(prefixText) \(extraKw)"
                ) {
                    hits.append((floor.levelCode, room, s, order))
                    order += 1
                }
            }
        }
        hits.sort { lhs, rhs in
            if lhs.score != rhs.score { return lhs.score > rhs.score }
            return lhs.order < rhs.order
        }
        return hits.prefix(10).map { ($0.floorCode, $0.room) }
    }
    
    private var floorContacts: [Contact] {
        directoryContacts.filter { contact in
            guard let office = contact.office else { return false }
            let matchesBuilding = activeBuilding.matchingOfficePrefixes.contains { office.localizedCaseInsensitiveContains($0) }
            guard matchesBuilding else { return false }
            if selectedFloorCode == "GF" {
                return office.localizedCaseInsensitiveContains("G0")
            }
            let floorDigit = String(selectedFloorCode.prefix(1))
            let roomNumbers = office.components(separatedBy: CharacterSet.decimalDigits.inverted).filter { !$0.isEmpty }
            if let num = roomNumbers.first {
                return num.hasPrefix(floorDigit)
            }
            return selectedFloorCode == "1F"
        }
    }
    
    private var bgSurface: Color {
        blueprintDarkMode ? Color(red: 0.06, green: 0.10, blue: 0.17) : lociBackground
    }
    
    var body: some View {
        NavigationStack {
            ZStack {
                bgSurface.ignoresSafeArea()
                
                VStack(spacing: 6) {
                    // 1. Clean Top Controls (Route Start Portals + Optional Room Search)
                    topControlBar
                    
                    // 2. Hero Interactive Architectural Floor Plan Canvas + Floor Switcher + Zoom Controls
                    ZStack(alignment: .bottomTrailing) {
                        GeometryReader { geo in
                            let w = geo.size.width
                            let h = geo.size.height
                            
                            ZStack {
                                // A. Clean Architectural Blueprint Shell, Corridors & Well-Spaced Core Landmarks
                                architecturalBlueprintLayer(w: w, h: h)
                                    .allowsHitTesting(false)
                                
                                // B. Interactive Rooms on Current Floor
                                ForEach(currentFloor.rooms) { room in
                                    roomButton(for: room, w: w, h: h)
                                }
                                
                                // C. Animated Multi-Segment Walking Path from Selected Portal to Room Doorway
                                if showAnimatedPath, let targetRoom = selectedRoom {
                                    walkingPathOverlay(to: targetRoom, w: w, h: h)
                                        .allowsHitTesting(false)
                                }
                            }
                            .scaleEffect(canvasZoom)
                            .offset(canvasOffset)
                            .contentShape(Rectangle())
                            .onTapGesture(count: 2) {
                                if canvasZoom > 1.15 {
                                    resetZoom()
                                } else {
                                    withAnimation(.spring(response: 0.32, dampingFraction: 0.8)) {
                                        canvasZoom = 1.65
                                        pinchBaseZoom = 1.65
                                    }
                                }
                            }
                            .simultaneousGesture(
                                MagnificationGesture()
                                    .onChanged { value in
                                        let nextZoom = min(2.8, max(1.0, pinchBaseZoom * value))
                                        canvasZoom = nextZoom
                                        if nextZoom <= 1.02 {
                                            canvasOffset = .zero
                                            lastDragOffset = .zero
                                        } else {
                                            canvasOffset = clampedOffset(canvasOffset, zoom: nextZoom, w: w, h: h)
                                        }
                                    }
                                    .onEnded { _ in
                                        pinchBaseZoom = canvasZoom
                                        lastDragOffset = canvasOffset
                                    }
                            )
                            .simultaneousGesture(
                                DragGesture(minimumDistance: 10)
                                    .onChanged { value in
                                        guard canvasZoom > 1.02 else { return }
                                        let raw = CGSize(
                                            width: lastDragOffset.width + value.translation.width,
                                            height: lastDragOffset.height + value.translation.height
                                        )
                                        canvasOffset = clampedOffset(raw, zoom: canvasZoom, w: w, h: h)
                                    }
                                    .onEnded { _ in
                                        lastDragOffset = canvasOffset
                                    }
                            )
                        }
                        .clipped()
                        
                        // Floating Zoom Pill (Bottom-Left of Canvas)
                        HStack {
                            zoomControlPill
                            Spacer()
                        }
                        .padding(.leading, 12)
                        .padding(.bottom, 12)
                        
                        // Vertical Floor Switcher Pill on Right Side
                        if activeBuilding.floors.count > 1 {
                            floorSwitcherColumn
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    
                    // 3. Slim Quick-Jump Room Strip
                    floorRoomStrip
                    
                    // 4. Clean, Compact Bottom Room Inspector Card
                    if let room = selectedRoom {
                        roomInspectorCard(for: room)
                    }
                }
            }
            .navigationTitle("")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    if let onBackToCampusMap {
                        Button(action: onBackToCampusMap) {
                            HStack(spacing: 3) {
                                Image(systemName: "chevron.left")
                                    .font(.system(size: 13, weight: .bold))
                                Text("Map")
                                    .font(.subheadline.bold())
                            }
                            .foregroundColor(blueprintDarkMode ? .cyan : lociAccent)
                        }
                    }
                }
                
                ToolbarItem(placement: .principal) {
                    // Building Switcher Menu right in the navigation bar
                    Menu {
                        Section("Switch Building (25 MTU Buildings)") {
                            ForEach(MTUCampusData.buildings) { candidate in
                                Button(action: {
                                    switchToBuilding(candidate)
                                }) {
                                    Label(
                                        "#\(candidate.buildingNumber) · \(candidate.shortName)",
                                        systemImage: candidate.id == activeBuilding.id ? "checkmark.circle.fill" : "building.2.fill"
                                    )
                                }
                            }
                        }
                    } label: {
                        HStack(spacing: 5) {
                            Text("\(activeBuilding.shortName) #\(activeBuilding.buildingNumber)")
                                .font(.subheadline.bold())
                                .foregroundColor(blueprintDarkMode ? .white : .primary)
                                .lineLimit(1)
                            Image(systemName: "chevron.down")
                                .font(.system(size: 10, weight: .bold))
                                .foregroundColor(blueprintDarkMode ? .cyan : lociAccent)
                        }
                        .padding(.horizontal, 10)
                        .padding(.vertical, 5)
                        .background(blueprintDarkMode ? Color.white.opacity(0.12) : Color.white.opacity(0.9))
                        .clipShape(Capsule())
                    }
                }
                
                ToolbarItemGroup(placement: .confirmationAction) {
                    Button(action: {
                        withAnimation(.easeInOut(duration: 0.2)) {
                            showingRoomSearch.toggle()
                            if !showingRoomSearch { roomSearchText = "" }
                        }
                    }) {
                        Image(systemName: showingRoomSearch ? "magnifyingglass.circle.fill" : "magnifyingglass")
                            .foregroundColor(blueprintDarkMode ? .cyan : lociAccent)
                    }
                    
                    Button(action: {
                        withAnimation(.easeInOut(duration: 0.2)) {
                            blueprintDarkMode.toggle()
                        }
                    }) {
                        Image(systemName: blueprintDarkMode ? "sun.max.fill" : "moon.stars.fill")
                            .foregroundColor(blueprintDarkMode ? .cyan : lociAccent)
                    }
                    
                    Button("Done") {
                        if let onClose {
                            onClose()
                        } else {
                            dismiss()
                        }
                    }
                    .font(.subheadline.bold())
                    .foregroundColor(blueprintDarkMode ? .cyan : lociAccent)
                }
            }
            .onAppear {
                let startFloor = initialFloorCode ?? activeBuilding.floors.first?.levelCode ?? "1F"
                selectedFloorCode = startFloor
                if let initialRoom = initialRoom {
                    selectedRoom = initialRoom
                } else if let floor = activeBuilding.floors.first(where: { $0.levelCode == startFloor }) ?? activeBuilding.floors.first {
                    selectedRoom = floor.rooms.first
                }
                syncPortalForCurrentFloor()
            }
        }
    }
    
    // MARK: - 1. Clean Top Bar (Floor Subtitle + Start Portal + Optional Room Search)
    private var topControlBar: some View {
        VStack(spacing: 6) {
            if showingRoomSearch {
                VStack(spacing: 6) {
                    HStack(spacing: 8) {
                        Image(systemName: "magnifyingglass")
                            .font(.caption.bold())
                            .foregroundColor(.secondary)
                        TextField("Find room or office in \(activeBuilding.shortName)...", text: $roomSearchText)
                            .font(.subheadline)
                            .autocorrectionDisabled(true)
                        if !roomSearchText.isEmpty {
                            Button(action: { roomSearchText = "" }) {
                                Image(systemName: "xmark.circle.fill")
                                    .foregroundColor(.secondary)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 12)
                    .frame(height: 38)
                    .background(Color.white)
                    .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                    
                    if !buildingRoomSearchResults.isEmpty {
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 6) {
                                ForEach(buildingRoomSearchResults, id: \.room.id) { hit in
                                    Button(action: {
                                        withAnimation(.spring(response: 0.3, dampingFraction: 0.8)) {
                                            selectedFloorCode = hit.floorCode
                                            selectedRoom = hit.room
                                            showAnimatedPath = true
                                            showingRoomSearch = false
                                            roomSearchText = ""
                                            syncPortalForCurrentFloor()
                                            resetZoom()
                                        }
                                    }) {
                                        HStack(spacing: 5) {
                                            Text(hit.floorCode)
                                                .font(.system(size: 10, weight: .heavy, design: .rounded))
                                                .padding(.horizontal, 5)
                                                .padding(.vertical, 2)
                                                .background(lociAccent.opacity(0.14))
                                                .foregroundColor(lociAccent)
                                                .clipShape(Capsule())
                                            Text("\(hit.room.roomNumber) · \(hit.room.title)")
                                                .font(.system(size: 11.5, weight: .semibold))
                                                .foregroundColor(.primary)
                                                .lineLimit(1)
                                        }
                                        .padding(.horizontal, 9)
                                        .padding(.vertical, 5)
                                        .background(Color.white)
                                        .clipShape(Capsule())
                                    }
                                    .buttonStyle(.plain)
                                }
                            }
                        }
                    }
                }
                .padding(.horizontal, 14)
            }
            
            // Slim single row: Start Portals + Route Toggle
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    Text(currentFloor.levelCode)
                        .font(.system(size: 11, weight: .heavy, design: .rounded))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 5)
                        .background(lociAccent)
                        .foregroundColor(.white)
                        .clipShape(Capsule())
                    
                    Text("From:")
                        .font(.system(size: 10.5, weight: .bold))
                        .foregroundColor(blueprintDarkMode ? .white.opacity(0.7) : .secondary)
                    
                    ForEach(availablePortals) { portal in
                        let isSelected = (activePortal.id == portal.id)
                        Button(action: {
                            withAnimation(.spring(response: 0.28, dampingFraction: 0.8)) {
                                selectedPortalID = portal.id
                                showAnimatedPath = true
                            }
                        }) {
                            HStack(spacing: 4) {
                                Image(systemName: portal.icon)
                                    .font(.system(size: 10, weight: .bold))
                                Text(portal.shortLabel)
                                    .font(.system(size: 11, weight: .bold))
                            }
                            .padding(.horizontal, 9)
                            .padding(.vertical, 5)
                            .background(isSelected ? lociAccent : (blueprintDarkMode ? Color.white.opacity(0.14) : Color.white.opacity(0.92)))
                            .foregroundColor(isSelected ? .white : (blueprintDarkMode ? .white : .primary))
                            .clipShape(Capsule())
                        }
                        .buttonStyle(.plain)
                    }
                    
                    // Route On/Off Pill with live distance
                    if let room = selectedRoom {
                        let summary = currentFloor.routeSummary(from: activePortal, to: room, building: activeBuilding)
                        Button(action: {
                            withAnimation(.easeInOut(duration: 0.2)) {
                                showAnimatedPath.toggle()
                            }
                        }) {
                            HStack(spacing: 4) {
                                Image(systemName: "figure.walk")
                                    .font(.system(size: 10, weight: .bold))
                                Text(showAnimatedPath ? "\(summary.distanceFeet) ft" : "Route Off")
                                    .font(.system(size: 11, weight: .bold, design: .rounded))
                            }
                            .padding(.horizontal, 9)
                            .padding(.vertical, 5)
                            .background(showAnimatedPath ? Color.green.opacity(0.18) : Color.white.opacity(0.9))
                            .foregroundColor(showAnimatedPath ? (blueprintDarkMode ? .green : Color(red: 0.1, green: 0.5, blue: 0.2)) : .secondary)
                            .clipShape(Capsule())
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.horizontal, 14)
            }
        }
        .padding(.top, 2)
    }
    
    // MARK: - Zoom & Navigation Helpers
    private func clampedOffset(_ proposed: CGSize, zoom: CGFloat, w: CGFloat, h: CGFloat) -> CGSize {
        let maxX = max(0, w * (zoom - 1.0) * 0.52)
        let maxY = max(0, h * (zoom - 1.0) * 0.52)
        return CGSize(
            width: min(maxX, max(-maxX, proposed.width)),
            height: min(maxY, max(-maxY, proposed.height))
        )
    }
    
    private func resetZoom() {
        withAnimation(.spring(response: 0.32, dampingFraction: 0.82)) {
            canvasZoom = 1.0
            pinchBaseZoom = 1.0
            canvasOffset = .zero
            lastDragOffset = .zero
        }
    }
    
    private func stepZoom(by delta: CGFloat) {
        withAnimation(.spring(response: 0.28, dampingFraction: 0.82)) {
            let next = min(2.6, max(1.0, canvasZoom + delta))
            canvasZoom = next
            pinchBaseZoom = next
            if next <= 1.02 {
                canvasOffset = .zero
                lastDragOffset = .zero
            }
        }
    }
    
    private func syncPortalForCurrentFloor() {
        if !availablePortals.contains(where: { $0.id == selectedPortalID }) {
            selectedPortalID = availablePortals.first?.id ?? "elevator"
        }
    }
    
    private func switchToBuilding(_ candidate: MTUBuilding) {
        withAnimation(.spring(response: 0.32, dampingFraction: 0.82)) {
            overrideBuilding = candidate
            let firstFloor = candidate.floors.first
            selectedFloorCode = firstFloor?.levelCode ?? "1F"
            selectedRoom = firstFloor?.rooms.first
            selectedPortalID = firstFloor?.entryPortals(for: candidate).first?.id ?? "elevator"
            showTurnByTurnSteps = false
            resetZoom()
        }
    }
    
    // MARK: - 2. Clean Architectural Blueprint Layer
    private func architecturalBlueprintLayer(w: CGFloat, h: CGFloat) -> some View {
        let shellFill = blueprintDarkMode ? Color(red: 0.09, green: 0.14, blue: 0.24).opacity(0.95) : Color.white.opacity(0.80)
        let shellStroke = blueprintDarkMode ? Color.cyan.opacity(0.45) : Color.primary.opacity(0.24)
        let wingFill = blueprintDarkMode ? Color(red: 0.12, green: 0.18, blue: 0.30).opacity(0.7) : Color.white.opacity(0.55)
        let corridorFill = blueprintDarkMode ? Color(red: 0.05, green: 0.09, blue: 0.16) : lociBackground.opacity(0.85)
        let gridStroke = blueprintDarkMode ? Color.cyan.opacity(0.08) : Color.primary.opacity(0.04)
        
        return ZStack {
            // Outer Building Footprint Shell
            RoundedRectangle(cornerRadius: 18, style: .continuous)
                .fill(shellFill)
                .frame(width: w * 0.86, height: h * 0.88)
                .overlay(
                    Canvas { ctx, size in
                        let step: CGFloat = 24
                        var gridPath = Path()
                        var x: CGFloat = step
                        while x < size.width {
                            gridPath.move(to: CGPoint(x: x, y: 0))
                            gridPath.addLine(to: CGPoint(x: x, y: size.height))
                            x += step
                        }
                        var y: CGFloat = step
                        while y < size.height {
                            gridPath.move(to: CGPoint(x: 0, y: y))
                            gridPath.addLine(to: CGPoint(x: size.width, y: y))
                            y += step
                        }
                        ctx.stroke(gridPath, with: .color(gridStroke), lineWidth: 0.75)
                    }
                    .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 18, style: .continuous)
                        .stroke(shellStroke, lineWidth: 1.8)
                )
                .position(x: w * 0.46, y: h * 0.50)
            
            // Wing Backgrounds
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .fill(wingFill)
                .frame(width: w * 0.27, height: h * 0.82)
                .position(x: w * 0.205, y: h * 0.50)
            
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .fill(wingFill)
                .frame(width: w * 0.29, height: h * 0.82)
                .position(x: w * 0.73, y: h * 0.50)
            
            // Hallway Corridor Network
            RoundedRectangle(cornerRadius: 5)
                .fill(corridorFill)
                .frame(width: w * 0.048, height: h * 0.80)
                .position(x: w * currentFloor.westHallwaySpineX, y: h * 0.50)
            
            RoundedRectangle(cornerRadius: 5)
                .fill(corridorFill)
                .frame(width: w * 0.052, height: h * 0.80)
                .position(x: w * currentFloor.hallwaySpineX, y: h * 0.50)
            
            RoundedRectangle(cornerRadius: 5)
                .fill(corridorFill)
                .frame(width: w * 0.24, height: h * 0.044)
                .position(x: w * 0.46, y: h * currentFloor.northCrossHallY)
            
            RoundedRectangle(cornerRadius: 5)
                .fill(corridorFill)
                .frame(width: w * 0.24, height: h * 0.050)
                .position(x: w * 0.46, y: h * currentFloor.southCrossHallY)
            
            // Skywalk Connector
            if activeBuilding.hasSkywalkAccess && (currentFloor.levelCode == "1F" || currentFloor.levelCode == "2F") {
                RoundedRectangle(cornerRadius: 4)
                    .fill(Color.cyan.opacity(blueprintDarkMode ? 0.25 : 0.16))
                    .frame(width: w * 0.28, height: h * 0.044)
                    .overlay(
                        RoundedRectangle(cornerRadius: 4)
                            .stroke(Color.cyan.opacity(0.6), style: StrokeStyle(lineWidth: 1, dash: [3, 2]))
                    )
                    .position(x: w * 0.22, y: h * 0.50)
            }
            
            // Subtle Exterior North & South Labels (Positioned cleanly outside room area)
            Text("▲ N · \(activeBuilding.northReference)")
                .font(.system(size: 8.5, weight: .bold, design: .rounded))
                .foregroundColor(blueprintDarkMode ? .cyan.opacity(0.85) : .secondary)
                .lineLimit(1)
                .padding(.horizontal, 8)
                .padding(.vertical, 2)
                .background((blueprintDarkMode ? Color(red: 0.06, green: 0.10, blue: 0.17) : lociBackground).opacity(0.9))
                .clipShape(Capsule())
                .position(x: w * 0.46, y: h * 0.03)
            
            Text("▼ S · \(activeBuilding.southReference)")
                .font(.system(size: 8.5, weight: .bold, design: .rounded))
                .foregroundColor(blueprintDarkMode ? .cyan.opacity(0.85) : .secondary)
                .lineLimit(1)
                .padding(.horizontal, 8)
                .padding(.vertical, 2)
                .background((blueprintDarkMode ? Color(red: 0.06, green: 0.10, blue: 0.17) : lociBackground).opacity(0.9))
                .clipShape(Capsule())
                .position(x: w * 0.46, y: h * 0.97)
            
            // Well-Spaced Central Core Landmarks
            ForEach(currentFloor.landmarks(for: activeBuilding)) { landmark in
                let isPortalOrigin = (activePortal.point == landmark.point) ||
                    (activePortal.id == "elevator" && landmark.kind == .elevator) ||
                    (activePortal.id == "main-entrance" && landmark.kind == .entrance) ||
                    (activePortal.id == "north-stairs" && landmark.id == "lm-stairs-n") ||
                    (activePortal.id == "skywalk-portal" && landmark.kind == .skywalk)
                HStack(spacing: 3) {
                    Image(systemName: landmark.kind.icon)
                        .font(.system(size: 9.5, weight: .bold))
                        .foregroundColor(isPortalOrigin ? .white : landmark.kind.tint)
                    Text(landmark.title)
                        .font(.system(size: 7.5, weight: .bold, design: .rounded))
                        .foregroundColor(isPortalOrigin ? .white : (blueprintDarkMode ? .white.opacity(0.9) : .primary.opacity(0.85)))
                        .lineLimit(1)
                }
                .padding(.horizontal, 6)
                .padding(.vertical, 4)
                .background(isPortalOrigin ? lociAccent : (blueprintDarkMode ? Color(red: 0.14, green: 0.22, blue: 0.36) : Color.white.opacity(0.95)))
                .clipShape(Capsule())
                .overlay(
                    Capsule()
                        .stroke(isPortalOrigin ? Color.white.opacity(0.8) : landmark.kind.tint.opacity(0.45), lineWidth: isPortalOrigin ? 1.5 : 1)
                )
                .position(x: w * landmark.point.x, y: h * landmark.point.y)
            }
        }
    }
    
    // MARK: - 3. Interactive Room Card & Doorway Marker
    private func roomButton(for room: MTUFloorRoom, w: CGFloat, h: CGFloat) -> some View {
        let isSelected = (selectedRoom?.id == room.id)
        let roomW = max(24, (w * room.rect.width) - 4.0)
        let roomH = max(20, (h * room.rect.height) - 3.5)
        let roomX = w * room.rect.midX
        let roomY = h * room.rect.midY
        let isCompact = (roomH < 44)
        let kindColor = room.kind.color
        let doorPt = CGPoint(x: w * room.doorwayPoint.x, y: h * room.doorwayPoint.y)
        
        return ZStack {
            // Only draw doorway tick line for selected room to avoid spiderweb clutter
            if isSelected {
                Path { path in
                    path.move(to: CGPoint(x: roomX, y: roomY))
                    path.addLine(to: doorPt)
                }
                .stroke(lociAccent.opacity(0.7), style: StrokeStyle(lineWidth: 2, dash: [3, 2]))
                .allowsHitTesting(false)
            }
            
            // Doorway Threshold Dot on Corridor Edge
            Circle()
                .fill(isSelected ? lociAccent : kindColor.opacity(0.7))
                .frame(width: isSelected ? 8 : 5, height: isSelected ? 8 : 5)
                .position(doorPt)
                .allowsHitTesting(false)
            
            Button(action: {
                withAnimation(.spring(response: 0.28, dampingFraction: 0.8)) {
                    selectedRoom = room
                    showAnimatedPath = true
                }
            }) {
                ZStack {
                    RoundedRectangle(cornerRadius: isCompact ? 7 : 10, style: .continuous)
                        .fill(
                            isSelected
                                ? (blueprintDarkMode ? lociAccent.opacity(0.42) : lociAccent.opacity(0.18))
                                : (blueprintDarkMode ? Color(red: 0.14, green: 0.21, blue: 0.34).opacity(0.96) : Color.white.opacity(0.97))
                        )
                        .overlay(
                            RoundedRectangle(cornerRadius: isCompact ? 7 : 10, style: .continuous)
                                .stroke(isSelected ? lociAccent : kindColor.opacity(0.55), lineWidth: isSelected ? 2.4 : 1.1)
                        )
                        .shadow(color: isSelected ? lociAccent.opacity(0.32) : .black.opacity(0.05), radius: isSelected ? 6 : 2, y: 1)
                    
                    // Left category accent stripe
                    HStack(spacing: 0) {
                        RoundedRectangle(cornerRadius: 3)
                            .fill(isSelected ? lociAccent : kindColor)
                            .frame(width: 3.5)
                            .padding(.vertical, isCompact ? 3 : 5)
                            .padding(.leading, 3)
                        Spacer()
                    }
                    
                    if isCompact {
                        HStack(spacing: 4) {
                            Text(room.roomNumber.replacingOccurrences(of: "Rm ", with: ""))
                                .font(.system(size: 10, weight: .heavy, design: .rounded))
                                .foregroundColor(isSelected ? (blueprintDarkMode ? .white : lociAccent) : kindColor)
                            Text(room.title)
                                .font(.system(size: 9.5, weight: .semibold))
                                .foregroundColor(blueprintDarkMode ? .white.opacity(0.92) : .primary)
                                .lineLimit(1)
                        }
                        .padding(.leading, 9)
                        .padding(.trailing, 4)
                    } else {
                        VStack(spacing: 2) {
                            Text(room.roomNumber)
                                .font(.system(size: 11, weight: .heavy, design: .rounded))
                                .foregroundColor(isSelected ? (blueprintDarkMode ? .white : lociAccent) : (blueprintDarkMode ? .white : .primary))
                            Text(room.title)
                                .font(.system(size: 9.5, weight: .semibold))
                                .foregroundColor(blueprintDarkMode ? .white.opacity(0.86) : .primary.opacity(0.86))
                                .lineLimit(1)
                                .padding(.horizontal, 6)
                            if roomH > 64 {
                                Text(room.roleBadge)
                                    .font(.system(size: 8, weight: .bold))
                                    .foregroundColor(kindColor)
                                    .lineLimit(1)
                            }
                        }
                        .padding(.leading, 4)
                    }
                }
                .frame(width: roomW, height: roomH)
                .contentShape(RoundedRectangle(cornerRadius: isCompact ? 7 : 10, style: .continuous))
            }
            .buttonStyle(.plain)
            .frame(width: roomW, height: roomH)
            .position(x: roomX, y: roomY)
        }
    }
    
    // MARK: - 4. Animated Walking Path Overlay
    private func walkingPathOverlay(to targetRoom: MTUFloorRoom, w: CGFloat, h: CGFloat) -> some View {
        let waypoints = currentFloor.routeWaypoints(from: activePortal, to: targetRoom)
        let scaledPoints = waypoints.map { CGPoint(x: w * $0.x, y: h * $0.y) }
        let startPt = scaledPoints.first ?? .zero
        let endPt = scaledPoints.last ?? .zero
        
        return TimelineView(.animation(minimumInterval: 1.0 / 30.0)) { timeline in
            let elapsed = timeline.date.timeIntervalSinceReferenceDate
            let phase = -CGFloat((elapsed.truncatingRemainder(dividingBy: 1.2)) / 1.2) * 28.0
            
            ZStack {
                Path { path in
                    guard let first = scaledPoints.first else { return }
                    path.move(to: first)
                    for pt in scaledPoints.dropFirst() {
                        path.addLine(to: pt)
                    }
                }
                .stroke(
                    lociAccent.opacity(0.26),
                    style: StrokeStyle(lineWidth: 9, lineCap: .round, lineJoin: .round)
                )
                
                Path { path in
                    guard let first = scaledPoints.first else { return }
                    path.move(to: first)
                    for pt in scaledPoints.dropFirst() {
                        path.addLine(to: pt)
                    }
                }
                .stroke(
                    lociAccent,
                    style: StrokeStyle(
                        lineWidth: 3.8,
                        lineCap: .round,
                        lineJoin: .round,
                        dash: [6, 7],
                        dashPhase: phase
                    )
                )
                
                Circle()
                    .fill(Color.green)
                    .frame(width: 10, height: 10)
                    .overlay(Circle().stroke(Color.white, lineWidth: 2))
                    .position(startPt)
                
                Circle()
                    .fill(lociAccent)
                    .frame(width: 12, height: 12)
                    .overlay(Circle().stroke(Color.white, lineWidth: 2))
                    .shadow(color: lociAccent.opacity(0.5), radius: 3)
                    .position(endPt)
            }
        }
    }
    
    // MARK: - 5. Floating Zoom Controls & Floor Switcher
    private var zoomControlPill: some View {
        HStack(spacing: 2) {
            Button(action: { stepZoom(by: -0.35) }) {
                Image(systemName: "minus")
                    .font(.system(size: 11, weight: .bold))
                    .frame(width: 30, height: 30)
                    .foregroundColor(canvasZoom <= 1.02 ? .secondary.opacity(0.4) : .primary)
            }
            .disabled(canvasZoom <= 1.02)
            
            Button(action: { resetZoom() }) {
                Text("\(Int((canvasZoom * 100).rounded()))%")
                    .font(.system(size: 10, weight: .bold, design: .rounded))
                    .foregroundColor(lociAccent)
                    .frame(minWidth: 34)
            }
            
            Button(action: { stepZoom(by: 0.35) }) {
                Image(systemName: "plus")
                    .font(.system(size: 11, weight: .bold))
                    .frame(width: 30, height: 30)
                    .foregroundColor(canvasZoom >= 2.55 ? .secondary.opacity(0.4) : .primary)
            }
            .disabled(canvasZoom >= 2.55)
        }
        .padding(.horizontal, 4)
        .background(Color.white.opacity(0.94))
        .clipShape(Capsule())
        .shadow(color: .black.opacity(0.10), radius: 4, y: 2)
    }
    
    private var floorSwitcherColumn: some View {
        let isManyFloors = activeBuilding.floors.count > 4
        let btnSize: CGFloat = isManyFloors ? 32 : 38
        
        return VStack(spacing: isManyFloors ? 4 : 6) {
            ForEach(activeBuilding.floors.reversed()) { floor in
                let isSelected = (floor.levelCode == selectedFloorCode)
                Button(action: {
                    withAnimation(.spring(response: 0.28, dampingFraction: 0.8)) {
                        selectedFloorCode = floor.levelCode
                        selectedRoom = floor.rooms.first
                        showTurnByTurnSteps = false
                        syncPortalForCurrentFloor()
                        resetZoom()
                    }
                }) {
                    Text(floor.levelCode)
                        .font(.system(size: isManyFloors ? 11 : 12.5, weight: .bold, design: .rounded))
                        .frame(width: btnSize, height: btnSize)
                        .background(isSelected ? lociAccent : Color.white.opacity(0.94))
                        .foregroundColor(isSelected ? .white : .primary)
                        .clipShape(Circle())
                        .shadow(color: isSelected ? lociAccent.opacity(0.32) : .clear, radius: 3, y: 1)
                }
                .buttonStyle(.plain)
            }
        }
        .padding(5)
        .background(Color.white.opacity(0.90))
        .clipShape(Capsule())
        .shadow(color: .black.opacity(0.10), radius: 6, y: 3)
        .padding(.trailing, 10)
        .padding(.bottom, 12)
    }
    
    // MARK: - 6. Slim Floor Room Quick-Jump Strip
    private var floorRoomStrip: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 6) {
                ForEach(currentFloor.rooms) { room in
                    let isSelected = (selectedRoom?.id == room.id)
                    Button(action: {
                        withAnimation(.spring(response: 0.28, dampingFraction: 0.8)) {
                            selectedRoom = room
                            showAnimatedPath = true
                        }
                    }) {
                        HStack(spacing: 5) {
                            Circle()
                                .fill(isSelected ? Color.white : room.kind.color)
                                .frame(width: 6.5, height: 6.5)
                            Text(room.roomNumber)
                                .font(.system(size: 11, weight: .heavy, design: .rounded))
                            Text(room.title)
                                .font(.system(size: 11, weight: .medium))
                                .lineLimit(1)
                        }
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .background(isSelected ? lociAccent : (blueprintDarkMode ? Color.white.opacity(0.12) : Color.white.opacity(0.94)))
                        .foregroundColor(isSelected ? .white : (blueprintDarkMode ? .white : .primary))
                        .clipShape(Capsule())
                        .overlay(
                            Capsule()
                                .stroke(room.kind.color.opacity(isSelected ? 0 : 0.35), lineWidth: 1)
                        )
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 14)
        }
    }
    
    // MARK: - 7. Clean Compact Bottom Room Inspector Card
    private func roomInspectorCard(for room: MTUFloorRoom) -> some View {
        let routeInfo = currentFloor.routeSummary(from: activePortal, to: room, building: activeBuilding)
        
        return VStack(alignment: .leading, spacing: 8) {
            HStack(alignment: .center, spacing: 8) {
                VStack(alignment: .leading, spacing: 2) {
                    Text("\(room.roomNumber) · \(room.title)")
                        .font(.subheadline.bold())
                        .foregroundColor(.primary)
                        .lineLimit(1)
                    Text("\(room.wingName) · \(room.officeHours)")
                        .font(.caption)
                        .foregroundColor(.secondary)
                        .lineLimit(1)
                }
                Spacer(minLength: 4)
                Text(room.roleBadge)
                    .font(.system(size: 10.5, weight: .bold))
                    .padding(.horizontal, 9)
                    .padding(.vertical, 4)
                    .background(room.kind.color)
                    .foregroundColor(.white)
                    .clipShape(Capsule())
            }
            
            // Expandable Turn-by-Turn Indoor Steps
            if showTurnByTurnSteps {
                VStack(alignment: .leading, spacing: 5) {
                    ForEach(Array(routeInfo.steps.enumerated()), id: \.offset) { idx, step in
                        HStack(alignment: .top, spacing: 6) {
                            Text("\(idx + 1)")
                                .font(.system(size: 9, weight: .bold, design: .rounded))
                                .frame(width: 16, height: 16)
                                .background(lociAccent)
                                .foregroundColor(.white)
                                .clipShape(Circle())
                            Text(step)
                                .font(.system(size: 11.5, weight: .medium))
                                .foregroundColor(.primary)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                    }
                }
                .padding(9)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(lociBackground.opacity(0.4))
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
            }
            
            // Directory Contacts on this floor (if any)
            if !floorContacts.isEmpty && showTurnByTurnSteps {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(floorContacts) { person in
                            Button(action: {
                                if let match = MTUCampusData.matchBuilding(for: person) {
                                    withAnimation(.spring(response: 0.3, dampingFraction: 0.8)) {
                                        if match.building.id != activeBuilding.id {
                                            overrideBuilding = match.building
                                        }
                                        if let fc = match.floorCode {
                                            selectedFloorCode = fc
                                            syncPortalForCurrentFloor()
                                        }
                                        if let matchedRoom = match.room {
                                            selectedRoom = matchedRoom
                                        }
                                        showAnimatedPath = true
                                    }
                                }
                            }) {
                                HStack(spacing: 4) {
                                    Image(systemName: "person.circle.fill")
                                        .foregroundColor(lociAccent)
                                        .font(.caption2)
                                    Text(person.name)
                                        .font(.system(size: 10.5, weight: .bold))
                                        .foregroundColor(.primary)
                                }
                                .padding(.horizontal, 8)
                                .padding(.vertical, 4)
                                .background(lociBackground.opacity(0.45))
                                .clipShape(Capsule())
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }
            
            // Action Row: Directions Steps + Phone + Email
            HStack(spacing: 8) {
                Button(action: {
                    withAnimation(.spring(response: 0.28, dampingFraction: 0.82)) {
                        showAnimatedPath = true
                        showTurnByTurnSteps.toggle()
                    }
                }) {
                    Label(
                        showTurnByTurnSteps ? "Hide Steps" : "Directions · \(routeInfo.distanceFeet) ft (~\(routeInfo.seconds)s)",
                        systemImage: "point.topleft.down.curvedto.point.bottomright.up"
                    )
                    .font(.caption.bold())
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
                    .background(lociAccent)
                    .foregroundColor(.white)
                    .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                }
                
                if let phoneURL = URL(string: "tel://\(room.phone)") {
                    Link(destination: phoneURL) {
                        Image(systemName: "phone.fill")
                            .font(.caption.bold())
                            .frame(width: 40, height: 36)
                            .background(lociAccent.opacity(0.14))
                            .foregroundColor(lociAccent)
                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                    }
                    .accessibilityLabel("Call \(room.phone)")
                }
                
                if let emailURL = URL(string: "mailto:\(room.email)") {
                    Link(destination: emailURL) {
                        Image(systemName: "envelope.fill")
                            .font(.caption.bold())
                            .frame(width: 40, height: 36)
                            .background(lociAccent.opacity(0.14))
                            .foregroundColor(lociAccent)
                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                    }
                    .accessibilityLabel("Email \(room.email)")
                }
            }
        }
        .padding(13)
        .background(Color.white)
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
        .shadow(color: .black.opacity(0.08), radius: 8, y: -2)
        .padding(.horizontal, 14)
        .padding(.bottom, 8)
    }
}

#Preview("Rekhi Hall Indoor Map") {
    MTUIndoorMapView(
        building: MTUCampusData.buildings[0],
        initialFloorCode: "3F"
    )
}
