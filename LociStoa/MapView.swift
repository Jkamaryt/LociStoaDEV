import SwiftUI
import MapKit

enum MTUMapVisualStyle: String, CaseIterable, Identifiable {
    case streetVector = "Streets"
    case hybridSatellite = "Satellite"
    case flyover3D = "3D View"
    
    var id: String { rawValue }
    
    var icon: String {
        switch self {
        case .streetVector: return "map.fill"
        case .hybridSatellite: return "globe.americas.fill"
        case .flyover3D: return "view.3d"
        }
    }
}

struct MTUCampusZonePreset: Identifiable {
    let id: String
    let title: String
    let center: CLLocationCoordinate2D
    let latSpan: Double
    let lonSpan: Double
}

struct MapView: View {
    @Environment(\.dismiss) private var dismiss
    @StateObject private var directoryVM = DirectoryViewModel()
    
    // Optional deep-link contact from DirectoryContactsView or class/building deep-link
    var focusedContact: Contact? = nil
    var initialBuildingId: String? = nil
    var nextClassQuickRoute: (code: String, location: String)? = nil
    var isEmbeddedInTab: Bool = false
    var theme: LociTheme = .purple
    var onClose: (() -> Void)? = nil
    
    @State private var searchText: String = ""
    @State private var selectedCategory: MTULocationCategory = .all
    @State private var selectedBuilding: MTUBuilding
    @State private var winterSkywalkMode: Bool = false
    @State private var showActiveWalkingRoute: Bool = false
    @State private var showReferenceLandmarks: Bool = false
    @State private var showBuildingDetails: Bool = false
    @State private var mapVisualStyle: MTUMapVisualStyle = .streetVector
    @State private var activeZoneId: String = "core"
    @State private var cameraDistance3D: Double = 620
    
    static let campusZones: [MTUCampusZonePreset] = [
        MTUCampusZonePreset(id: "core", title: "Core Mall", center: CLLocationCoordinate2D(latitude: 47.118739, longitude: -88.547142), latSpan: 0.0034, lonSpan: 0.0046),
        MTUCampusZonePreset(id: "eng", title: "North Eng Row", center: CLLocationCoordinate2D(latitude: 47.119450, longitude: -88.547100), latSpan: 0.0028, lonSpan: 0.0048),
        MTUCampusZonePreset(id: "west", title: "West Admin & MUB", center: CLLocationCoordinate2D(latitude: 47.119500, longitude: -88.550400), latSpan: 0.0032, lonSpan: 0.0045),
        MTUCampusZonePreset(id: "east", title: "East Arts & Dorms", center: CLLocationCoordinate2D(latitude: 47.117350, longitude: -88.542500), latSpan: 0.0038, lonSpan: 0.0054),
        MTUCampusZonePreset(id: "water", title: "GLRC Waterfront", center: CLLocationCoordinate2D(latitude: 47.120645, longitude: -88.546432), latSpan: 0.0028, lonSpan: 0.0044),
        MTUCampusZonePreset(id: "south", title: "South SDC & Forestry", center: CLLocationCoordinate2D(latitude: 47.113200, longitude: -88.547500), latSpan: 0.0068, lonSpan: 0.0085),
        MTUCampusZonePreset(id: "all", title: "Full Campus", center: CLLocationCoordinate2D(latitude: 47.116800, longitude: -88.547500), latSpan: 0.0125, lonSpan: 0.0165)
    ]
    
    // Indoor Floor Plan View State (rendered in-place to avoid nested sheet lockups)
    @State private var showingIndoorMap: Bool
    @State private var openedDirectlyToIndoor: Bool
    @State private var indoorTargetFloor: String?
    @State private var indoorTargetRoom: MTUFloorRoom?
    
    @State private var region: MKCoordinateRegion
    @State private var cameraPosition: MapCameraPosition
    
    init(
        focusedContact: Contact? = nil,
        initialBuildingId: String? = nil,
        nextClassQuickRoute: (code: String, location: String)? = nil,
        isEmbeddedInTab: Bool = false,
        theme: LociTheme = .purple,
        onClose: (() -> Void)? = nil
    ) {
        self.focusedContact = focusedContact
        self.initialBuildingId = initialBuildingId
        self.nextClassQuickRoute = nextClassQuickRoute
        self.isEmbeddedInTab = isEmbeddedInTab
        self.theme = theme
        self.onClose = onClose
        
        if let contact = focusedContact,
           let match = MTUCampusData.matchBuilding(for: contact) {
            let startRegion = MKCoordinateRegion(
                center: match.building.coordinate,
                span: MKCoordinateSpan(latitudeDelta: 0.0028, longitudeDelta: 0.0038)
            )
            _selectedBuilding = State(initialValue: match.building)
            _region = State(initialValue: startRegion)
            _cameraPosition = State(initialValue: .region(startRegion))
            _indoorTargetFloor = State(initialValue: match.floorCode)
            _indoorTargetRoom = State(initialValue: match.room)
            _showingIndoorMap = State(initialValue: true)
            _openedDirectlyToIndoor = State(initialValue: true)
        } else if let bId = initialBuildingId,
                  let matchedBld = MTUCampusData.buildings.first(where: {
                      $0.id == bId || ($0.id == "library" && bId == "lib") || ($0.id == "chemsci" && bId == "chem")
                  }) {
            let startRegion = MKCoordinateRegion(
                center: matchedBld.coordinate,
                span: MKCoordinateSpan(latitudeDelta: 0.0026, longitudeDelta: 0.0034)
            )
            _selectedBuilding = State(initialValue: matchedBld)
            _region = State(initialValue: startRegion)
            _cameraPosition = State(initialValue: .region(startRegion))
            _indoorTargetFloor = State(initialValue: matchedBld.floors.first?.levelCode ?? "1F")
            _indoorTargetRoom = State(initialValue: matchedBld.floors.first?.rooms.first)
            _showingIndoorMap = State(initialValue: false)
            _openedDirectlyToIndoor = State(initialValue: false)
        } else {
            let defaultBuilding = MTUCampusData.buildings[0]
            let startRegion = MKCoordinateRegion(
                center: MTUCampusData.campusCenter,
                span: MKCoordinateSpan(latitudeDelta: 0.0046, longitudeDelta: 0.0064)
            )
            _selectedBuilding = State(initialValue: defaultBuilding)
            _region = State(initialValue: startRegion)
            _cameraPosition = State(initialValue: .region(startRegion))
            _indoorTargetFloor = State(initialValue: defaultBuilding.floors.first?.levelCode ?? "1F")
            _indoorTargetRoom = State(initialValue: defaultBuilding.floors.first?.rooms.first)
            _showingIndoorMap = State(initialValue: false)
            _openedDirectlyToIndoor = State(initialValue: false)
        }
    }
    
    private var trimmedSearch: String {
        searchText.trimmingCharacters(in: .whitespacesAndNewlines)
    }
    
    private var filteredBuildings: [MTUBuilding] {
        let categoryFiltered = MTUCampusData.buildings.filter { building in
            (selectedCategory == .all) || (building.category == selectedCategory)
        }
        guard !trimmedSearch.isEmpty else { return categoryFiltered }
        let query = trimmedSearch
        
        var scored: [(building: MTUBuilding, score: Int, order: Int)] = []
        for (idx, building) in categoryFiltered.enumerated() {
            let prefixText = building.matchingOfficePrefixes.joined(separator: " ")
            var bestScore = LociKeywordSearch.score(
                query: query,
                primary: "\(building.name) \(building.shortName)",
                secondary: "#\(building.buildingNumber) \(building.buildingNumber) \(building.primaryHighlight) \(building.secondaryHighlight)",
                keywords: prefixText
            )
            
            for floor in building.floors {
                for room in floor.rooms {
                    let roomExtra = LociKeywordSearch.personExtraKeywords(name: room.title, email: room.email, fac: nil)
                    if let s = LociKeywordSearch.score(
                        query: query,
                        primary: "\(room.title) \(room.roomNumber)",
                        secondary: "\(building.name) \(building.shortName) \(room.subtitle) \(room.roleBadge) \(room.email) \(floor.levelCode)",
                        keywords: "\(prefixText) \(roomExtra)"
                    ) {
                        bestScore = max(bestScore ?? Int.min, s)
                    }
                }
            }
            
            for contact in directoryVM.contacts {
                let office = contact.office ?? ""
                guard building.matchingOfficePrefixes.contains(where: { office.localizedCaseInsensitiveContains($0) }) else {
                    continue
                }
                let extraKw = LociKeywordSearch.personExtraKeywords(name: contact.name, email: contact.email, fac: nil)
                if let s = LociKeywordSearch.score(
                    query: query,
                    primary: contact.name,
                    secondary: "\(contact.role) \(contact.department) \(office) \(contact.email) \(building.name) \(building.shortName)",
                    keywords: "\(prefixText) \(extraKw)"
                ) {
                    bestScore = max(bestScore ?? Int.min, s)
                }
            }
            
            if let s = bestScore {
                scored.append((building, s, idx))
            }
        }
        scored.sort { lhs, rhs in
            if lhs.score != rhs.score { return lhs.score > rhs.score }
            return lhs.order < rhs.order
        }
        return scored.map(\.building)
    }
    
    /// Direct office/room & contact search matches across all 25 buildings
    private var matchingOfficeResults: [(id: String, building: MTUBuilding, floorCode: String, room: MTUFloorRoom, label: String)] {
        let query = trimmedSearch
        guard !query.isEmpty else { return [] }
        var scoredResults: [(id: String, building: MTUBuilding, floorCode: String, room: MTUFloorRoom, label: String, score: Int, order: Int)] = []
        var seenIds = Set<String>()
        var order = 0
        
        for building in MTUCampusData.buildings {
            let prefixText = building.matchingOfficePrefixes.joined(separator: " ")
            for floor in building.floors {
                for room in floor.rooms {
                    let roomExtra = LociKeywordSearch.personExtraKeywords(name: room.title, email: room.email, fac: nil)
                    if let s = LociKeywordSearch.score(
                        query: query,
                        primary: "\(room.title) \(room.roomNumber)",
                        secondary: "\(building.name) \(building.shortName) \(room.subtitle) \(room.roleBadge) \(room.email) \(floor.levelCode)",
                        keywords: "\(prefixText) \(roomExtra)"
                    ) {
                        if seenIds.insert(room.id).inserted {
                            scoredResults.append((room.id, building, floor.levelCode, room, "\(room.title) · \(room.roomNumber)", s, order))
                            order += 1
                        }
                    }
                }
            }
        }
        
        // Also match directory contacts directly to their building/room
        for contact in directoryVM.contacts {
            let extraKw = LociKeywordSearch.personExtraKeywords(name: contact.name, email: contact.email, fac: nil)
            if let s = LociKeywordSearch.score(
                query: query,
                primary: contact.name,
                secondary: "\(contact.role) \(contact.department) \(contact.office ?? "") \(contact.email)",
                keywords: extraKw
            ) {
                if let match = MTUCampusData.matchBuilding(for: contact),
                   let room = match.room {
                    let key = "contact-\(contact.id)"
                    if seenIds.insert(key).inserted {
                        scoredResults.append((key, match.building, match.floorCode ?? "1F", room, "\(contact.name) · \(room.roomNumber)", s, order))
                        order += 1
                    }
                }
            }
        }
        
        scoredResults.sort { lhs, rhs in
            if lhs.score != rhs.score { return lhs.score > rhs.score }
            return lhs.order < rhs.order
        }
        return scoredResults.prefix(8).map { ($0.id, $0.building, $0.floorCode, $0.room, $0.label) }
    }
    
    private var shortCategoryLabel: (MTULocationCategory) -> String {
        { cat in
            switch cat {
            case .all: return "All"
            case .learningCenters: return "Learning"
            case .facultyOffices: return "Academic"
            case .studentSupport: return "Support"
            case .transitDining: return "Dining & Bus"
            }
        }
    }
    
    private var horizontalPad: CGFloat {
        isEmbeddedInTab ? 0 : 16
    }
    
    var body: some View {
        Group {
            if isEmbeddedInTab {
                campusMapStackContent
                    .sheet(isPresented: $showingIndoorMap) {
                        MTUIndoorMapView(
                            building: selectedBuilding,
                            initialFloorCode: indoorTargetFloor,
                            initialRoom: indoorTargetRoom,
                            directoryContacts: directoryVM.contacts,
                            onBackToCampusMap: {
                                showingIndoorMap = false
                            },
                            onClose: {
                                showingIndoorMap = false
                            }
                        )
                    }
            } else if showingIndoorMap {
                MTUIndoorMapView(
                    building: selectedBuilding,
                    initialFloorCode: indoorTargetFloor,
                    initialRoom: indoorTargetRoom,
                    directoryContacts: directoryVM.contacts,
                    onBackToCampusMap: {
                        withAnimation(.easeInOut(duration: 0.25)) {
                            openedDirectlyToIndoor = false
                            showingIndoorMap = false
                        }
                    },
                    onClose: {
                        if openedDirectlyToIndoor {
                            closeSheet()
                        } else {
                            withAnimation(.easeInOut(duration: 0.25)) {
                                showingIndoorMap = false
                            }
                        }
                    }
                )
                .transition(.opacity)
            } else {
                campusMapBody
                    .transition(.opacity)
            }
        }
        .onChange(of: initialBuildingId) { _, newId in
            if let bId = newId,
               let matched = MTUCampusData.buildings.first(where: {
                   $0.id == bId || ($0.id == "library" && bId == "lib") || ($0.id == "chemsci" && bId == "chem")
               }) {
                focusOnBuilding(matched, enableRoute: false)
            }
        }
        .task {
            if directoryVM.contacts.isEmpty {
                await directoryVM.fetchContacts()
            }
        }
    }
    
    private var campusMapBody: some View {
        NavigationStack {
            ZStack {
                theme.bg.ignoresSafeArea()
                campusMapStackContent
            }
            .navigationTitle("Campus Map")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Close") {
                        closeSheet()
                    }
                    .font(LociFont.sans(15, weight: .bold))
                    .foregroundColor(theme.ink)
                }
                ToolbarItem(placement: .primaryAction) {
                    Button(action: {
                        openIndoorFloorPlan(for: selectedBuilding)
                    }) {
                        Label("Indoor", systemImage: "building.2.fill")
                            .font(LociFont.sans(14, weight: .bold))
                            .foregroundColor(theme.accent)
                    }
                }
            }
        }
    }
    
    private var campusMapStackContent: some View {
        VStack(spacing: 8) {
            // 1. Compact Search Bar + Instant Direct-to-Office Results (only while typing)
            VStack(spacing: 6) {
                HStack(spacing: 9) {
                    LociIcon(kind: .search, size: 18, lineWidth: 2, color: theme.sub)
                    TextField("Search building, #, room, or person...", text: $searchText)
                        .font(LociFont.sans(14.5))
                        .foregroundColor(theme.ink)
                        .autocorrectionDisabled(true)
                        .onSubmit {
                            if let firstOffice = matchingOfficeResults.first {
                                openOfficeDirectly(firstOffice.building, floorCode: firstOffice.floorCode, room: firstOffice.room)
                            } else if let firstMatch = filteredBuildings.first {
                                focusOnBuilding(firstMatch)
                            }
                        }
                    if !searchText.isEmpty {
                        Button(action: { searchText = "" }) {
                            LociIcon(kind: .close, size: 15, lineWidth: 2.2, color: theme.sub)
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.horizontal, 12)
                .frame(height: 44)
                .background(Color.white)
                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .stroke(theme.line, lineWidth: 1.2)
                )
                
                if !trimmedSearch.isEmpty {
                    if !matchingOfficeResults.isEmpty {
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 7) {
                                ForEach(matchingOfficeResults, id: \.id) { match in
                                    Button(action: {
                                        openOfficeDirectly(match.building, floorCode: match.floorCode, room: match.room)
                                    }) {
                                        HStack(spacing: 6) {
                                            Circle()
                                                .fill(match.room.kind.color)
                                                .frame(width: 8, height: 8)
                                            Text(match.label)
                                                .font(LociFont.sans(12, weight: .bold))
                                                .foregroundColor(theme.ink)
                                            Text("· \(match.building.shortName)")
                                                .font(LociFont.sans(11.5, weight: .semibold))
                                                .foregroundColor(theme.accent)
                                        }
                                        .padding(.horizontal, 11)
                                        .padding(.vertical, 7)
                                        .background(Color.white)
                                        .clipShape(Capsule())
                                        .overlay(Capsule().stroke(theme.line, lineWidth: 1))
                                    }
                                    .buttonStyle(LociPressButtonStyle())
                                }
                            }
                        }
                    } else if filteredBuildings.isEmpty {
                        HStack(spacing: 6) {
                            Text("No buildings or rooms match \"\(trimmedSearch)\"")
                                .font(LociFont.sans(12, weight: .semibold))
                                .foregroundColor(theme.sub)
                            Spacer()
                            Button("Clear") { searchText = "" }
                                .font(LociFont.sans(12, weight: .bold))
                                .foregroundColor(theme.accent)
                        }
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .background(Color.white)
                        .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                    }
                }
            }
            .padding(.horizontal, horizontalPad)
            
            // 2. Single Compact Filter & Quick-Action Chip Bar (Categories + Skywalk + Real Next Class)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    // Winter Skywalk Toggle Pill
                    Button(action: {
                        withAnimation(.spring(response: 0.28, dampingFraction: 0.8)) {
                            winterSkywalkMode.toggle()
                        }
                    }) {
                        HStack(spacing: 5) {
                            Image(systemName: "snowflake")
                                .font(.system(size: 11, weight: .bold))
                            Text("Skywalks")
                                .font(LociFont.sans(12.5, weight: .bold))
                        }
                        .padding(.horizontal, 11)
                        .frame(height: 32)
                        .background(winterSkywalkMode ? Color.cyan.opacity(0.92) : Color.white)
                        .foregroundColor(winterSkywalkMode ? .white : theme.ink)
                        .clipShape(Capsule())
                        .overlay(Capsule().stroke(winterSkywalkMode ? Color.cyan : theme.line, lineWidth: 1.2))
                    }
                    .buttonStyle(.plain)
                    
                    // Real Next Class Quick-Route Chip (only shown when user has a scheduled class with a mapped location)
                    if let nextCls = nextClassQuickRoute,
                       let classMatch = MTUCampusData.matchLocation(nextCls.location) {
                        Button(action: {
                            if let room = classMatch.room {
                                openOfficeDirectly(classMatch.building, floorCode: classMatch.floorCode ?? "1F", room: room)
                            } else {
                                focusOnBuilding(classMatch.building)
                            }
                        }) {
                            HStack(spacing: 4) {
                                Image(systemName: "clock.fill")
                                    .font(.system(size: 10, weight: .bold))
                                Text("Next: \(nextCls.code)")
                                    .font(LociFont.sans(12, weight: .bold))
                            }
                            .padding(.horizontal, 11)
                            .frame(height: 32)
                            .background(theme.accent)
                            .foregroundColor(.white)
                            .clipShape(Capsule())
                        }
                        .buttonStyle(.plain)
                    }
                    
                    Divider()
                        .frame(height: 18)
                        .padding(.horizontal, 2)
                    
                    // Category Filter Pills
                    ForEach(MTULocationCategory.allCases) { category in
                        let isSelected = (selectedCategory == category)
                        Button(action: {
                            withAnimation(.spring(response: 0.28, dampingFraction: 0.78)) {
                                selectedCategory = category
                                let visible = MTUCampusData.buildings.filter {
                                    category == .all || $0.category == category
                                }
                                if let first = visible.first, !visible.contains(selectedBuilding) {
                                    focusOnBuilding(first, enableRoute: false)
                                }
                            }
                        }) {
                            HStack(spacing: 5) {
                                if category != .all {
                                    Circle()
                                        .fill(isSelected ? Color.white : category.tintColor)
                                        .frame(width: 7, height: 7)
                                }
                                Text(shortCategoryLabel(category))
                                    .font(LociFont.sans(12.5, weight: .semibold))
                                    .foregroundColor(isSelected ? .white : theme.ink)
                            }
                            .padding(.horizontal, 11)
                            .frame(height: 32)
                            .background(isSelected ? theme.ink : Color.white)
                            .clipShape(Capsule())
                            .overlay(Capsule().stroke(isSelected ? theme.ink : theme.line, lineWidth: 1.2))
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.horizontal, horizontalPad)
            }
            
            // 3. Hero Interactive Campus Map (Maximized Viewport, Clean Floating Controls)
            ZStack {
                Map(position: $cameraPosition) {
                    // A. Heated Skywalk Network Polylines
                    if winterSkywalkMode {
                        ForEach(MTUCampusData.skywalkSegments) { segment in
                            MapPolyline(coordinates: [segment.fromCoord, segment.toCoord])
                                .stroke(
                                    Color.cyan,
                                    style: StrokeStyle(lineWidth: 4.5, lineCap: .round, lineJoin: .round, dash: [6, 5])
                                )
                        }
                    }
                    
                    // B. Active Campus Walking Route Polyline
                    if showActiveWalkingRoute {
                        let routeCoords = MTUCampusData.campusRouteCoordinates(to: selectedBuilding, winterMode: winterSkywalkMode)
                        MapPolyline(coordinates: routeCoords)
                            .stroke(
                                theme.accent,
                                style: StrokeStyle(lineWidth: 4.5, lineCap: .round, lineJoin: .round, dash: [8, 5])
                            )
                    }
                    
                    // C. Optional Spatial Reference Landmarks & Shuttle Stops (OFF by default to prevent clutter)
                    if showReferenceLandmarks {
                        let compactLandmarks = region.span.latitudeDelta > 0.0055
                        ForEach(MTUCampusData.campusLandmarks) { landmark in
                            Annotation(landmark.name, coordinate: landmark.coordinate) {
                                HStack(spacing: 3) {
                                    Image(systemName: landmark.icon)
                                        .font(.system(size: 8.5, weight: .bold))
                                        .foregroundColor(.orange)
                                    if !compactLandmarks {
                                        Text(landmark.name)
                                            .font(.system(size: 8.5, weight: .bold, design: .rounded))
                                            .foregroundColor(Color.black.opacity(0.85))
                                            .lineLimit(1)
                                    }
                                }
                                .padding(.horizontal, compactLandmarks ? 5 : 7)
                                .padding(.vertical, 3)
                                .background(Color.white.opacity(0.94))
                                .clipShape(Capsule())
                                .overlay(Capsule().stroke(Color.orange.opacity(0.55), lineWidth: 1))
                            }
                            .annotationTitles(.hidden)
                        }
                        
                        ForEach(MTUCampusData.shuttleStops) { stop in
                            Annotation(stop.name, coordinate: stop.coordinate) {
                                HStack(spacing: 3) {
                                    Image(systemName: "bus.fill")
                                        .font(.system(size: 8, weight: .bold))
                                        .foregroundColor(.blue)
                                    Text("\(stop.etaMinutes)m")
                                        .font(.system(size: 8, weight: .heavy, design: .rounded))
                                        .foregroundColor(.blue)
                                }
                                .padding(.horizontal, 5)
                                .padding(.vertical, 2.5)
                                .background(Color.white.opacity(0.94))
                                .clipShape(Capsule())
                                .overlay(Capsule().stroke(Color.blue.opacity(0.45), lineWidth: 1))
                            }
                            .annotationTitles(.hidden)
                        }
                    }
                    
                    // D. Adaptive Building Pins (Compact # badges when zoomed out; full pill when zoomed in or selected)
                    let showNames = region.span.latitudeDelta < 0.0048 || !trimmedSearch.isEmpty
                    ForEach(filteredBuildings) { building in
                        Annotation(building.shortName, coordinate: building.coordinate) {
                            let isSelected = (selectedBuilding.id == building.id)
                            let catColor = building.category.tintColor
                            Button(action: {
                                focusOnBuilding(building)
                            }) {
                                VStack(spacing: 1) {
                                    HStack(spacing: 4) {
                                        Text("#\(building.buildingNumber)")
                                            .font(.system(size: 9.5, weight: .heavy, design: .rounded))
                                            .foregroundColor(isSelected ? .white : catColor)
                                        
                                        if showNames || isSelected {
                                            Text(building.shortName)
                                                .font(.system(size: 10.5, weight: .bold, design: .rounded))
                                                .foregroundColor(isSelected ? .white : theme.ink)
                                                .lineLimit(1)
                                        }
                                        
                                        if building.hasSkywalkAccess && winterSkywalkMode {
                                            Image(systemName: "snowflake")
                                                .font(.system(size: 9, weight: .bold))
                                                .foregroundColor(isSelected ? .white : .cyan)
                                        }
                                    }
                                    .padding(.horizontal, (showNames || isSelected) ? 8 : 6)
                                    .padding(.vertical, 4)
                                    .background(isSelected ? theme.accent : Color.white.opacity(0.96))
                                    .clipShape(Capsule())
                                    .overlay(
                                        Capsule()
                                            .stroke(isSelected ? Color.white : catColor.opacity(0.7), lineWidth: isSelected ? 1.8 : 1.1)
                                    )
                                    .shadow(color: .black.opacity(isSelected ? 0.28 : 0.16), radius: isSelected ? 5 : 2.5, y: 1.5)
                                    
                                    if isSelected {
                                        Image(systemName: "arrowtriangle.down.fill")
                                            .font(.system(size: 8))
                                            .foregroundColor(theme.accent)
                                            .offset(y: -2)
                                    }
                                }
                                .scaleEffect(isSelected ? 1.08 : 1.0)
                            }
                            .buttonStyle(.plain)
                        }
                        .annotationTitles(.hidden)
                    }
                }
                .mapStyle(currentMapKitStyle)
                .onMapCameraChange { context in
                    region = context.region
                }
                .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: 20, style: .continuous)
                        .stroke(winterSkywalkMode ? Color.cyan : theme.line, lineWidth: winterSkywalkMode ? 2 : 1)
                )
                
                // Minimal Floating Map Controls
                VStack {
                    HStack(spacing: 6) {
                        // Map Style Cycle Pill
                        Button(action: {
                            withAnimation(.easeInOut(duration: 0.22)) {
                                let allCases = MTUMapVisualStyle.allCases
                                let curIdx = allCases.firstIndex(of: mapVisualStyle) ?? 0
                                let nextStyle = allCases[(curIdx + 1) % allCases.count]
                                mapVisualStyle = nextStyle
                                applyCameraForVisualStyle(nextStyle)
                            }
                        }) {
                            HStack(spacing: 4) {
                                Image(systemName: mapVisualStyle.icon)
                                    .font(.system(size: 11, weight: .bold))
                                Text(mapVisualStyle.rawValue)
                                    .font(LociFont.sans(11.5, weight: .bold))
                            }
                            .padding(.horizontal, 10)
                            .padding(.vertical, 6)
                            .background(Color.white.opacity(0.95))
                            .foregroundColor(theme.ink)
                            .clipShape(Capsule())
                            .shadow(color: .black.opacity(0.12), radius: 3, y: 1)
                        }
                        .buttonStyle(.plain)
                        
                        // Campus Zones Dropdown Menu (replaces bulky zone strip!)
                        Menu {
                            ForEach(Self.campusZones) { zone in
                                Button(action: { jumpToZone(zone) }) {
                                    Label(
                                        zone.title,
                                        systemImage: activeZoneId == zone.id ? "checkmark.circle.fill" : "location.fill"
                                    )
                                }
                            }
                        } label: {
                            HStack(spacing: 4) {
                                Image(systemName: "scope")
                                    .font(.system(size: 11, weight: .bold))
                                Text(Self.campusZones.first(where: { $0.id == activeZoneId })?.title ?? "Zones")
                                    .font(LociFont.sans(11.5, weight: .bold))
                                    .lineLimit(1)
                                Image(systemName: "chevron.down")
                                    .font(.system(size: 9, weight: .bold))
                            }
                            .padding(.horizontal, 10)
                            .padding(.vertical, 6)
                            .background(Color.white.opacity(0.95))
                            .foregroundColor(theme.ink)
                            .clipShape(Capsule())
                            .shadow(color: .black.opacity(0.12), radius: 3, y: 1)
                        }
                        
                        Spacer()
                        
                        // Optional POIs & Shuttles Toggle
                        Button(action: {
                            withAnimation(.easeInOut(duration: 0.2)) {
                                showReferenceLandmarks.toggle()
                            }
                        }) {
                            HStack(spacing: 4) {
                                Image(systemName: showReferenceLandmarks ? "mappin.and.ellipse" : "mappin.slash")
                                    .font(.system(size: 11, weight: .bold))
                                Text("POIs")
                                    .font(LociFont.sans(11.5, weight: .bold))
                            }
                            .padding(.horizontal, 10)
                            .padding(.vertical, 6)
                            .background(showReferenceLandmarks ? theme.accent : Color.white.opacity(0.95))
                            .foregroundColor(showReferenceLandmarks ? .white : theme.ink)
                            .clipShape(Capsule())
                            .shadow(color: .black.opacity(0.12), radius: 3, y: 1)
                        }
                        .buttonStyle(.plain)
                    }
                    .padding(10)
                    
                    Spacer()
                    
                    // Bottom Floating Route Toggle + Zoom/Recenter Stack
                    HStack(alignment: .bottom) {
                        Button(action: {
                            withAnimation(.easeInOut(duration: 0.22)) {
                                showActiveWalkingRoute.toggle()
                            }
                        }) {
                            HStack(spacing: 5) {
                                Image(systemName: "figure.walk")
                                    .font(.system(size: 11, weight: .bold))
                                let mins = winterSkywalkMode ? selectedBuilding.walkMinutesIndoor : selectedBuilding.walkMinutesOutdoor
                                Text(showActiveWalkingRoute ? "Route · \(mins)m" : "Show Route")
                                    .font(LociFont.sans(11.5, weight: .bold))
                            }
                            .padding(.horizontal, 11)
                            .padding(.vertical, 7)
                            .background(showActiveWalkingRoute ? theme.accent : Color.white.opacity(0.95))
                            .foregroundColor(showActiveWalkingRoute ? .white : theme.ink)
                            .clipShape(Capsule())
                            .shadow(color: .black.opacity(0.14), radius: 3, y: 1)
                        }
                        .buttonStyle(.plain)
                        
                        Spacer()
                        
                        VStack(spacing: 0) {
                            Button(action: { zoomMap(factor: 0.65) }) {
                                Image(systemName: "plus")
                                    .font(.system(size: 13, weight: .bold))
                                    .frame(width: 36, height: 34)
                                    .foregroundColor(theme.ink)
                            }
                            Divider().frame(width: 22)
                            Button(action: { zoomMap(factor: 1.45) }) {
                                Image(systemName: "minus")
                                    .font(.system(size: 13, weight: .bold))
                                    .frame(width: 36, height: 34)
                                    .foregroundColor(theme.ink)
                            }
                            Divider().frame(width: 22)
                            Button(action: { recenterCampus() }) {
                                Image(systemName: "location.fill")
                                    .font(.system(size: 12, weight: .bold))
                                    .frame(width: 36, height: 34)
                                    .foregroundColor(theme.accent)
                            }
                        }
                        .background(Color.white.opacity(0.95))
                        .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                        .shadow(color: .black.opacity(0.14), radius: 4, y: 2)
                    }
                    .padding(10)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .frame(minHeight: 280)
            .padding(.horizontal, horizontalPad)
            
            // 4. Compact, Actionable Selected Building Card
            VStack(alignment: .leading, spacing: 8) {
                HStack(alignment: .center, spacing: 8) {
                    Text("#\(selectedBuilding.buildingNumber)")
                        .font(LociFont.sans(11.5, weight: .heavy))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(selectedBuilding.category.tintColor.opacity(0.15))
                        .foregroundColor(selectedBuilding.category.tintColor)
                        .clipShape(Capsule())
                    
                    VStack(alignment: .leading, spacing: 1) {
                        Text(selectedBuilding.name)
                            .font(LociFont.display(16.5, weight: .bold))
                            .foregroundColor(theme.ink)
                            .lineLimit(1)
                        Text(winterSkywalkMode ? "❄️ \(selectedBuilding.skywalkRouteSummary)" : selectedBuilding.primaryHighlight)
                            .font(LociFont.sans(12, weight: .medium))
                            .foregroundColor(winterSkywalkMode ? theme.accent : theme.sub)
                            .lineLimit(1)
                    }
                    
                    Spacer(minLength: 4)
                    
                    Button(action: {
                        withAnimation(.easeInOut(duration: 0.2)) {
                            showBuildingDetails.toggle()
                        }
                    }) {
                        Image(systemName: showBuildingDetails ? "chevron.down.circle.fill" : "info.circle")
                            .font(.system(size: 18, weight: .semibold))
                            .foregroundColor(theme.sub)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel("Building details")
                }
                
                if showBuildingDetails {
                    VStack(alignment: .leading, spacing: 5) {
                        Text(selectedBuilding.secondaryHighlight)
                            .font(LociFont.sans(12))
                            .foregroundColor(theme.sub)
                        Text(selectedBuilding.relativeCampusDescription)
                            .font(LociFont.sans(11.5, weight: .semibold))
                            .foregroundColor(theme.ink)
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 6) {
                                directionalNeighborChip(dir: "N ↑", label: selectedBuilding.northReference)
                                directionalNeighborChip(dir: "S ↓", label: selectedBuilding.southReference)
                                directionalNeighborChip(dir: "W ←", label: selectedBuilding.westReference)
                                directionalNeighborChip(dir: "E →", label: selectedBuilding.eastReference)
                            }
                        }
                    }
                    .padding(9)
                    .background(theme.tint.opacity(0.5))
                    .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                }
                
                // Action Row: Open Indoor Floor Plan + Walking GPS
                HStack(spacing: 8) {
                    let roomCount = selectedBuilding.floors.flatMap(\.rooms).count
                    Button(action: {
                        openIndoorFloorPlan(for: selectedBuilding)
                    }) {
                        HStack(spacing: 6) {
                            Image(systemName: "building.2.crop.circle.fill")
                                .font(.system(size: 14, weight: .bold))
                            Text("Indoor Floor Plan (\(selectedBuilding.floors.count)F · \(roomCount) Rms)")
                                .font(LociFont.sans(13, weight: .bold))
                                .lineLimit(1)
                        }
                        .frame(maxWidth: .infinity)
                        .frame(height: 44)
                        .background(theme.accent)
                        .foregroundColor(.white)
                        .clipShape(Capsule())
                    }
                    .buttonStyle(LociPressButtonStyle())
                    
                    Button(action: {
                        openWalkingDirections(to: selectedBuilding)
                    }) {
                        HStack(spacing: 4) {
                            Image(systemName: "paperplane.fill")
                                .font(.system(size: 12, weight: .bold))
                            Text("\(winterSkywalkMode ? selectedBuilding.walkMinutesIndoor : selectedBuilding.walkMinutesOutdoor)m GPS")
                                .font(LociFont.sans(12.5, weight: .bold))
                        }
                        .padding(.horizontal, 14)
                        .frame(height: 44)
                        .background(theme.tint)
                        .foregroundColor(theme.ink)
                        .clipShape(Capsule())
                    }
                    .buttonStyle(LociPressButtonStyle())
                }
            }
            .padding(13)
            .background(Color.white)
            .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 20, style: .continuous)
                    .stroke(theme.line, lineWidth: 1)
            )
            .padding(.horizontal, horizontalPad)
            .padding(.bottom, isEmbeddedInTab ? 6 : 8)
        }
    }
    
    // MARK: - Map Helpers
    private var currentMapKitStyle: MapStyle {
        switch mapVisualStyle {
        case .streetVector:
            return .standard(elevation: .realistic)
        case .hybridSatellite, .flyover3D:
            return .hybrid(elevation: .realistic)
        }
    }
    
    private func applyCameraForVisualStyle(_ style: MTUMapVisualStyle) {
        if style == .flyover3D {
            cameraDistance3D = max(280, min(1600, region.span.latitudeDelta * 135000))
            cameraPosition = .camera(
                MapCamera(
                    centerCoordinate: region.center,
                    distance: cameraDistance3D,
                    heading: 12,
                    pitch: 52
                )
            )
        } else {
            cameraPosition = .region(region)
        }
    }
    
    private func jumpToZone(_ zone: MTUCampusZonePreset) {
        withAnimation(.spring(response: 0.4, dampingFraction: 0.82)) {
            activeZoneId = zone.id
            let newReg = MKCoordinateRegion(
                center: zone.center,
                span: MKCoordinateSpan(latitudeDelta: zone.latSpan, longitudeDelta: zone.lonSpan)
            )
            region = newReg
            if mapVisualStyle == .flyover3D {
                cameraDistance3D = max(360, zone.latSpan * 115000)
                cameraPosition = .camera(
                    MapCamera(
                        centerCoordinate: zone.center,
                        distance: cameraDistance3D,
                        heading: 12,
                        pitch: 50
                    )
                )
            } else {
                cameraPosition = .region(newReg)
            }
        }
    }
    
    private func recenterCampus() {
        if let core = Self.campusZones.first {
            jumpToZone(core)
        }
    }
    
    private func openIndoorFloorPlan(for building: MTUBuilding) {
        indoorTargetFloor = building.floors.first?.levelCode ?? "1F"
        indoorTargetRoom = building.floors.first?.rooms.first
        openedDirectlyToIndoor = false
        withAnimation(.easeInOut(duration: 0.25)) {
            showingIndoorMap = true
        }
    }
    
    private func directionalNeighborChip(dir: String, label: String) -> some View {
        HStack(spacing: 4) {
            Text(dir)
                .font(LociFont.sans(10.5, weight: .bold))
                .foregroundColor(theme.accent)
            Text(label)
                .font(LociFont.sans(11, weight: .semibold))
                .foregroundColor(theme.ink)
                .lineLimit(1)
        }
        .padding(.horizontal, 8)
        .padding(.vertical, 4)
        .background(Color.white)
        .clipShape(Capsule())
        .overlay(Capsule().stroke(theme.line, lineWidth: 1))
    }
    
    private func closeSheet() {
        if let onClose {
            onClose()
        } else {
            dismiss()
        }
    }
    
    private func openOfficeDirectly(_ building: MTUBuilding, floorCode: String, room: MTUFloorRoom) {
        selectedBuilding = building
        indoorTargetFloor = floorCode
        indoorTargetRoom = room
        openedDirectlyToIndoor = false
        withAnimation(.easeInOut(duration: 0.25)) {
            showingIndoorMap = true
        }
    }
    
    private func focusOnBuilding(_ building: MTUBuilding, enableRoute: Bool = true) {
        withAnimation(.spring(response: 0.38, dampingFraction: 0.82)) {
            selectedBuilding = building
            if enableRoute { showActiveWalkingRoute = true }
            let newRegion = MKCoordinateRegion(
                center: building.coordinate,
                span: MKCoordinateSpan(latitudeDelta: 0.0024, longitudeDelta: 0.0032)
            )
            region = newRegion
            if mapVisualStyle == .flyover3D {
                cameraDistance3D = 400
                cameraPosition = .camera(
                    MapCamera(
                        centerCoordinate: building.coordinate,
                        distance: cameraDistance3D,
                        heading: 12,
                        pitch: 52
                    )
                )
            } else {
                cameraPosition = .region(newRegion)
            }
        }
    }
    
    private func zoomMap(factor: Double) {
        withAnimation(.easeInOut(duration: 0.22)) {
            if mapVisualStyle == .flyover3D {
                cameraDistance3D = max(180, min(2800, cameraDistance3D * factor))
                cameraPosition = .camera(
                    MapCamera(
                        centerCoordinate: region.center,
                        distance: cameraDistance3D,
                        heading: 12,
                        pitch: 52
                    )
                )
            } else {
                let newLat = max(0.0008, min(0.025, region.span.latitudeDelta * factor))
                let newLon = max(0.0008, min(0.025, region.span.longitudeDelta * factor))
                let newRegion = MKCoordinateRegion(
                    center: region.center,
                    span: MKCoordinateSpan(latitudeDelta: newLat, longitudeDelta: newLon)
                )
                region = newRegion
                cameraPosition = .region(newRegion)
            }
        }
    }
    
    private func openWalkingDirections(to building: MTUBuilding) {
        let urlString = "http://maps.apple.com/?daddr=\(building.latitude),\(building.longitude)&dirflg=w"
        if let url = URL(string: urlString) {
            #if os(iOS)
            UIApplication.shared.open(url)
            #elseif os(macOS)
            NSWorkspace.shared.open(url)
            #endif
        }
    }
}

// MARK: - Xcode Previews
#Preview("1. MTU Campus Explorer") {
    MapView()
}

#Preview("2. Rekhi Hall Indoor Office Map") {
    MTUIndoorMapView(
        building: MTUCampusData.buildings[0],
        initialFloorCode: "3F"
    )
}
