import SwiftUI
import Combine

// MARK: - Original LociStoa Dashboard Sheet Enum
enum DashboardSheet: String, Identifiable {
    case map, links, schedule, contacts, planner, careerFair, chatbot, nomenclature
    var id: String { self.rawValue }
}

// MARK: - Navigation & Sheet Enums
enum GavinTab: String, CaseIterable, Identifiable {
    case home = "home"
    case people = "people"
    case map = "map"
    case planner = "planner"
    case more = "more"
    
    var id: String { rawValue }
    
    var label: String {
        switch self {
        case .home: return "Home"
        case .people: return "People"
        case .map: return "Map"
        case .planner: return "Planner"
        case .more: return "More"
        }
    }
    
    var iconKind: LociIconKind {
        switch self {
        case .home: return .home
        case .people: return .people
        case .map: return .map
        case .planner: return .planner
        case .more: return .more
        }
    }
}

enum GavinPeopleSubView: String, CaseIterable, Identifiable {
    case dir = "dir"
    case help = "help"
    case centers = "centers"
    case depts = "depts"
    case orgs = "orgs"
    
    var id: String { rawValue }
    
    var label: String {
        switch self {
        case .dir: return "Directory"
        case .help: return "Get help"
        case .centers: return "Learning Centers"
        case .depts: return "Departments"
        case .orgs: return "Student orgs"
        }
    }
}

enum GavinPlanMode: String, CaseIterable, Identifiable {
    case tasks = "tasks"
    case times = "times"
    
    var id: String { rawValue }
    
    var label: String {
        switch self {
        case .tasks: return "Tasks"
        case .times: return "My classes"
        }
    }
}

enum GavinMapViewMode: String, CaseIterable, Identifiable {
    case interactive = "interactive"
    case diagram = "diagram"
    
    var id: String { rawValue }
    
    var label: String {
        switch self {
        case .interactive: return "Live Interactive Map"
        case .diagram: return "Campus Diagram"
        }
    }
}

enum GavinActiveSheet: String, Identifiable {
    case emergency = "emergency"
    case contact = "contact"
    case add = "add"
    case classSheet = "class"
    case search = "search"
    
    var id: String { rawValue }
}

// MARK: - Universal Keyword Search Engine (Multi-token, Nicknames, Acronyms & Relevance Ranking)
enum LociKeywordSearch {
    struct IndexedItem: Hashable {
        let primaryNorm: String
        let allNorm: String
        let primaryTokens: [String]
        let allTokens: [String]
    }
    
    private static let synonymGroups: [[String]] = [
        ["jeff", "jeffrey", "jeffery"],
        ["bill", "billy", "will", "willy", "william"],
        ["bob", "bobby", "rob", "robbie", "robert"],
        ["mike", "mikey", "michael"],
        ["chris", "kit", "christopher", "christina", "christine"],
        ["dan", "danny", "daniel"],
        ["dave", "davy", "david"],
        ["jim", "jimmy", "jamie", "james"],
        ["joe", "joey", "joseph"],
        ["jon", "john", "johnny", "jonathan"],
        ["matt", "matthew"],
        ["nick", "nicky", "nicholas"],
        ["pat", "patty", "patrick", "patricia"],
        ["rich", "rick", "ricky", "dick", "richard"],
        ["ron", "ronny", "ronald"],
        ["sam", "sammy", "samuel", "samantha"],
        ["steve", "steven", "stephen"],
        ["tim", "timmy", "timothy"],
        ["tom", "tommy", "thomas"],
        ["tony", "anthony"],
        ["alex", "alexander", "alexandra"],
        ["ben", "benny", "benjamin"],
        ["charlie", "chuck", "charles"],
        ["ed", "eddie", "edward"],
        ["greg", "gregory"],
        ["jen", "jenny", "jennifer"],
        ["josh", "joshua"],
        ["kate", "katie", "kathy", "katherine", "kathryn", "kathleen"],
        ["liz", "beth", "lizzy", "elizabeth"],
        ["andy", "drew", "andrew"],
        ["ken", "kenny", "kenneth"],
        ["larry", "lawrence"],
        ["ted", "teddy", "theodore"],
        ["bernie", "bernard"],
        ["jerry", "gerald", "jerome"],
        ["al", "alan", "allen", "albert"],
        ["doug", "douglas"],
        ["phil", "phillip", "philip"],
        ["ray", "raymond"],
        ["fred", "frederick"],
        ["max", "maxwell"],
        ["zach", "zack", "zachary"],
        ["nate", "nathan", "nathaniel"],
        ["gabe", "gabriel"],
        ["brad", "bradley"],
        ["bryan", "brian"],
        ["steph", "stephanie"],
        ["becky", "rebecca"],
        ["maggie", "meg", "margaret"],
        ["sue", "susan", "suzanne"],
        ["debbie", "deb", "deborah", "debra"],
        ["cindy", "cynthia"],
        ["vicky", "victoria"],
        ["mandy", "amanda"],
        ["prof", "professor", "faculty", "instructor"],
        ["dr", "doctor", "professor"],
        ["bldg", "building", "hall"],
        ["rm", "room", "office"],
        ["tutor", "tutoring", "coaching", "learning"],
        ["dept", "department"],
        ["club", "org", "organization", "society"],
        ["dorm", "housing", "residence"],
        ["math", "mathematics", "ma"],
        ["chem", "chemistry", "ch"],
        ["phys", "physics", "ph"],
        ["bio", "biology", "biological", "bl"],
        ["psych", "psychology", "psy"],
        ["econ", "economics", "ec"],
        ["acct", "accounting", "acc"],
        ["bus", "business", "cob"],
        ["eng", "engineering"],
        ["comp", "computing", "computer"]
    ]
    
    private static let synonymMap: [String: [String]] = {
        var map: [String: [String]] = [:]
        for group in synonymGroups {
            for word in group {
                var existing = map[word] ?? []
                for sibling in group where sibling != word && !existing.contains(sibling) {
                    existing.append(sibling)
                }
                map[word] = existing
            }
        }
        return map
    }()
    
    private static let campusAliasRules: [(needle: String, keywords: String)] = [
        ("management information systems", "mis business analytics cob"),
        ("computer science", "cs cclc computing"),
        ("electrical and computer engineering", "ece ee cpe"),
        ("electrical & computer engineering", "ece ee cpe"),
        ("mechanical & aerospace engineering", "meem me mae"),
        ("mechanical engineering", "meem me mae"),
        ("r. l. smith", "meem rl smith"),
        ("r l smith", "meem rl smith"),
        ("chemical engineering", "cheme cm chem"),
        ("chemsci", "chem sci chemical sciences ch cm"),
        ("chemical sciences", "chemsci chem ch cm"),
        ("biomedical engineering", "bme hstem"),
        ("civil, environmental", "cege cee ce"),
        ("civil & environmental", "cege cee ce"),
        ("materials science", "mse mm"),
        ("minerals & materials", "mm mse"),
        ("minerals and materials", "mm mse"),
        ("m&m", "mm minerals materials"),
        ("academic office building", "aob business"),
        ("memorial union building", "mub union bookstore dining"),
        ("administration building", "admin"),
        ("student development complex", "sdc athletics gym pool arena"),
        ("wadsworth", "wads dorm housing dining"),
        ("great lakes research center", "glrc"),
        ("electrical energy resources center", "eerc"),
        ("van pelt", "library vpol"),
        ("rekhi", "rekhi cs computing"),
        ("h-stem", "hstem bme kip"),
        ("hstem", "h-stem bme kip"),
        ("college of business", "cob bus business"),
        ("college of computing", "coc computing"),
        ("college of engineering", "coe eng engineering"),
        ("college of sciences", "csa"),
        ("college of forest", "cfres forestry noblet"),
        ("applied computing", "ac cns sat eet computing"),
        ("engineering fundamentals", "ef eng dillman"),
        ("humanities", "hu walker"),
        ("mathematical sciences", "ma math fisher"),
        ("mathematics", "ma math"),
        ("physics", "ph fisher"),
        ("chemistry", "ch chem"),
        ("biological sciences", "bl bio biology dow"),
        ("psychology", "psy psych"),
        ("accounting", "acc business"),
        ("economics", "ec econ"),
        ("finance", "fin business"),
        ("marketing", "mkt business"),
        ("kinesiology", "kip hstem"),
        ("visual and performing arts", "vpa art music theatre rozsa walker"),
        ("visual & performing arts", "vpa art music theatre rozsa walker"),
        ("social sciences", "ss aob"),
        ("geological", "ge geo dow"),
        ("manufacturing", "met"),
        ("douglass houghton", "dhh dorm housing"),
        ("mcnair", "dorm housing"),
        ("registrar", "transcript registration enrollment graduation"),
        ("financial aid", "finaid tuition scholarship fafsa bill"),
        ("career services", "resume interview internship coop job"),
        ("counseling", "mental health therapy wellbeing wellness"),
        ("public safety", "police security parking emergency"),
        ("information technology", "it helpdesk wifi huskycard password")
    ]
    
    static func normalize(_ text: String) -> String {
        text.folding(options: [.diacriticInsensitive, .caseInsensitive], locale: .current)
            .lowercased()
    }
    
    static func derivedCampusKeywords(for normalizedText: String) -> String {
        guard !normalizedText.isEmpty else { return "" }
        var extras: [String] = []
        for rule in campusAliasRules where normalizedText.contains(rule.needle) {
            extras.append(rule.keywords)
        }
        return extras.joined(separator: " ")
    }
    
    static func personExtraKeywords(name: String, email: String, fac: Bool?) -> String {
        var parts: [String] = []
        if let fac {
            parts.append(fac ? "faculty professor prof instructor dr" : "staff")
        }
        let localRaw = email.split(separator: "@").first.map(String.init) ?? ""
        let local = normalize(localRaw).filter { $0.isLetter || $0.isNumber }
        if !local.isEmpty {
            parts.append(local)
        }
        // Infer middle initial from MTU username pattern (<firstInitial><middleInitial><lastNamePrefix>)
        let ignoredWords: Set<String> = ["dr", "ltc", "mr", "ms", "mrs", "prof", "ii", "iii", "iv", "jr", "sr", "phd", "md", "llc", "ncc", "pe"]
        let nameWords = tokenize(name, includeCollapsed: false).filter { !ignoredWords.contains($0) && $0.count > 1 }
        if nameWords.count >= 2,
           let first = nameWords.first,
           let last = nameWords.last,
           local.count >= 4,
           let firstInitial = first.first,
           local.first == firstInitial {
            let secondIdx = local.index(after: local.startIndex)
            let midChar = local[secondIdx]
            let rest = String(local[local.index(after: secondIdx)...])
            if midChar.isLetter, rest.count >= 2, (last.hasPrefix(rest) || rest.hasPrefix(last)) {
                parts.append(String(midChar))
            }
        }
        return parts.joined(separator: " ")
    }
    
    static func tokenize(_ text: String, includeCollapsed: Bool) -> [String] {
        let norm = normalize(text)
        guard !norm.isEmpty else { return [] }
        var tokens: [String] = []
        var seen = Set<String>()
        
        func appendUnique(_ tok: String) {
            guard !tok.isEmpty, seen.insert(tok).inserted else { return }
            tokens.append(tok)
        }
        
        for rawChunk in norm.split(whereSeparator: \.isWhitespace) {
            var chunk = String(rawChunk)
            if chunk.hasSuffix("'s") || chunk.hasSuffix("’s") {
                chunk = String(chunk.dropLast(2))
            }
            let collapsed = chunk.filter { $0.isLetter || $0.isNumber }
            
            var current = ""
            var pieceCount = 0
            for ch in chunk {
                if ch.isLetter || ch.isNumber {
                    current.append(ch)
                } else if ch == "'" || ch == "’" {
                    continue
                } else {
                    if !current.isEmpty {
                        appendUnique(current)
                        pieceCount += 1
                        current = ""
                    }
                }
            }
            if !current.isEmpty {
                appendUnique(current)
                pieceCount += 1
            }
            
            if includeCollapsed && pieceCount > 1 && !collapsed.isEmpty {
                appendUnique(collapsed)
            }
        }
        return tokens
    }
    
    static func tokenizeQuery(_ query: String) -> [String] {
        let norm = normalize(query)
        guard !norm.isEmpty else { return [] }
        var tokens: [String] = []
        var seen = Set<String>()
        
        func appendUnique(_ tok: String) {
            guard !tok.isEmpty, seen.insert(tok).inserted else { return }
            tokens.append(tok)
        }
        
        for rawChunk in norm.split(whereSeparator: \.isWhitespace) {
            var chunk = String(rawChunk)
            if chunk.hasSuffix("'s") || chunk.hasSuffix("’s") {
                chunk = String(chunk.dropLast(2))
            }
            // Collapse compact ampersand acronyms like "m&m" -> "mm"
            if chunk.contains("&") {
                let noAmp = chunk.replacingOccurrences(of: "&", with: "")
                let alphaNum = noAmp.filter { $0.isLetter || $0.isNumber }
                if !alphaNum.isEmpty {
                    appendUnique(alphaNum)
                    continue
                }
            }
            var current = ""
            for ch in chunk {
                if ch.isLetter || ch.isNumber {
                    current.append(ch)
                } else if ch == "'" || ch == "’" {
                    continue
                } else {
                    if !current.isEmpty {
                        appendUnique(current)
                        current = ""
                    }
                }
            }
            if !current.isEmpty {
                appendUnique(current)
            }
        }
        return tokens
    }
    
    static func buildIndex(primary: String, secondary: String = "", keywords: String = "") -> IndexedItem {
        let primaryNorm = normalize(primary)
        let baseAllNorm = normalize("\(primary) \(secondary) \(keywords)")
        let campusKw = derivedCampusKeywords(for: baseAllNorm)
        let allNorm = campusKw.isEmpty ? baseAllNorm : "\(baseAllNorm) \(campusKw)"
        let primaryTokens = tokenize(primaryNorm, includeCollapsed: true)
        let allTokens = tokenize(allNorm, includeCollapsed: true)
        return IndexedItem(
            primaryNorm: primaryNorm,
            allNorm: allNorm,
            primaryTokens: primaryTokens,
            allTokens: allTokens
        )
    }
    
    private static func bestTokenScore(_ token: String, in index: IndexedItem, allowSingleLetterSubstring: Bool) -> Int? {
        var best: Int? = nil
        
        func consider(_ val: Int) {
            if let cur = best {
                if val > cur { best = val }
            } else {
                best = val
            }
        }
        
        for w in index.primaryTokens {
            if w == token {
                consider(120)
                break
            } else if w.hasPrefix(token) {
                consider(token.count == 1 ? 65 : 95)
            } else if token.count >= 2 && w.contains(token) {
                consider(55)
            }
        }
        
        if best == nil || best! < 95 {
            for w in index.allTokens {
                if w == token {
                    consider(70)
                    break
                } else if w.hasPrefix(token) {
                    consider(token.count == 1 ? 35 : 50)
                } else if (token.count >= 2 || allowSingleLetterSubstring) && w.contains(token) {
                    consider(token.count == 1 ? 15 : 28)
                }
            }
        }
        
        if best == nil || best! < 85, let synonyms = synonymMap[token] {
            for alt in synonyms {
                for w in index.primaryTokens {
                    if w == alt {
                        consider(90)
                    } else if alt.count >= 4 && w.hasPrefix(alt) {
                        consider(75)
                    }
                }
                for w in index.allTokens {
                    if w == alt {
                        consider(50)
                    } else if alt.count >= 4 && w.hasPrefix(alt) {
                        consider(35)
                    }
                }
            }
        }
        
        return best
    }
    
    private static func splitAlphaDigit(_ token: String) -> (String, String)? {
        guard token.count >= 4 else { return nil }
        var idx = token.startIndex
        while idx < token.endIndex && token[idx].isLetter {
            idx = token.index(after: idx)
        }
        let letters = String(token[..<idx])
        let rest = String(token[idx...])
        guard letters.count >= 2, rest.count >= 2, rest.allSatisfy(\.isNumber) else {
            return nil
        }
        return (letters, rest)
    }
    
    static func score(query: String, index: IndexedItem) -> Int? {
        let qTokens = tokenizeQuery(query)
        guard !qTokens.isEmpty else { return 0 }
        let allowSingleSub = qTokens.count >= 3
        
        var total = 0
        for qTok in qTokens {
            if let s = bestTokenScore(qTok, in: index, allowSingleLetterSubstring: allowSingleSub) {
                total += s
            } else if let (alpha, digits) = splitAlphaDigit(qTok),
                      let s1 = bestTokenScore(alpha, in: index, allowSingleLetterSubstring: false),
                      let s2 = bestTokenScore(digits, in: index, allowSingleLetterSubstring: false) {
                total += (s1 + s2) / 2
            } else {
                return nil
            }
        }
        
        let qNorm = normalize(query).trimmingCharacters(in: .whitespacesAndNewlines)
        if !qNorm.isEmpty {
            if index.primaryNorm == qNorm {
                total += 300
            } else if index.primaryNorm.hasPrefix(qNorm) {
                total += 150
            } else if index.primaryNorm.contains(qNorm) {
                total += 80
            } else if index.allNorm.contains(qNorm) {
                total += 30
            }
        }
        return total
    }
    
    static func score(query: String, primary: String, secondary: String = "", keywords: String = "") -> Int? {
        let qTokens = tokenizeQuery(query)
        guard !qTokens.isEmpty else { return 0 }
        return score(query: query, index: buildIndex(primary: primary, secondary: secondary, keywords: keywords))
    }
    
    static func matches(query: String, primary: String, secondary: String = "", keywords: String = "") -> Bool {
        score(query: query, primary: primary, secondary: secondary, keywords: keywords) != nil
    }
    
    static func filterAndRank<T>(_ items: [T], query: String, index: (T) -> IndexedItem) -> [T] {
        let qTokens = tokenizeQuery(query)
        guard !qTokens.isEmpty else { return items }
        var scored: [(item: T, score: Int, order: Int)] = []
        scored.reserveCapacity(items.count)
        for (idx, item) in items.enumerated() {
            if let s = score(query: query, index: index(item)) {
                scored.append((item, s, idx))
            }
        }
        scored.sort { lhs, rhs in
            if lhs.score != rhs.score { return lhs.score > rhs.score }
            return lhs.order < rhs.order
        }
        return scored.map(\.item)
    }
}

// MARK: - Data Models (Matching Main.dc.html + Original LociStoa Models)
struct GavinPerson: Identifiable, Hashable {
    let id: Int
    let name: String
    let role: String
    let dept: String
    let office: String
    let email: String
    let phone: String
    let level: Int
    let fac: Bool
    let initials: String
    let hay: String
    let searchIndex: LociKeywordSearch.IndexedItem
}

struct GavinDepartment: Identifiable, Hashable {
    var id: String { name }
    let name: String
    let n: Int
    let hay: String
    let searchIndex: LociKeywordSearch.IndexedItem
    
    var countText: String {
        "\(n) \(n == 1 ? "person" : "people")"
    }
}

struct GavinOffice: Identifiable, Codable, Hashable {
    let id: String
    let name: String
    let category: String
    let goHereFor: String
    let keywords: [String]?
    let location: String?
    let hours: String?
    let phone: String?
    let email: String?
    let website: String?
    let note: String?
    let departments: [String]?
    
    var hay: String {
        let kw = (keywords ?? []).joined(separator: " ")
        let depts = (departments ?? []).joined(separator: " ")
        return "\(name) \(goHereFor) \(kw) \(category) \(location ?? "") \(email ?? "") \(note ?? "") \(depts)".lowercased()
    }
    
    var searchIndex: LociKeywordSearch.IndexedItem {
        let kw = (keywords ?? []).joined(separator: " ")
        let depts = (departments ?? []).joined(separator: " ")
        return LociKeywordSearch.buildIndex(
            primary: name,
            secondary: "\(goHereFor) \(category) \(location ?? "") \(email ?? "") \(note ?? "") \(depts)",
            keywords: kw
        )
    }
}

struct GavinOrg: Identifiable, Hashable {
    let i: Int
    var id: Int { i }
    let cat: String
    let name: String
    let short: String
    let desc: String
    let email: String
    let site: String
    let hay: String
    let searchIndex: LociKeywordSearch.IndexedItem
}

struct GavinSubject: Identifiable, Hashable {
    var id: String { code }
    let code: String
    let name: String
    
    var searchIndex: LociKeywordSearch.IndexedItem {
        LociKeywordSearch.buildIndex(primary: "\(code) \(name)")
    }
}

struct GavinClassItem: Identifiable, Codable, Hashable {
    let id: Int
    let subj: String
    let num: String
    let days: String
    let start: String
    let end: String
    let loc: String
}

struct GavinTaskItem: Identifiable, Codable, Hashable {
    let id: Int
    let type: String
    let course: String
    var description: String = ""
    var dueDate: Date? = nil
    let due: String
    var done: Bool
    var toDoItemId: UUID? = nil
}

struct GavinMapBuilding: Identifiable, Hashable {
    let id: String
    let short: String
    let name: String
    let layer: String
    let x: CGFloat
    let y: CGFloat
    let w: CGFloat
    let h: CGFloat
    let inside: String
    
    var left: CGFloat { x - w / 2.0 }
    var top: CGFloat { y - h / 2.0 }
    
    var bgColor: Color {
        Self.layerColor(for: layer)
    }
    
    static func layerColor(for layer: String) -> Color {
        switch layer {
        case "Academic": return Color(hex: 0x1F4E79)
        case "Services": return Color(hex: 0x9C2F5B)
        case "Housing":  return Color(hex: 0x8A5A00)
        case "Athletics": return Color(hex: 0x2E6B3F)
        default:         return Color(hex: 0x8C939B)
        }
    }
}

struct GavinEmergencyNumber: Identifiable {
    let id: Int
    let number: String
    let chip: String
    let label: String
    let primary: Bool
}

struct GavinLingoItem: Identifiable {
    var id: String { term }
    let term: String
    let meaning: String
    let buildingId: String
    var details: String = ""
    
    var searchIndex: LociKeywordSearch.IndexedItem {
        LociKeywordSearch.buildIndex(primary: "\(term) \(meaning)", secondary: details, keywords: buildingId)
    }
}

struct GavinToolShortcut: Identifiable {
    var id: String { label }
    let label: String
    let sub: String
    let icon: LociIconKind
    let kw: String
    let action: () -> Void
    
    var searchIndex: LociKeywordSearch.IndexedItem {
        LociKeywordSearch.buildIndex(primary: label, secondary: sub, keywords: kw)
    }
}

// MARK: - Persisted State Container (locistoa-proto-v3)
private struct GavinSavedState: Codable {
    var theme: String?
    var widgets: [String: Bool]?
    var favs: [String: Bool]?
    var classes: [GavinClassItem]?
    var tasks: [GavinTaskItem]?
}

struct GavinLearningCenter: Identifiable, Codable, Hashable {
    let id: String
    let name: String
    let category: String
    let subjectsCovered: String
    let building: String
    let room: String
    let hours: String
    let howToGetHelp: String
    let contact: String
    let email: String
    let phone: String
    let bookingUrl: String
    let term: String
    let website: String
    let notes: String
    let subjectCodes: [String]
    let mapBuildingId: String
    
    var hay: String {
        let codes = subjectCodes.joined(separator: " ")
        return "\(name) \(category) \(subjectsCovered) \(building) \(room) \(codes) \(contact) \(howToGetHelp) \(notes) \(email)".lowercased()
    }
    
    var searchIndex: LociKeywordSearch.IndexedItem {
        let codes = subjectCodes.joined(separator: " ")
        return LociKeywordSearch.buildIndex(
            primary: name,
            secondary: "\(category) \(subjectsCovered) \(building) \(room) \(contact) \(howToGetHelp) \(notes) \(email)",
            keywords: "\(codes) \(mapBuildingId) tutoring tutor learning center help"
        )
    }
}

// MARK: - Raw JSON Bundle Container
private struct GavinRawBundle: Decodable {
    let P: [[GavinJSONValue]]
    let DM: [String: [String]]
    let O: [[String]]
    let F: [GavinOffice]
    let S: [[String]]
    let L: [GavinLearningCenter]?
}

private enum GavinJSONValue: Decodable {
    case string(String)
    case int(Int)
    
    var stringValue: String {
        if case .string(let s) = self { return s }
        if case .int(let i) = self { return String(i) }
        return ""
    }
    
    var intValue: Int {
        if case .int(let i) = self { return i }
        if case .string(let s) = self { return Int(s) ?? 0 }
        return 0
    }
    
    init(from decoder: Decoder) throws {
        let container = try decoder.singleValueContainer()
        if let s = try? container.decode(String.self) {
            self = .string(s)
        } else if let i = try? container.decode(Int.self) {
            self = .int(i)
        } else {
            self = .string("")
        }
    }
}

// MARK: - Main Store (Exact replication of Main.dc.html + All Original LociStoa Features)
@MainActor
final class LociStoaStore: ObservableObject {
    // Static Datasets loaded from GavinPrototypeData.json
    let people: [GavinPerson]
    let depts: [GavinDepartment]
    let deptMeta: [String: [String]]
    let offices: [GavinOffice]
    let orgs: [GavinOrg]
    let orgCatNames: [String]
    let subjects: [GavinSubject]
    let learningCenters: [GavinLearningCenter]
    
    // Original LociStoa ViewModels & State
    @Published var isLoggedIn: Bool = false
    @Published var showingAdminSettings: Bool = false
    @Published var activeDashboardSheet: DashboardSheet? = nil
    @Published var focusedMapContact: Contact? = nil
    @Published var customPrimaryBgColor: Color? = nil
    @Published var customSecondaryAccentColor: Color? = nil
    @Published var fridayScheduleEnabled: Bool = false
    
    let toDoList = ToDoList()
    let directoryVM = DirectoryViewModel()
    private var cancellables = Set<AnyCancellable>()
    private var isSyncingTasks = false
    
    // Persisted State
    @Published var theme: LociTheme = .purple { didSet { persistState() } }
    @Published var widgets: [String: Bool] = [:] { didSet { persistState() } }
    @Published var favs: [String: Bool] = [:] { didSet { persistState() } }
    @Published var classes: [GavinClassItem] = [] { didSet { persistState() } }
    @Published var tasks: [GavinTaskItem] = [] { didSet { persistState() } }
    
    // Navigation & View State
    @Published var tab: GavinTab = .home
    @Published var calDay: Int? = nil
    @Published var pv: GavinPeopleSubView = .dir
    @Published var planMode: GavinPlanMode = .tasks
    @Published var mapMode: GavinMapViewMode = .interactive
    
    // People / Directory / Depts / Help / Orgs State
    @Published var dirQuery: String = ""
    @Published var filter: String = "All"
    @Published var dirLoading: Bool = false
    @Published var dept: String? = nil
    @Published var deptQuery: String = ""
    @Published var office: String? = nil
    @Published var helpQuery: String = ""
    @Published var learningCenterId: String? = nil
    @Published var centerQuery: String = ""
    @Published var org: Int? = nil
    @Published var orgQuery: String = ""
    @Published var orgCat: String = "All"
    
    // Sheets, Modals & Toasts
    @Published var sheet: GavinActiveSheet? = nil
    @Published var contactId: Int? = nil
    @Published var query: String = ""
    @Published var toast: (text: String, id: Int)? = nil
    @Published var confirm: Int? = nil
    
    // Map State
    @Published var layer: String = "All"
    @Published var building: String? = nil
    @Published var floor: String = "1F"
    @Published var showInteractiveIndoorSheet: Bool = false
    
    // Add Task Form State (supports both Gavin chips + original ToDoItem description & DatePicker)
    @Published var addType: String = "Assignment"
    @Published var addCourse: String? = nil
    @Published var addDescription: String = ""
    @Published var addDueDate: Date = Date()
    @Published var addHasDueDate: Bool = true
    
    // Add / Edit Class Form State
    @Published var editingClassId: Int? = nil
    @Published var cSubj: String? = nil
    @Published var cSubjQuery: String = ""
    @Published var cNum: String = ""
    @Published var cDays: [String: Bool] = [:]
    @Published var cStart: String = "10:00"
    @Published var cEnd: String = "10:50"
    @Published var cLoc: String = ""
    @Published var cErr: String = ""
    
    private var loadTask: Task<Void, Never>? = nil
    private var toastTask: Task<Void, Never>? = nil
    private let storageKey = "locistoa-proto-v3"
    private let capLimit = 40
    
    // Regular & Friday Period Times from original ScheduleView.swift
    static let regularPeriodTimes = [
        "08:30 - 09:18",
        "09:22 - 10:08",
        "10:13 - 11:07",
        "11:12 - 11:58",
        "12:03 - 12:49",
        "12:54 - 01:40",
        "01:45 - 02:31",
        "02:36 - 03:22"
    ]
    static let fridayPeriodTimes = [
        "08:30 - 09:17",
        "09:22 - 10:08",
        "10:13 - 11:07",
        "11:12 - 11:58",
        "12:03 - 12:49",
        "12:54 - 01:40",
        "01:45 - 02:31",
        "02:36 - 03:22"
    ]
    
    static let widgetDefinitions: [(key: String, label: String, sub: String, defaultOn: Bool)] = [
        ("next", "Next class", "Your upcoming class", true),
        ("cal", "This week", "A calendar of your classes", true),
        ("due", "Due soon", "Tasks from your planner", true),
        ("tools", "Campus tools", "Live map, schedule, directory, career fair, chatbot, and nomenclature", true),
        ("links", "Quick links", "Canvas, Banweb, and more", true),
        ("help", "Get help shortcuts", "Common needs, one tap away", true),
        ("saved", "Saved people", "Contacts you starred", true),
        ("org", "Student org of the day", "Discover a new organization", false),
        ("places", "People & places", "Shortcuts to the directory and map", false)
    ]
    
    static let emergencyNumbers: [GavinEmergencyNumber] = [
        GavinEmergencyNumber(id: 0, number: "911", chip: "911", label: "Police, fire, medical", primary: true),
        GavinEmergencyNumber(id: 1, number: "906-487-2216", chip: "Public Safety", label: "Public Safety, answered 24/7", primary: false),
        GavinEmergencyNumber(id: 2, number: "988", chip: "988 Crisis Line", label: "Suicide & Crisis Lifeline", primary: false),
        GavinEmergencyNumber(id: 3, number: "906-487-2538", chip: "Counseling", label: "Student mental health and counseling", primary: false),
        GavinEmergencyNumber(id: 4, number: "906-487-3889", chip: "Hall duty phone", label: "Residence hall duty phone", primary: false),
        GavinEmergencyNumber(id: 5, number: "906-487-TIPS", chip: "Tip line", label: "Anonymous tip line", primary: false)
    ]
    
    static let mapBuildings: [GavinMapBuilding] = [
        GavinMapBuilding(id: "lakeshore", short: "Lakeshore", name: "Lakeshore Center (MTRI)", layer: "Services", x: 112, y: 115, w: 72, h: 38, inside: "Bldg #100 • Downtown Houghton Waterfront, IT Services, MTRI & Research"),
        GavinMapBuilding(id: "meese", short: "Meese", name: "Harold Meese Center", layer: "Services", x: 145, y: 205, w: 62, h: 38, inside: "Bldg #4 • Public Safety & Police Services (24/7), Testing Center"),
        GavinMapBuilding(id: "admin", short: "Admin", name: "Administration Building", layer: "Services", x: 205, y: 278, w: 66, h: 42, inside: "Bldg #1 • Registrar, Financial Aid, Student Billing, Waino Wahtera Center, Dean of Students"),
        GavinMapBuilding(id: "wellness", short: "Wellness", name: "Hamawand Health & Wellness", layer: "Services", x: 280, y: 282, w: 66, h: 38, inside: "Bldg #3 • Center for Student Mental Health & Well-Being, Husky FAN Pantry"),
        GavinMapBuilding(id: "aob", short: "AOB", name: "Academic Office Building", layer: "Academic", x: 262, y: 205, w: 66, h: 42, inside: "Bldg #5 • College of Business, Economics, Accounting, Finance & Social Sciences"),
        GavinMapBuilding(id: "rotc", short: "ROTC", name: "ROTC Building", layer: "Academic", x: 334, y: 196, w: 54, h: 38, inside: "Bldg #6 • Air Force Detachment 400 & Army ROTC Arctic Warriors"),
        GavinMapBuilding(id: "meem", short: "ME-EM", name: "R. L. Smith Building (ME-EM)", layer: "Academic", x: 385, y: 252, w: 62, h: 44, inside: "Bldg #20 • Mechanical & Aerospace Engineering, 7-story tower & skywalk hub"),
        GavinMapBuilding(id: "chemsci", short: "Chem Sci", name: "Chemical Sciences & Engineering", layer: "Academic", x: 456, y: 246, w: 62, h: 44, inside: "Bldg #19 • Chemical Engineering, Chemistry, Unit Operations Lab"),
        GavinMapBuilding(id: "hstem", short: "H-STEM", name: "H-STEM Engineering & Health Complex", layer: "Academic", x: 482, y: 300, w: 58, h: 38, inside: "Bldg #114 • Biomedical Engineering, Kinesiology & Integrative Physiology, Shared Laser Facility"),
        GavinMapBuilding(id: "glrc", short: "GLRC", name: "Great Lakes Research Center", layer: "Academic", x: 560, y: 146, w: 64, h: 38, inside: "Bldg #102 • Marine Autonomy, Boathouse Dock, R/V Agassiz & Portage Waterway Research"),
        GavinMapBuilding(id: "dow", short: "Dow", name: "Dow Environmental Sciences & Eng", layer: "Academic", x: 604, y: 224, w: 64, h: 42, inside: "Bldg #8 • Biological Sciences, Civil/Environmental/Geospatial & Geological/Mining Eng"),
        GavinMapBuilding(id: "eerc", short: "EERC", name: "Electrical Energy Resources Center", layer: "Academic", x: 546, y: 288, w: 58, h: 42, inside: "Bldg #7 • Electrical & Computer Engineering, Alley Makerspace, Cleanroom"),
        GavinMapBuilding(id: "dillman", short: "Dillman", name: "Grover C. Dillman Hall", layer: "Academic", x: 628, y: 304, w: 60, h: 40, inside: "Bldg #14 • Civil, Environmental & Geospatial Engineering, Engineering Fundamentals"),
        GavinMapBuilding(id: "mm", short: "M&M", name: "Minerals & Materials Engineering", layer: "Academic", x: 716, y: 326, w: 62, h: 42, inside: "Bldg #12 • Materials Science & Engineering, Foundry, A.E. Seaman Mineral Collection"),
        GavinMapBuilding(id: "mcallister", short: "Welcome", name: "McAllister Welcome Center", layer: "Services", x: 312, y: 342, w: 62, h: 38, inside: "Bldg #97 • Undergraduate Admissions, Campus Tours & Prospective Student Center"),
        GavinMapBuilding(id: "mub", short: "MUB", name: "Memorial Union Building", layer: "Services", x: 386, y: 336, w: 68, h: 42, inside: "Bldg #34 • North Coast Grill, Campus Store, Ballroom, IT Help, Student Involvement"),
        GavinMapBuilding(id: "library", short: "Library", name: "Van Pelt and Opie Library", layer: "Services", x: 474, y: 364, w: 66, h: 42, inside: "Bldg #17 • Velodrome Coffee, 24/5 Study Commons, Testing Center, Archives"),
        GavinMapBuilding(id: "rekhi", short: "Rekhi", name: "Kanwal & Ann Rekhi Hall", layer: "Academic", x: 546, y: 396, w: 60, h: 42, inside: "Bldg #28 • College of Computing, Computer Science, Applied Computing, Cyber Range"),
        GavinMapBuilding(id: "fisher", short: "Fisher", name: "Fisher Hall", layer: "Academic", x: 618, y: 432, w: 60, h: 42, inside: "Bldg #15 • Physics, Mathematical Sciences, Fisher 135 Lecture Hall, Math Learning Center"),
        GavinMapBuilding(id: "dhh", short: "DHH", name: "Douglass Houghton Hall", layer: "Housing", x: 792, y: 374, w: 68, h: 40, inside: "Bldg #31 • Historic collegiate Residence Hall, Ballroom & Study Lounge across from Walker Lawn"),
        GavinMapBuilding(id: "walker", short: "Walker", name: "Walker Arts & Humanities Center", layer: "Academic", x: 866, y: 460, w: 64, h: 40, inside: "Bldg #11 • Humanities, Visual & Performing Arts, McArdle Theatre, Writing Center"),
        GavinMapBuilding(id: "rozsa", short: "Rozsa", name: "Rozsa Center for Performing Arts", layer: "Academic", x: 938, y: 418, w: 64, h: 40, inside: "Bldg #10 • 1,100-Seat Concert Hall, Rozsa Art Gallery & Box Office"),
        GavinMapBuilding(id: "hillside", short: "Hillside", name: "Hillside Place", layer: "Housing", x: 690, y: 525, w: 68, h: 38, inside: "Bldg #38 • Upperclassmen Apartment Living & Community Center overlooking campus"),
        GavinMapBuilding(id: "wads", short: "Wadsworth", name: "Wadsworth Hall", layer: "Housing", x: 790, y: 576, w: 126, h: 40, inside: "Bldg #32 • Largest Residence Hall, Wads Dining Hall, Campus Cafe & WMTU 91.9 FM"),
        GavinMapBuilding(id: "mcnair", short: "McNair", name: "West & East McNair Halls", layer: "Housing", x: 935, y: 616, w: 84, h: 40, inside: "Bldg #40 • Residence Halls & McNair Dining Room on upper Cliff Drive"),
        GavinMapBuilding(id: "noblet", short: "Noblet", name: "U. J. Noblet Forestry Building", layer: "Academic", x: 515, y: 632, w: 74, h: 42, inside: "Bldg #18 • College of Forest Resources & Environmental Science, GIS Lab & Teaching Greenhouse"),
        GavinMapBuilding(id: "sdc", short: "SDC", name: "Student Development Complex", layer: "Athletics", x: 690, y: 668, w: 92, h: 44, inside: "Bldg #24 • MacInnes Ice Arena, Fitness Center, Vars. Pool, Multipurpose Gym & Ticket Office")
    ]
    
    static let campusLingo: [GavinLingoItem] = [
        GavinLingoItem(term: "MUB", meaning: "Memorial Union Building (Bldg #34)", buildingId: "mub", details: "Student union with the Campus Store, North Coast Grill & Deli, MUB Commons, Ballroom, and Student Leadership & Involvement."),
        GavinLingoItem(term: "Wads", meaning: "Wadsworth Hall (Bldg #32)", buildingId: "wads", details: "Largest residence hall on US-41, home to the Dining Hall, late-night Campus Cafe, WMTU 91.9 FM, and Housing Services."),
        GavinLingoItem(term: "ME-EM", meaning: "R. L. Smith Mechanical Engineering Building (Bldg #20)", buildingId: "meem", details: "Campus tallest 7-story academic tower housing Mechanical & Aerospace Engineering and connected to the heated skywalk network."),
        GavinLingoItem(term: "SDC", meaning: "Student Development Complex (Bldg #24)", buildingId: "sdc", details: "Athletics complex with the John MacInnes Student Ice Arena, multipurpose gym, varsity pool, fitness center, and Kearly Stadium."),
        GavinLingoItem(term: "Rekhi", meaning: "Kanwal & Ann Rekhi Hall (Bldg #28)", buildingId: "rekhi", details: "Home of the College of Computing, Computer Science, Applied Computing, 24/7 Linux labs, and the Fisher Hall skywalk."),
        GavinLingoItem(term: "EERC", meaning: "Electrical Energy Resources Center (Bldg #7)", buildingId: "eerc", details: "7-story tower housing Electrical & Computer Engineering, the Alley Makerspace, and microfabrication cleanrooms."),
        GavinLingoItem(term: "AOB", meaning: "Academic Office Building (Bldg #5)", buildingId: "aob", details: "West campus home to the College of Business, Economics, Accounting, MIS, and Social Sciences."),
        GavinLingoItem(term: "DHH", meaning: "Douglass Houghton Hall (Bldg #31)", buildingId: "dhh", details: "Historic collegiate stone residence hall right across from the Walker Lawn Broomball Rinks and Alumni Way."),
        GavinLingoItem(term: "GLRC", meaning: "Great Lakes Research Center (Bldg #102)", buildingId: "glrc", details: "Waterfront marine research center on the Portage Lake ship canal with the R/V Agassiz dock."),
        GavinLingoItem(term: "M&M", meaning: "Minerals & Materials Engineering Building (Bldg #12)", buildingId: "mm", details: "Materials Science & Engineering, Foundry corridor, and eastern anchor of the main academic skywalk spine."),
        GavinLingoItem(term: "H-STEM", meaning: "Health & Engineering Technologies Complex (Bldg #114)", buildingId: "hstem", details: "Newest state-of-the-art lab complex bridged directly to Chem Sci (#19) for Biomedical Engineering and Kinesiology."),
        GavinLingoItem(term: "Broomball Rinks", meaning: "IRHC Walker Lawn Outdoor Ice Rinks", buildingId: "walker", details: "Three lighted outdoor winter rinks (Black, Gold, Silver) between Walker Center and DHH where thousands of students play broomball.")
    ]
    
    static let daysInfo: [(code: String, label: String)] = [
        ("M", "Mon"), ("T", "Tue"), ("W", "Wed"), ("R", "Thu"), ("F", "Fri")
    ]
    
    init() {
        // Build phone lookup map from fallback contacts
        var phoneByEmail: [String: String] = [:]
        var officeByEmail: [String: String] = [:]
        for c in DirectoryViewModel.fallbackContacts {
            phoneByEmail[c.email.lowercased()] = c.phone
            if let off = c.office {
                officeByEmail[c.email.lowercased()] = off
            }
        }
        
        // Load bundled JSON dataset
        let bundleURL = Bundle.main.url(forResource: "GavinPrototypeData", withExtension: "json")
            ?? URL(fileURLWithPath: "/Users/jwk/Desktop/LociStoa/LociStoa/GavinPrototypeData.json")
        
        if let data = try? Data(contentsOf: bundleURL),
           let raw = try? JSONDecoder().decode(GavinRawBundle.self, from: data) {
            self.deptMeta = raw.DM
            self.subjects = raw.S.compactMap { pair in
                guard pair.count >= 2 else { return nil }
                return GavinSubject(code: pair[0], name: pair[1])
            }
            
            var parsedPeople: [GavinPerson] = []
            parsedPeople.reserveCapacity(raw.P.count)
            for (idx, p) in raw.P.enumerated() where p.count >= 7 {
                let name = p[0].stringValue
                let role = p[1].stringValue
                let dept = p[2].stringValue
                let rawOffice = p[3].stringValue
                let rawEmail = p[4].stringValue
                let email = rawEmail.contains("@") ? rawEmail : "\(rawEmail)@mtu.edu"
                let office = rawOffice.isEmpty ? (officeByEmail[email.lowercased()] ?? "Not listed") : rawOffice
                let rawPhone = p.count >= 8 ? p[7].stringValue.trimmingCharacters(in: .whitespacesAndNewlines) : ""
                let phone = !rawPhone.isEmpty ? rawPhone : (phoneByEmail[email.lowercased()] ?? "906-487-1885")
                let level = p[5].intValue
                let fac = p[6].intValue != 0
                
                let cleaned = name.replacingOccurrences(of: "[^A-Za-z .'-]", with: "", options: .regularExpression)
                let parts = cleaned.split(separator: " ").map(String.init).filter { !$0.isEmpty }
                let firstChar = parts.first?.first.map(String.init) ?? "?"
                let lastChar = parts.count > 1 ? (parts.last?.first.map(String.init) ?? "") : ""
                let initials = (firstChar + lastChar).uppercased()
                let hay = "\(name) \(role) \(dept) \(office) \(email) \(phone)".lowercased()
                let extraKw = LociKeywordSearch.personExtraKeywords(name: name, email: email, fac: fac)
                let pSearchIndex = LociKeywordSearch.buildIndex(
                    primary: name,
                    secondary: "\(role) \(dept) \(office) \(email) \(phone)",
                    keywords: extraKw
                )
                
                parsedPeople.append(
                    GavinPerson(
                        id: idx,
                        name: name,
                        role: role,
                        dept: dept,
                        office: office,
                        email: email,
                        phone: phone,
                        level: level,
                        fac: fac,
                        initials: initials,
                        hay: hay,
                        searchIndex: pSearchIndex
                    )
                )
            }
            self.people = parsedPeople
            
            var counts: [String: Int] = [:]
            for person in parsedPeople {
                counts[person.dept, default: 0] += 1
            }
            self.depts = counts.keys.sorted().map { deptName in
                let metaText = (raw.DM[deptName] ?? []).joined(separator: " ")
                let dSearchIndex = LociKeywordSearch.buildIndex(primary: deptName, secondary: metaText)
                return GavinDepartment(
                    name: deptName,
                    n: counts[deptName] ?? 0,
                    hay: "\(deptName) \(metaText)".lowercased(),
                    searchIndex: dSearchIndex
                )
            }
            
            self.offices = raw.F
            
            var parsedOrgs: [GavinOrg] = []
            var catSet = Set<String>()
            for (idx, o) in raw.O.enumerated() where o.count >= 6 {
                let cat = o[0]
                let name = o[1]
                let short = o[2]
                let desc = o[3].isEmpty ? "No description listed." : o[3]
                let email = o[4]
                let site = o[5]
                catSet.insert(cat)
                let oSearchIndex = LociKeywordSearch.buildIndex(
                    primary: "\(name) \(short)",
                    secondary: "\(cat) \(desc) \(email)",
                    keywords: "student org club organization"
                )
                parsedOrgs.append(
                    GavinOrg(
                        i: idx,
                        cat: cat,
                        name: name,
                        short: short,
                        desc: desc,
                        email: email,
                        site: site,
                        hay: "\(name) \(short) \(cat) \(desc) \(email)".lowercased(),
                        searchIndex: oSearchIndex
                    )
                )
            }
            self.orgs = parsedOrgs
            self.orgCatNames = catSet.sorted()
            self.learningCenters = raw.L ?? []
        } else {
            self.people = []
            self.depts = []
            self.deptMeta = [:]
            self.offices = []
            self.orgs = []
            self.orgCatNames = []
            self.subjects = []
            self.learningCenters = []
        }
        
        // Restore persisted state from UserDefaults
        if let savedData = UserDefaults.standard.data(forKey: storageKey),
           let saved = try? JSONDecoder().decode(GavinSavedState.self, from: savedData) {
            if let thStr = saved.theme, let th = LociTheme(rawValue: thStr) {
                self.theme = th
            }
            self.widgets = saved.widgets ?? [:]
            self.favs = saved.favs ?? [:]
            self.classes = saved.classes ?? []
            self.tasks = saved.tasks ?? []
        }
        
        // Sync tasks with original ToDoList store ("data" in UserDefaults)
        syncFromToDoList()
        
        toDoList.$items
            .dropFirst()
            .sink { [weak self] newItems in
                guard let self, !self.isSyncingTasks else { return }
                self.syncTasksFromToDoItems(newItems)
            }
            .store(in: &cancellables)
        
        directoryVM.objectWillChange
            .sink { [weak self] _ in
                self?.objectWillChange.send()
            }
            .store(in: &cancellables)
    }
    
    // MARK: - Bidirectional Task Sync between ToDoList and GavinTaskItem
    static func formatDueDate(_ date: Date) -> String {
        let df = DateFormatter()
        df.dateStyle = .medium
        df.timeStyle = .none
        return df.string(from: date)
    }
    
    private func syncFromToDoList() {
        if !toDoList.items.isEmpty {
            syncTasksFromToDoItems(toDoList.items)
        } else if !tasks.isEmpty {
            syncToDoItemsFromTasks()
        }
    }
    
    private func syncTasksFromToDoItems(_ items: [ToDoItem]) {
        isSyncingTasks = true
        defer { isSyncingTasks = false }
        self.tasks = items.enumerated().map { idx, item in
            GavinTaskItem(
                id: Int(item.id.uuidString.hashValue & 0x7FFFFFFF) + idx,
                type: item.priority.isEmpty ? "Assignment" : item.priority,
                course: item.classes.isEmpty ? "Other" : item.classes,
                description: item.description,
                dueDate: item.dueDate,
                due: Self.formatDueDate(item.dueDate),
                done: item.isCompleted,
                toDoItemId: item.id
            )
        }
    }
    
    private func syncToDoItemsFromTasks() {
        isSyncingTasks = true
        defer { isSyncingTasks = false }
        toDoList.items = tasks.map { t in
            ToDoItem(
                id: t.toDoItemId ?? UUID(),
                priority: t.type,
                classes: t.course,
                description: t.description,
                dueDate: t.dueDate ?? Date(),
                isCompleted: t.done
            )
        }
    }
    
    private func persistState() {
        let state = GavinSavedState(
            theme: theme.rawValue,
            widgets: widgets,
            favs: favs,
            classes: classes,
            tasks: tasks
        )
        if let data = try? JSONEncoder().encode(state) {
            UserDefaults.standard.set(data, forKey: storageKey)
        }
    }
    
    // MARK: - Effective Theme Colors (Supports AdminSettingsView Custom Tenant Branding)
    var effectiveBgColor: Color {
        customPrimaryBgColor ?? theme.bg
    }
    
    var effectiveAccentColor: Color {
        customSecondaryAccentColor ?? theme.accent
    }
    
    // MARK: - Navigation & Actions
    func go(
        _ targetTab: GavinTab,
        pv: GavinPeopleSubView? = nil,
        planMode: GavinPlanMode? = nil,
        resetPeopleSelection: Bool = false,
        dept: String?? = nil,
        office: String?? = nil,
        org: Int?? = nil,
        building: String? = nil,
        floor: String? = nil,
        layer: String? = nil
    ) {
        withAnimation(.easeOut(duration: 0.22)) {
            self.tab = targetTab
            self.sheet = nil
            if resetPeopleSelection {
                self.dept = nil
                self.office = nil
                self.learningCenterId = nil
                self.org = nil
            }
            if let pv { self.pv = pv }
            if let planMode { self.planMode = planMode }
            if let dept { self.dept = dept }
            if let office { self.office = office }
            if let org { self.org = org }
            if let building { self.building = building }
            if let floor { self.floor = floor }
            if let layer { self.layer = layer }
        }
        
        if targetTab == .people && self.pv == .dir {
            triggerDirectoryLoadingShimmer()
        }
    }
    
    func triggerDirectoryLoadingShimmer() {
        loadTask?.cancel()
        dirLoading = true
        loadTask = Task {
            try? await Task.sleep(nanoseconds: 450_000_000)
            guard !Task.isCancelled else { return }
            withAnimation(.easeOut(duration: 0.2)) {
                self.dirLoading = false
            }
        }
    }
    
    func isWidgetEnabled(_ key: String) -> Bool {
        if let val = widgets[key] { return val }
        return Self.widgetDefinitions.first(where: { $0.key == key })?.defaultOn ?? false
    }
    
    func toggleWidget(_ key: String) {
        withAnimation(.easeInOut(duration: 0.18)) {
            let current = isWidgetEnabled(key)
            widgets[key] = !current
        }
    }
    
    func toggleTask(_ id: Int) {
        var nowDone = false
        tasks = tasks.map { t in
            guard t.id == id else { return t }
            nowDone = !t.done
            var copy = t
            copy.done = nowDone
            return copy
        }
        syncToDoItemsFromTasks()
        
        toastTask?.cancel()
        withAnimation(.spring(response: 0.28, dampingFraction: 0.8)) {
            toast = nowDone ? (text: "Marked done", id: id) : nil
        }
        if nowDone {
            toastTask = Task {
                try? await Task.sleep(nanoseconds: 4_500_000_000)
                guard !Task.isCancelled else { return }
                withAnimation(.easeOut(duration: 0.2)) {
                    self.toast = nil
                }
            }
        }
    }
    
    func deleteTask(_ id: Int) {
        withAnimation(.easeOut(duration: 0.2)) {
            tasks.removeAll { $0.id == id }
            syncToDoItemsFromTasks()
        }
    }
    
    func moveTasks(from source: IndexSet, to destination: Int) {
        tasks.move(fromOffsets: source, toOffset: destination)
        syncToDoItemsFromTasks()
    }
    
    func undoToast() {
        if let currentToast = toast {
            toggleTask(currentToast.id)
        }
    }
    
    func openPersonSheet(_ person: GavinPerson) {
        withAnimation(.spring(response: 0.32, dampingFraction: 0.85)) {
            contactId = person.id
            sheet = .contact
        }
    }
    
    func toggleFavForCurrentContact() {
        guard let cur = currentContact else { return }
        let isFav = favs[cur.email] ?? false
        favs[cur.email] = !isFav
    }
    
    /// Converts a GavinPerson into a Contact for deep-linking into MapView / MTUIndoorMapView
    func contactForPerson(_ person: GavinPerson) -> Contact {
        if let match = directoryVM.contacts.first(where: {
            $0.email.caseInsensitiveCompare(person.email) == .orderedSame ||
            $0.name.caseInsensitiveCompare(person.name) == .orderedSame
        }) {
            return match
        }
        return Contact(
            id: "gavin-\(person.id)",
            name: person.name,
            role: person.role,
            department: person.dept,
            email: person.email,
            phone: person.phone,
            office: person.office == "Not listed" ? nil : person.office
        )
    }
    
    /// Opens the interactive MapView & MTUIndoorMapView routed directly to a contact's office
    func locateContactOnInteractiveMap(_ contact: Contact) {
        withAnimation(.easeOut(duration: 0.2)) {
            sheet = nil
            focusedMapContact = contact
        }
    }
    
    func locatePersonOnInteractiveMap(_ person: GavinPerson) {
        let contact = contactForPerson(person)
        locateContactOnInteractiveMap(contact)
    }
    
    func contactToMap() {
        var matchedBld: String? = nil
        if let cur = currentContact {
            let lowerOff = cur.office.lowercased()
            for b in Self.mapBuildings {
                if lowerOff.contains(b.short.lowercased()) || lowerOff.contains(b.name.lowercased()) {
                    matchedBld = b.id
                    break
                }
            }
        }
        mapMode = .diagram
        go(.map, building: matchedBld, floor: "1F", layer: "All")
    }
    
    func contactToDept() {
        guard let cur = currentContact else { return }
        go(.people, pv: .depts, resetPeopleSelection: true, dept: cur.dept)
    }
    
    func openAddTaskSheet() {
        addType = "Assignment"
        addCourse = nil
        addDescription = ""
        addDueDate = Date()
        addHasDueDate = true
        withAnimation(.spring(response: 0.32, dampingFraction: 0.85)) {
            sheet = .add
        }
    }
    
    func openAddClassSheet() {
        editingClassId = nil
        cSubj = nil
        cSubjQuery = ""
        cNum = ""
        cDays = ["M": true, "W": true, "F": true]
        cStart = "10:00"
        cEnd = "10:50"
        cLoc = ""
        cErr = ""
        withAnimation(.spring(response: 0.32, dampingFraction: 0.85)) {
            sheet = .classSheet
        }
    }
    
    func openEditClassSheet(_ item: GavinClassItem) {
        editingClassId = item.id
        cSubj = item.subj
        if let matched = subjects.first(where: { $0.code.caseInsensitiveCompare(item.subj) == .orderedSame }) {
            cSubjQuery = "\(matched.code) · \(matched.name)"
        } else {
            cSubjQuery = item.subj
        }
        cNum = item.num
        var daysMap: [String: Bool] = [:]
        for d in Self.daysInfo {
            daysMap[d.code] = item.days.contains(d.code)
        }
        cDays = daysMap
        cStart = item.start
        cEnd = item.end
        cLoc = item.loc
        cErr = ""
        withAnimation(.spring(response: 0.32, dampingFraction: 0.85)) {
            sheet = .classSheet
        }
    }
    
    /// Selects a subject from the autocomplete or popular quick-pick chips
    func selectSubject(_ subject: GavinSubject) {
        cSubj = subject.code
        cSubjQuery = "\(subject.code) · \(subject.name)"
        cErr = ""
    }
    
    /// Handles text edits or iOS autofill on the subject input without wiping valid autofilled subjects
    func updateSubjectQuery(_ newVal: String) {
        cSubjQuery = newVal
        cErr = ""
        
        let trimmed = newVal.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty {
            cSubj = nil
            return
        }
        
        // 1. Keep or extract code if autofilled formatted string "CODE · Name"
        if let dotRange = trimmed.range(of: "·") {
            let prefix = String(trimmed[..<dotRange.lowerBound]).trimmingCharacters(in: .whitespacesAndNewlines).uppercased()
            if prefix.range(of: "^[A-Z]{2,6}$", options: .regularExpression) != nil {
                cSubj = prefix
                return
            }
        }
        
        // 2. If user typed "MIS 4000" or "CS1121", split code & course number smoothly
        if let regex = try? NSRegularExpression(pattern: "^([A-Za-z]{2,6})\\s*([0-9]{3,4}[A-Za-z]?)$"),
           let match = regex.firstMatch(in: trimmed, range: NSRange(trimmed.startIndex..., in: trimmed)),
           let r1 = Range(match.range(at: 1), in: trimmed),
           let r2 = Range(match.range(at: 2), in: trimmed) {
            let code = String(trimmed[r1]).uppercased()
            let numPart = String(trimmed[r2])
            cSubj = code
            if cNum.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                cNum = numPart
            }
            return
        }
        
        // 3. Exact code or exact full-name match against MTU subjects list
        if let exact = subjects.first(where: {
            $0.code.caseInsensitiveCompare(trimmed) == .orderedSame ||
            $0.name.caseInsensitiveCompare(trimmed) == .orderedSame
        }) {
            cSubj = exact.code
            return
        }
        
        cSubj = nil
    }
    
    /// Resolves the subject code from explicit selection, autofilled "CODE · Name", exact name, or typed 2–6 letter code
    func resolvedSubjectCode() -> String {
        if let explicit = cSubj?.trimmingCharacters(in: .whitespacesAndNewlines).uppercased(), !explicit.isEmpty {
            return explicit
        }
        let raw = cSubjQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !raw.isEmpty else { return "" }
        
        if let dotRange = raw.range(of: "·") {
            let prefix = String(raw[..<dotRange.lowerBound]).trimmingCharacters(in: .whitespacesAndNewlines).uppercased()
            if prefix.range(of: "^[A-Z]{2,6}$", options: .regularExpression) != nil {
                return prefix
            }
        }
        
        let upper = raw.uppercased()
        if upper.range(of: "^[A-Z]{2,6}$", options: .regularExpression) != nil {
            return upper
        }
        
        // Extract leading code from inputs like "MIS 4000" or "MIS - Management"
        let firstToken = upper.components(separatedBy: CharacterSet.alphanumerics.inverted).first ?? ""
        if firstToken.range(of: "^[A-Z]{2,6}$", options: .regularExpression) != nil,
           subjects.contains(where: { $0.code.uppercased() == firstToken }) {
            return firstToken
        }
        
        if let exactName = subjects.first(where: { $0.name.caseInsensitiveCompare(raw) == .orderedSame }) {
            return exactName.code
        }
        
        // Unique keyword match if user typed enough to disambiguate
        let partial = LociKeywordSearch.filterAndRank(subjects, query: raw, index: \.searchIndex)
        if partial.count == 1 {
            return partial[0].code
        }
        
        return ""
    }
    
    /// Adjusts end time by a given duration in minutes from start time
    func applyClassDuration(minutes: Int) {
        let startMins = Self.mins(cStart)
        let endMins = min(23 * 60 + 55, startMins + minutes)
        let eh = endMins / 60
        let em = endMins % 60
        cEnd = String(format: "%02d:%02d", eh, em)
        cErr = ""
    }
    
    func locateClassOnMap(_ cls: GavinClassItem) {
        guard !cls.loc.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return }
        if let match = MTUCampusData.matchLocation(cls.loc) {
            let syntheticContact = Contact(
                id: "class-\(cls.id)",
                name: "\(cls.subj) \(cls.num)",
                role: "\(Self.fmt(cls.start)) – \(Self.fmt(cls.end))",
                department: subjName(for: cls.subj),
                email: "",
                phone: "",
                office: cls.loc
            )
            locateContactOnInteractiveMap(syntheticContact)
            building = match.building.id
            floor = match.floorCode ?? "1F"
        } else {
            mapMode = .interactive
            go(.map)
        }
    }
    
    func saveClass() {
        let subj = resolvedSubjectCode()
        var num = cNum.trimmingCharacters(in: .whitespacesAndNewlines)
        // If user typed "MIS 4000" in subject field and left number blank, pull the digits
        if num.isEmpty {
            let digits = cSubjQuery.components(separatedBy: CharacterSet.decimalDigits.inverted).first(where: { $0.count >= 3 })
            if let digits { num = digits }
        }
        let days = Self.daysInfo.map(\.code).filter { cDays[$0] == true }.joined()
        
        var err = ""
        if subj.isEmpty {
            err = "Enter a subject code (like MIS or CS) or pick one from the list."
        } else if num.isEmpty {
            err = "Enter the course number (like 4000)."
        } else if days.isEmpty {
            err = "Choose at least one day."
        } else if cStart.isEmpty || cEnd.isEmpty || Self.mins(cEnd) <= Self.mins(cStart) {
            err = "The end time has to be after the start time."
        }
        
        if !err.isEmpty {
            cErr = err
            return
        }
        
        let trimmedLoc = cLoc.trimmingCharacters(in: .whitespacesAndNewlines)
        if let editId = editingClassId, let idx = classes.firstIndex(where: { $0.id == editId }) {
            classes[idx] = GavinClassItem(
                id: editId,
                subj: subj,
                num: num,
                days: days,
                start: cStart,
                end: cEnd,
                loc: trimmedLoc
            )
        } else {
            let newClass = GavinClassItem(
                id: Int(Date().timeIntervalSince1970 * 1000),
                subj: subj,
                num: num,
                days: days,
                start: cStart,
                end: cEnd,
                loc: trimmedLoc
            )
            classes.append(newClass)
        }
        editingClassId = nil
        withAnimation(.easeOut(duration: 0.22)) {
            sheet = nil
        }
    }
    
    func removeClass(_ id: Int) {
        withAnimation(.easeOut(duration: 0.2)) {
            classes.removeAll { $0.id == id }
        }
    }
    
    func saveTask() {
        let chosenCourse = selectedAddCourse
        let trimmedDesc = addDescription.trimmingCharacters(in: .whitespacesAndNewlines)
        let dueText = addHasDueDate ? Self.formatDueDate(addDueDate) : "No date"
        let newUUID = UUID()
        let newTask = GavinTaskItem(
            id: Int(Date().timeIntervalSince1970 * 1000),
            type: addType,
            course: chosenCourse,
            description: trimmedDesc,
            dueDate: addHasDueDate ? addDueDate : nil,
            due: dueText,
            done: false,
            toDoItemId: newUUID
        )
        tasks.append(newTask)
        syncToDoItemsFromTasks()
        withAnimation(.easeOut(duration: 0.22)) {
            sheet = nil
        }
    }
    
    // MARK: - Formatting & Computed Helpers (Exact match to renderVals() in Main.dc.html)
    static func fmt(_ timeStr: String) -> String {
        let parts = timeStr.split(separator: ":")
        let h = Int(parts.first ?? "0") ?? 0
        let m = parts.count > 1 ? (Int(parts[1]) ?? 0) : 0
        let h12 = (h % 12 == 0) ? 12 : (h % 12)
        let mPad = m < 10 ? "0\(m)" : "\(m)"
        let ampm = h >= 12 ? "PM" : "AM"
        return "\(h12):\(mPad) \(ampm)"
    }
    
    static func mins(_ timeStr: String) -> Int {
        let parts = timeStr.split(separator: ":")
        let h = Int(parts.first ?? "0") ?? 0
        let m = parts.count > 1 ? (Int(parts[1]) ?? 0) : 0
        return h * 60 + m
    }
    
    func subjName(for code: String) -> String {
        subjects.first(where: { $0.code == code })?.name ?? "Other subject"
    }
    
    var sortedClasses: [(item: GavinClassItem, code: String, name: String, time: String, when: String)] {
        classes.sorted { Self.mins($0.start) < Self.mins($1.start) }.map { k in
            let code = "\(k.subj) \(k.num)"
            let dayText = Self.daysInfo.filter { k.days.contains($0.code) }.map(\.label).joined(separator: ", ")
            let time = "\(Self.fmt(k.start)) – \(Self.fmt(k.end))"
            let locSuffix = k.loc.isEmpty ? "" : " · \(k.loc)"
            let when = "\(dayText) · \(time)\(locSuffix)"
            return (k, code, subjName(for: k.subj), time, when)
        }
    }
    
    var todayText: String {
        let df = DateFormatter()
        df.locale = Locale(identifier: "en_US")
        df.dateFormat = "EEEE, MMMM d"
        return df.string(from: Date())
    }
    
    var nextClassLocationTuple: (code: String, location: String)? {
        guard let next = nextClassInfo else { return nil }
        if let cls = sortedClasses.first(where: { $0.code == next.code && !$0.item.loc.isEmpty }) {
            return (cls.code, cls.item.loc)
        }
        return nil
    }
    
    var nextClassInfo: (code: String, line: String, label: String)? {
        let now = Date()
        let cal = Calendar.current
        let nowMin = cal.component(.hour, from: now) * 60 + cal.component(.minute, from: now)
        let jsDay = cal.component(.weekday, from: now) - 1
        let letters = ["", "M", "T", "W", "R", "F", ""]
        let dayNames = ["Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"]
        
        let allSorted = sortedClasses
        for d in 0..<7 {
            let wd = (jsDay + d) % 7
            let letter = letters[wd]
            if letter.isEmpty { continue }
            let todays = allSorted.filter { entry in
                entry.item.days.contains(letter) && (d > 0 || Self.mins(entry.item.end) > nowMin)
            }
            if let first = todays.first {
                let live = (d == 0 && Self.mins(first.item.start) <= nowMin)
                let locSuffix = first.item.loc.isEmpty ? "" : " · \(first.item.loc)"
                let line = "\(first.time)\(locSuffix)"
                let dayLabel = (d == 0) ? "Today" : (d == 1 ? "Tomorrow" : dayNames[wd])
                let label = live ? "Happening now" : "Up next · \(dayLabel)"
                return (first.code, line, label)
            }
        }
        return nil
    }
    
    var selectedCalDayIndex: Int {
        if let calDay { return calDay }
        let jsDay = Calendar.current.component(.weekday, from: Date()) - 1
        return (jsDay >= 1 && jsDay <= 5) ? (jsDay - 1) : 0
    }
    
    var weekCalendarDays: [(index: Int, top: String, num: Int, dots: String, on: Bool)] {
        let now = Date()
        let cal = Calendar.current
        let dow = cal.component(.weekday, from: now) - 1
        let offsetToMonday = (dow == 0) ? 1 : (dow == 6 ? 2 : (1 - dow))
        let startOfToday = cal.startOfDay(for: now)
        let monday = cal.date(byAdding: .day, value: offsetToMonday, to: startOfToday) ?? startOfToday
        let sel = selectedCalDayIndex
        
        return Self.daysInfo.enumerated().map { i, d in
            let date = cal.date(byAdding: .day, value: i, to: monday) ?? monday
            let isToday = cal.isDate(date, inSameDayAs: now)
            let dayNum = cal.component(.day, from: date)
            let count = classes.filter { $0.days.contains(d.code) }.count
            let dots = String(repeating: "•", count: min(count, 4))
            return (i, isToday ? "Today" : d.label, dayNum, dots, sel == i)
        }
    }
    
    var selectedCalDayClasses: [(item: GavinClassItem, code: String, name: String, time: String, when: String)] {
        let sel = selectedCalDayIndex
        let code = Self.daysInfo[sel].code
        return sortedClasses.filter { $0.item.days.contains(code) }
    }
    
    var calEmptyText: String {
        let dayNames = ["Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"]
        let sel = selectedCalDayIndex
        return classes.isEmpty ? "Add your classes to fill in the week." : "No classes on \(dayNames[sel + 1])."
    }
    
    var dueSoonTasks: [GavinTaskItem] {
        Array(tasks.filter { !$0.done }.prefix(3))
    }
    
    var courseOptionsForTask: [String] {
        var opts: [String] = []
        for entry in sortedClasses {
            if !opts.contains(entry.code) {
                opts.append(entry.code)
            }
        }
        // Include original AddItemView courses as well
        for preset in ["MIS3100", "MIS4000", "HU2130", "HU2700", "Other"] {
            if !opts.contains(preset) {
                opts.append(preset)
            }
        }
        return opts
    }
    
    var selectedAddCourse: String {
        let opts = courseOptionsForTask
        if let addCourse, opts.contains(addCourse) {
            return addCourse
        }
        return opts.first ?? "Other"
    }
    
    var subjectAutocompleteMatches: [GavinSubject] {
        let sq = cSubjQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !sq.isEmpty else { return [] }
        // Hide suggestions once the full "CODE · Name" format is selected
        if let selectedCode = cSubj,
           let matched = subjects.first(where: { $0.code.caseInsensitiveCompare(selectedCode) == .orderedSame }),
           cSubjQuery.caseInsensitiveCompare("\(matched.code) · \(matched.name)") == .orderedSame {
            return []
        }
        return Array(
            LociKeywordSearch.filterAndRank(subjects, query: sq, index: \.searchIndex).prefix(6)
        )
    }
    
    var popularSubjects: [GavinSubject] {
        let codes = ["MIS", "CS", "MA", "PH", "MEEM", "EE", "HU", "CH", "ACC", "BUS"]
        return codes.compactMap { code in
            subjects.first(where: { $0.code.caseInsensitiveCompare(code) == .orderedSame })
        }
    }
    
    var locationAutocompleteMatches: [String] {
        let lq = cLoc.trimmingCharacters(in: .whitespacesAndNewlines)
        guard lq.count >= 2 else { return [] }
        let lqLower = lq.lowercased()
        var scored: [(suggestion: String, score: Int, order: Int)] = []
        var seen = Set<String>()
        var order = 0
        for b in MTUCampusData.buildings {
            let bPrefixes = b.matchingOfficePrefixes.joined(separator: " ")
            for floor in b.floors {
                for room in floor.rooms {
                    let cleanRoom = room.roomNumber.replacingOccurrences(of: "Rm ", with: "")
                    let suggestion = "\(b.shortName) \(cleanRoom)"
                    if suggestion.lowercased() == lqLower { continue }
                    if let s = LociKeywordSearch.score(
                        query: lq,
                        primary: "\(b.shortName) \(cleanRoom)",
                        secondary: "\(b.name) \(room.roomNumber) \(room.title) \(room.subtitle) #\(b.buildingNumber)",
                        keywords: bPrefixes
                    ) {
                        if seen.insert(suggestion).inserted {
                            scored.append((suggestion, s, order))
                            order += 1
                        }
                    }
                }
            }
        }
        scored.sort { lhs, rhs in
            if lhs.score != rhs.score { return lhs.score > rhs.score }
            return lhs.order < rhs.order
        }
        return Array(scored.prefix(6).map(\.suggestion))
    }
    
    // Directory Filtering
    var filteredDirectoryPeople: [GavinPerson] {
        let roleFiltered = people.filter { c in
            (filter == "All") || ((filter == "Faculty") == c.fac)
        }
        return LociKeywordSearch.filterAndRank(roleFiltered, query: dirQuery, index: \.searchIndex)
    }
    
    var visibleDirectoryPeople: [GavinPerson] {
        Array(filteredDirectoryPeople.prefix(capLimit))
    }
    
    var dirCountText: String {
        let total = filteredDirectoryPeople.count
        if total > capLimit {
            return "Showing \(capLimit) of \(total). Search to narrow it down."
        }
        return "\(total) \(total == 1 ? "person" : "people")"
    }
    
    var currentContact: GavinPerson? {
        guard let contactId, contactId >= 0, contactId < people.count else { return nil }
        return people[contactId]
    }
    
    var savedContacts: [GavinPerson] {
        people.filter { favs[$0.email] == true }
    }
    
    // Departments Filtering
    var filteredDepartments: [GavinDepartment] {
        LociKeywordSearch.filterAndRank(depts, query: deptQuery, index: \.searchIndex)
    }
    
    var visibleDepartments: [GavinDepartment] {
        Array(filteredDepartments.prefix(capLimit))
    }
    
    var deptCountText: String {
        let total = filteredDepartments.count
        if total > capLimit {
            return "Showing \(capLimit) of \(total). Search to narrow it down."
        }
        return "\(total) \(total == 1 ? "department" : "departments")"
    }
    
    var currentDeptPeopleGrouped: [(person: GavinPerson, showHead: Bool, head: String, isFirstInGroup: Bool)] {
        guard let dept else { return [] }
        let members = people.filter { $0.dept == dept }.sorted {
            if $0.level != $1.level { return $0.level < $1.level }
            return $0.name < $1.name
        }
        let groups: [(String, (GavinPerson) -> Bool)] = [
            ("Leadership", { $0.level <= 8 }),
            ("Faculty", { $0.level > 8 && $0.fac }),
            ("Staff", { $0.level > 8 && !$0.fac })
        ]
        var result: [(GavinPerson, Bool, String, Bool)] = []
        for (groupName, predicate) in groups {
            let groupMembers = members.filter(predicate)
            for (i, person) in groupMembers.enumerated() {
                result.append((person, i == 0, groupName, i == 0))
            }
        }
        return result
    }
    
    // Help Offices Filtering
    var filteredHelpOffices: [(office: GavinOffice, showHead: Bool)] {
        let matches = LociKeywordSearch.filterAndRank(offices, query: helpQuery, index: \.searchIndex)
        return matches.enumerated().map { idx, off in
            let first = (idx == 0) || (matches[idx - 1].category != off.category)
            return (off, first)
        }
    }
    
    var currentOffice: GavinOffice? {
        guard let office else { return nil }
        return offices.first(where: { $0.id == office })
    }
    
    // Learning Centers Filtering
    var filteredLearningCenters: [(center: GavinLearningCenter, showHead: Bool)] {
        let matches = LociKeywordSearch.filterAndRank(learningCenters, query: centerQuery, index: \.searchIndex)
        return matches.enumerated().map { idx, c in
            let first = (idx == 0) || (matches[idx - 1].category != c.category)
            return (c, first)
        }
    }
    
    var currentLearningCenter: GavinLearningCenter? {
        guard let learningCenterId else { return nil }
        return learningCenters.first(where: { $0.id == learningCenterId })
    }
    
    func locateLearningCenterOnMap(_ center: GavinLearningCenter) {
        let contact = Contact(
            id: "lc-\(center.id)",
            name: center.name,
            role: center.hours,
            department: center.subjectsCovered,
            email: center.email,
            phone: center.phone,
            office: "\(center.building) \(center.room)"
        )
        locateContactOnInteractiveMap(contact)
    }
    
    // Student Orgs Filtering
    var filteredOrgs: [GavinOrg] {
        let catFiltered = orgs.filter { o in
            (orgCat == "All") || (o.cat == orgCat)
        }
        return LociKeywordSearch.filterAndRank(catFiltered, query: orgQuery, index: \.searchIndex)
    }
    
    var visibleOrgs: [GavinOrg] {
        Array(filteredOrgs.prefix(capLimit))
    }
    
    var orgCountText: String {
        let total = filteredOrgs.count
        if total > capLimit {
            return "Showing \(capLimit) of \(total). Search to narrow it down."
        }
        return "\(total) \(total == 1 ? "organization" : "organizations")"
    }
    
    var currentOrg: GavinOrg? {
        guard let org, org >= 0, org < orgs.count else { return nil }
        return orgs[org]
    }
    
    var orgOfTheDay: GavinOrg? {
        guard !orgs.isEmpty else { return nil }
        let dayIndex = Int(Date().timeIntervalSince1970 / 86400) % orgs.count
        return orgs[dayIndex]
    }
    
    var selectedMapBuilding: GavinMapBuilding? {
        guard let building else { return nil }
        return Self.mapBuildings.first(where: { $0.id == building })
    }
    
    // Tools & Global Search Hits (Includes all 8 Original Dashboard Tools + Gavin Tools)
    var toolShortcuts: [GavinToolShortcut] {
        [
            GavinToolShortcut(label: "Live Interactive Map", sub: "GPS, heated skywalks & indoor blueprints", icon: .map, kw: "live interactive map building skywalk indoor blueprint floor directions room") { [weak self] in
                self?.mapMode = .interactive
                self?.go(.map)
            },
            GavinToolShortcut(label: "Directory Contacts", sub: "Faculty, staff & office locator", icon: .people, kw: "directory people contacts faculty staff professor server") { [weak self] in
                self?.go(.people, pv: .dir, resetPeopleSelection: true)
            },
            GavinToolShortcut(label: "Task Flow Planner", sub: "Assignments, descriptions & due dates", icon: .planner, kw: "planner tasks homework assignment exam taskflow") { [weak self] in
                self?.go(.planner, planMode: .tasks)
            },
            GavinToolShortcut(label: "My Classes", sub: "View & manage your weekly class schedule", icon: .clock, kw: "classes course schedule class times") { [weak self] in
                self?.go(.planner, planMode: .times)
            },
            GavinToolShortcut(label: "Career Fair", sub: "Search attending companies & booths", icon: .briefcase, kw: "career fair companies booths ford stryker dow caterpillar gm oshkosh") { [weak self] in
                self?.sheet = nil
                self?.activeDashboardSheet = .careerFair
            },
            GavinToolShortcut(label: "Common Links", sub: "MyMichiganTech, Canvas, Banweb", icon: .link, kw: "links canvas banweb mymichigantech calendar") { [weak self] in
                self?.sheet = nil
                self?.activeDashboardSheet = .links
            },
            GavinToolShortcut(label: "Ask LociStoa Chatbot", sub: "Campus AI assistant", icon: .chat, kw: "chatbot ask locistoa assistant questions help") { [weak self] in
                self?.sheet = nil
                self?.activeDashboardSheet = .chatbot
            },
            GavinToolShortcut(label: "Campus Nomenclature", sub: "MTU lingo & building nicknames", icon: .book, kw: "nomenclature lingo nicknames mub wads meem sdc") { [weak self] in
                self?.sheet = nil
                self?.activeDashboardSheet = .nomenclature
            },
            GavinToolShortcut(label: "Get help", sub: "Find the right office", icon: .help, kw: "who to ask help office problem") { [weak self] in
                self?.go(.people, pv: .help, resetPeopleSelection: true)
            },
            GavinToolShortcut(label: "Departments", sub: "People by department", icon: .more, kw: "departments college office") { [weak self] in
                self?.go(.people, pv: .depts, resetPeopleSelection: true)
            },
            GavinToolShortcut(label: "Student orgs", sub: "Clubs and organizations", icon: .flag, kw: "student organizations clubs greek sports") { [weak self] in
                self?.go(.people, pv: .orgs, resetPeopleSelection: true)
            },
            GavinToolShortcut(label: "Emergency numbers", sub: "911 and campus lines", icon: .phone, kw: "emergency 911 988 police safety counseling") { [weak self] in
                withAnimation(.spring(response: 0.32, dampingFraction: 0.85)) {
                    self?.sheet = .emergency
                }
            }
        ]
    }
    
    var searchLingoHits: [GavinLingoItem] {
        guard !query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return [] }
        return LociKeywordSearch.filterAndRank(Self.campusLingo, query: query, index: \.searchIndex)
    }
    
    var searchOfficeHits: [GavinOffice] {
        guard !query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return [] }
        return Array(LociKeywordSearch.filterAndRank(offices, query: query, index: \.searchIndex).prefix(4))
    }
    
    var searchCenterHits: [GavinLearningCenter] {
        guard !query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return [] }
        return Array(LociKeywordSearch.filterAndRank(learningCenters, query: query, index: \.searchIndex).prefix(4))
    }
    
    var searchPeopleHits: [GavinPerson] {
        guard !query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return [] }
        return Array(LociKeywordSearch.filterAndRank(people, query: query, index: \.searchIndex).prefix(5))
    }
    
    var searchOrgHits: [GavinOrg] {
        guard !query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return [] }
        return Array(LociKeywordSearch.filterAndRank(orgs, query: query, index: \.searchIndex).prefix(4))
    }
    
    var searchToolHits: [GavinToolShortcut] {
        guard !query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return [] }
        return LociKeywordSearch.filterAndRank(toolShortcuts, query: query, index: \.searchIndex)
    }
    
    var searchNoHits: Bool {
        let q = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else { return false }
        return searchLingoHits.isEmpty
            && searchOfficeHits.isEmpty
            && searchCenterHits.isEmpty
            && searchPeopleHits.isEmpty
            && searchOrgHits.isEmpty
            && searchToolHits.isEmpty
    }
}
