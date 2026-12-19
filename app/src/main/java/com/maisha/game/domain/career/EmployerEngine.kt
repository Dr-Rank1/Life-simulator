package com.maisha.game.domain.career

import com.maisha.game.data.CareerGraphCatalog
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.BenefitsPackage
import com.maisha.game.data.model.BonusStyle
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompanyCulture
import com.maisha.game.data.model.CorporateEventOutcome
import com.maisha.game.data.model.CorporateEventType
import com.maisha.game.data.model.DefaultWorldModifierProvider
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EmployerProfile
import com.maisha.game.data.model.EmployerSizeBand
import com.maisha.game.data.model.HealthCoverTier
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.RemotePolicy
import com.maisha.game.data.model.WorldJobSector
import com.maisha.game.data.model.WorldModifierProvider
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure-Kotlin engine owning Prompt 47 Employers:
 * - Country-flavoured fictional company name pools + shared recurring country pools
 * - Zero real-company blocklist enforcement
 * - Country-calibrated benefits packages
 * - Culture-driven outcome multipliers (pay, burnout, growth, layoff, ethics/scandal)
 * - Macroeconomic + WorldEngine health cycles and 8 corporate events
 */
object EmployerEngine {

    /** Known real-world corporations forbidden from procedural or pooled employer names. */
    val REAL_COMPANY_BLOCKLIST: Set<String> = setOf(
        "apple", "alphabet", "google", "microsoft", "amazon", "meta", "facebook", "netflix",
        "tesla", "nvidia", "oracle", "salesforce", "ibm", "intel", "amd", "adobe", "uber",
        "airbnb", "stripe", "openai", "anthropic", "bytedance", "tiktok", "spotify", "palantir",
        "jpmorgan", "goldman sachs", "morgan stanley", "citigroup", "bank of america", "wells fargo",
        "walmart", "target", "costco", "starbucks", "mcdonald", "coca-cola", "pepsi", "pfizer",
        "johnson & johnson", "moderna", "deloitte", "pwc", "kpmg", "ernst & young", "accenture",
        "mckinsey", "bcg", "bain",
        "safaricom", "mpesa", "equity bank", "kcb", "coop bank", "eabl", "kenya airways",
        "nation media", "standard group", "bidco", "bamburi", "britam", "jubilee",
        "dangote", "mtn", "flutterwave", "paystack", "andela", "access bank", "zenith bank",
        "gtbank", "guaranty trust", "uba", "globacom", "interswitch",
        "naspers", "standard bank", "firstrand", "absa", "nedbank", "shoprite", "sasol", "vodacom",
        "discovery", "capitec", "takealot",
        "cib", "efg hermes", "vodafone", "orascom", "talaat moustafa", "fawry",
        "shopify", "rbc", "td bank", "scotiabank", "telus", "rogers", "bell canada",
        "barclays", "hsbc", "lloyds", "natwest", "monzo", "revolut", "unilever", "astrazeneca",
        "glaxosmithkline", "gsk", "bp", "shell", "deliveroo", "tesco", "rolls-royce",
        "bnp paribas", "societe generale", "totalenergies", "orange", "airbus", "sanofi",
        "l'oreal", "loreal", "renault", "capgemini", "thales",
        "siemens", "sap", "bmw", "mercedes", "volkswagen", "bosch", "allianz", "deutsche bank",
        "bayer", "basf", "lufthansa", "zalando",
        "tata", "infosys", "wipro", "reliance", "hdfc", "icici", "flipkart", "zomato", "swiggy",
        "razorpay", "bharti airtel", "mahindra", "byju",
        "toyota", "sony", "rakuten", "softbank", "nintendo", "hitachi", "panasonic", "mitsubishi",
        "honda", "line", "mercari", "fast retailing",
        "jollibee", "sm prime", "ayala", "gcash", "bdo", "pldt", "globe telecom", "san miguel",
        "gojek", "tokopedia", "goto", "grab", "traveloka", "bank central asia", "bca", "telkom",
        "pertamina", "astra",
        "petrobras", "itau", "bradesco", "nubank", "mercado libre", "mercadolibre", "vale",
        "embraer", "magazine luiza", "ambev",
        "cemex", "bimbo", "america movil", "telcel", "femsa", "banorte", "kavak", "clip",
        "aramco", "ecobank"
    )

    fun containsBlockedRealCompanyName(candidate: String): Boolean {
        val normalized = candidate.lowercase()
            .replace(".", " ")
            .replace(",", " ")
            .replace("-", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        val padded = " $normalized "
        return REAL_COMPANY_BLOCKLIST.any { blocked ->
            padded.contains(" $blocked ") || normalized == blocked
        }
    }

    private data class SharedEmployerSeed(
        val id: String,
        val name: String,
        val industryId: String,
        val sizeBand: EmployerSizeBand,
        val city: String,
        val ageYears: Int,
        val culture: CompanyCulture,
        val health: Int = 68,
        val reputation: Int = 65
    )

    private val countryCities: Map<String, List<String>> = mapOf(
        "KE" to listOf("Nairobi", "Mombasa", "Kisumu", "Nakuru", "Eldoret"),
        "NG" to listOf("Lagos", "Abuja", "Port Harcourt", "Ibadan", "Kano"),
        "ZA" to listOf("Johannesburg", "Cape Town", "Pretoria", "Durban"),
        "EG" to listOf("Cairo", "Alexandria", "Giza", "Mansoura"),
        "US" to listOf("New York", "Austin", "Chicago", "Seattle", "Boston"),
        "CA" to listOf("Toronto", "Vancouver", "Montreal", "Ottawa"),
        "GB" to listOf("London", "Manchester", "Bristol", "Edinburgh", "Leeds"),
        "FR" to listOf("Paris", "Lyon", "Toulouse", "Nantes"),
        "DE" to listOf("Berlin", "Munich", "Hamburg", "Frankfurt"),
        "IN" to listOf("Mumbai", "Bengaluru", "Hyderabad", "Pune"),
        "JP" to listOf("Tokyo", "Osaka", "Yokohama", "Fukuoka"),
        "PH" to listOf("Manila", "Makati", "Cebu City", "Davao"),
        "ID" to listOf("Jakarta", "Surabaya", "Bandung", "Medan"),
        "BR" to listOf("São Paulo", "Rio de Janeiro", "Belo Horizonte", "Curitiba"),
        "MX" to listOf("Mexico City", "Monterrey", "Guadalajara", "Querétaro"),
        "XX" to listOf("Capital City", "Port Harbor", "Oakridge", "Northgate")
    )

    private val countryPrefixes: Map<String, List<String>> = mapOf(
        "KE" to listOf("Savanna", "Amani", "Uhuru", "Kilimani", "Karibu", "Maziwa", "Rift", "Acacia", "Kenyatta Park"),
        "NG" to listOf("Eko", "Zuma", "Nigercrest", "Mainland", "Arewa", "Vanguard Park", "Oduwa", "Ikoyi"),
        "ZA" to listOf("Protea", "Karoo", "Highveld", "Table Bay", "Jacaranda", "Ubuntu", "Drakens", "Kirsten"),
        "EG" to listOf("Nilecrest", "Heliopolis", "Alexandria Bay", "Papyrus", "Delta Dawn", "Qahirah", "Sphinxbridge"),
        "US" to listOf("Cedarbrook", "Northstar", "Heartland", "Silverline", "Redwood", "Beacon", "Crossroads", "Ironwood"),
        "CA" to listOf("Maplecrest", "Northern Arc", "Laurentian", "Pacific Rim", "Boreal", "Rideau", "Aurora Bay"),
        "GB" to listOf("Thamesbridge", "Albion", "Pennine", "Crownway", "Cotswold", "Clyde", "Meridian Oak"),
        "FR" to listOf("Lumière", "Valbonne", "Hexagone", "Belleville", "Pont-Neuf", "Clairmont", "Savoie"),
        "DE" to listOf("Rheinwerk", "Nordlicht", "Alpenkraft", "Spreefeld", "Brückner", "Elbe", "Gründach"),
        "IN" to listOf("IndusCore", "BanyanTree", "Sahyadri", "Deccan Crest", "LotusPeak", "Narmada", "Vidyut"),
        "JP" to listOf("SakuraWave", "Kuroshio", "Asahioka", "Hinode", "Shinano", "Fujimi", "Aozora"),
        "PH" to listOf("Bayani", "Sampaguita", "Bataan", "Mindoro", "Kalayaan", "Archipel", "Pasig"),
        "ID" to listOf("Nusantara", "Garudapala", "Merpati", "Cendrawasih", "Jaya Raya", "Khatulistiwa", "BatikLine"),
        "BR" to listOf("Bandeira", "Ipê Verde", "Atlântico Sul", "Planalto", "Serra Alta", "Guanabara", "Pantanal"),
        "MX" to listOf("Sierra Madre", "Cenote", "Vallemex", "Quetzal", "Bajío", "Chapultepec", "Nopal"),
        "XX" to listOf("Meridian", "Halcyon", "Northgate", "Bluewater", "Summit", "Crestline", "Cornerstone")
    )

    private val countrySuffixes: Map<String, List<String>> = mapOf(
        "KE" to listOf("Ltd", "Holdings", "EA Ltd", "Group"),
        "NG" to listOf("PLC", "Limited", "Systems", "Ventures"),
        "ZA" to listOf("(Pty) Ltd", "Holdings", "Group"),
        "EG" to listOf("S.A.E.", "Holdings", "Partners"),
        "US" to listOf("Inc.", "Corp.", "Labs", "LLC"),
        "CA" to listOf("Inc.", "Corp.", "Ltd."),
        "GB" to listOf("Ltd", "PLC", "Partners"),
        "FR" to listOf("SAS", "S.A.", "Groupe"),
        "DE" to listOf("GmbH", "AG", "Werke"),
        "IN" to listOf("Pvt. Ltd.", "Solutions", "Enterprises"),
        "JP" to listOf("K.K.", "Corp.", "Works"),
        "PH" to listOf("Inc.", "Corp.", "Holdings"),
        "ID" to listOf("Nusantara Tbk", "Jaya", "Karya"),
        "BR" to listOf("Ltda", "S.A.", "Grupo"),
        "MX" to listOf("S.A. de C.V.", "Grupo", "Servicios"),
        "XX" to listOf("Ltd", "Group", "Corp.")
    )

    private val industryRoots: Map<String, List<String>> = mapOf(
        "technology" to listOf("Cloud", "Logic", "Systems", "Data", "Signal", "Circuit", "Byte"),
        "healthcare" to listOf("MedCare", "Health", "Clinic", "BioHealth", "Wellbeing", "Diagnostics"),
        "finance" to listOf("Capital", "Trust", "Ledger", "Meridian Bank", "Treasury", "Credit"),
        "engineering_construction" to listOf("BuildWorks", "Civil", "Structures", "Infra", "Engineering"),
        "public_service" to listOf("Civic Authority", "Municipal Agency", "Public Works", "Metro Service"),
        "education_research" to listOf("Academy", "Learning", "Institute", "Scholars", "Research"),
        "legal_compliance" to listOf("Counsel", "Chambers", "Lex Partners", "Advisory"),
        "trades_utilities" to listOf("Grid", "Power", "Trades", "Utilities", "Technical Services"),
        "transport_aviation" to listOf("Freight", "Skyline Air", "Portways", "Transit", "Rail"),
        "agriculture_environment" to listOf("AgriGrow", "Harvest", "Greenfields", "Terra"),
        "hospitality_tourism" to listOf("Grand Haven", "Voyage", "Terrace", "Hospitality"),
        "media_arts" to listOf("Studio", "Press", "Broadcast", "Canvas", "Creative"),
        "retail_commerce" to listOf("Market", "Trade", "Supply", "Mercantile", "Retail"),
        "defence_security" to listOf("Civic Guard", "National Corps", "Shield"),
        "sports_fitness" to listOf("Athletics", "Club", "Arena", "Performance"),
        "science_biotech" to listOf("Genomics", "Discovery Labs", "Molecular", "Observatory")
    )

    private val sharedFlagships: Map<String, List<SharedEmployerSeed>> = mapOf(
        "KE" to listOf(
            SharedEmployerSeed("pool_ke_tech", "Kilimani Cloud Systems Ltd", "technology", EmployerSizeBand.MEDIUM, "Nairobi", 9, CompanyCulture(74, 54, 86, 62, 66, 70)),
            SharedEmployerSeed("pool_ke_health", "Nairobi Meridian Hospital", "healthcare", EmployerSizeBand.LARGE, "Nairobi", 28, CompanyCulture(64, 78, 60, 44, 76, 78)),
            SharedEmployerSeed("pool_ke_fin", "Savanna Crown Bank Ltd", "finance", EmployerSizeBand.LARGE, "Nairobi", 34, CompanyCulture(82, 72, 58, 46, 54, 80)),
            SharedEmployerSeed("pool_ke_civic", "Athi Basin Civic Authority", "public_service", EmployerSizeBand.PUBLIC_BODY, "Nairobi", 42, CompanyCulture(44, 92, 34, 78, 72, 56)),
            SharedEmployerSeed("pool_ke_agri", "Rift Highlands Harvest Ltd", "agriculture_environment", EmployerSizeBand.MEDIUM, "Nakuru", 19, CompanyCulture(52, 68, 50, 62, 74, 50)),
            SharedEmployerSeed("pool_ke_port", "Mombasa Horizon Logistics", "transport_aviation", EmployerSizeBand.LARGE, "Mombasa", 22, CompanyCulture(60, 64, 56, 48, 58, 62))
        ),
        "NG" to listOf(
            SharedEmployerSeed("pool_ng_tech", "Eko Horizon Digital PLC", "technology", EmployerSizeBand.MEDIUM, "Lagos", 8, CompanyCulture(78, 48, 88, 52, 60, 74)),
            SharedEmployerSeed("pool_ng_fin", "Zuma Atlantic Trust PLC", "finance", EmployerSizeBand.LARGE, "Lagos", 29, CompanyCulture(84, 68, 64, 40, 50, 82)),
            SharedEmployerSeed("pool_ng_health", "Victoria Crest Medical", "healthcare", EmployerSizeBand.MEDIUM, "Abuja", 17, CompanyCulture(62, 76, 58, 46, 74, 70)),
            SharedEmployerSeed("pool_ng_civic", "Abuja Federal Infrastructure", "public_service", EmployerSizeBand.PUBLIC_BODY, "Abuja", 38, CompanyCulture(48, 90, 36, 74, 64, 58)),
            SharedEmployerSeed("pool_ng_eng", "Port Harcourt Energy Works", "engineering_construction", EmployerSizeBand.LARGE, "Port Harcourt", 25, CompanyCulture(76, 62, 56, 42, 48, 66))
        ),
        "ZA" to listOf(
            SharedEmployerSeed("pool_za_tech", "Table Bay Digital (Pty) Ltd", "technology", EmployerSizeBand.MEDIUM, "Cape Town", 10, CompanyCulture(72, 58, 80, 70, 72, 70)),
            SharedEmployerSeed("pool_za_fin", "Highveld Capital Group", "finance", EmployerSizeBand.MULTINATIONAL, "Johannesburg", 41, CompanyCulture(86, 74, 62, 46, 56, 84)),
            SharedEmployerSeed("pool_za_health", "Protea Care Clinics", "healthcare", EmployerSizeBand.LARGE, "Pretoria", 23, CompanyCulture(62, 76, 56, 50, 76, 72)),
            SharedEmployerSeed("pool_za_civic", "Karoo Civic Commission", "public_service", EmployerSizeBand.PUBLIC_BODY, "Pretoria", 35, CompanyCulture(46, 90, 32, 76, 70, 54))
        ),
        "EG" to listOf(
            SharedEmployerSeed("pool_eg_tech", "Nilecrest Software S.A.E.", "technology", EmployerSizeBand.MEDIUM, "Cairo", 9, CompanyCulture(68, 56, 82, 58, 64, 68)),
            SharedEmployerSeed("pool_eg_eng", "Delta Dawn Builders S.A.E.", "engineering_construction", EmployerSizeBand.LARGE, "Giza", 31, CompanyCulture(70, 68, 54, 44, 56, 72)),
            SharedEmployerSeed("pool_eg_fin", "Heliopolis Commercial Bank", "finance", EmployerSizeBand.LARGE, "Cairo", 37, CompanyCulture(76, 74, 52, 48, 58, 76)),
            SharedEmployerSeed("pool_eg_civic", "Alexandria Port Directorate", "public_service", EmployerSizeBand.PUBLIC_BODY, "Alexandria", 48, CompanyCulture(44, 92, 30, 74, 68, 56))
        ),
        "US" to listOf(
            SharedEmployerSeed("pool_us_tech", "Redwood Circuit Labs Inc.", "technology", EmployerSizeBand.LARGE, "Seattle", 11, CompanyCulture(90, 50, 86, 48, 58, 88)),
            SharedEmployerSeed("pool_us_fin", "Beacon Harbour Capital", "finance", EmployerSizeBand.MULTINATIONAL, "New York", 46, CompanyCulture(94, 60, 62, 32, 44, 90)),
            SharedEmployerSeed("pool_us_health", "Cedarbrook Health Network", "healthcare", EmployerSizeBand.LARGE, "Boston", 33, CompanyCulture(74, 80, 58, 44, 78, 82)),
            SharedEmployerSeed("pool_us_civic", "Northstar Civic Transit", "public_service", EmployerSizeBand.PUBLIC_BODY, "Chicago", 52, CompanyCulture(56, 94, 34, 80, 76, 58)),
            SharedEmployerSeed("pool_us_media", "Crossroads Media Group", "media_arts", EmployerSizeBand.MEDIUM, "Austin", 14, CompanyCulture(66, 46, 72, 64, 54, 74))
        ),
        "CA" to listOf(
            SharedEmployerSeed("pool_ca_tech", "Boreal Cloud Corp.", "technology", EmployerSizeBand.MEDIUM, "Toronto", 10, CompanyCulture(74, 64, 80, 72, 74, 72)),
            SharedEmployerSeed("pool_ca_fin", "Laurentian Mutual Trust", "finance", EmployerSizeBand.LARGE, "Montreal", 44, CompanyCulture(76, 82, 54, 64, 72, 76)),
            SharedEmployerSeed("pool_ca_health", "Pacific Rim Care Clinics", "healthcare", EmployerSizeBand.LARGE, "Vancouver", 27, CompanyCulture(68, 84, 56, 60, 82, 74)),
            SharedEmployerSeed("pool_ca_civic", "Rideau Civic Bureau", "public_service", EmployerSizeBand.PUBLIC_BODY, "Ottawa", 55, CompanyCulture(54, 94, 36, 86, 80, 60))
        ),
        "GB" to listOf(
            SharedEmployerSeed("pool_gb_tech", "Thamesbridge Logic Ltd", "technology", EmployerSizeBand.MEDIUM, "London", 12, CompanyCulture(78, 58, 82, 66, 70, 76)),
            SharedEmployerSeed("pool_gb_fin", "Albion Square Capital PLC", "finance", EmployerSizeBand.MULTINATIONAL, "London", 54, CompanyCulture(88, 70, 60, 42, 52, 86)),
            SharedEmployerSeed("pool_gb_edu", "Pennine Academic Press", "education_research", EmployerSizeBand.MEDIUM, "Edinburgh", 39, CompanyCulture(56, 84, 54, 78, 86, 78)),
            SharedEmployerSeed("pool_gb_civic", "Crownway Public Health", "public_service", EmployerSizeBand.PUBLIC_BODY, "Manchester", 61, CompanyCulture(52, 94, 38, 74, 82, 66))
        ),
        "FR" to listOf(
            SharedEmployerSeed("pool_fr_tech", "Valbonne Signal SAS", "technology", EmployerSizeBand.MEDIUM, "Toulouse", 11, CompanyCulture(70, 68, 78, 78, 74, 74)),
            SharedEmployerSeed("pool_fr_eng", "Pont-Neuf Infrastructures S.A.", "engineering_construction", EmployerSizeBand.LARGE, "Lyon", 42, CompanyCulture(72, 76, 56, 66, 68, 76)),
            SharedEmployerSeed("pool_fr_hos", "Maison Clairmont Hospitality", "hospitality_tourism", EmployerSizeBand.LARGE, "Paris", 36, CompanyCulture(64, 70, 52, 56, 66, 82)),
            SharedEmployerSeed("pool_fr_civic", "Agence Municipale Hexagone", "public_service", EmployerSizeBand.PUBLIC_BODY, "Paris", 58, CompanyCulture(52, 95, 34, 88, 78, 62))
        ),
        "DE" to listOf(
            SharedEmployerSeed("pool_de_eng", "Rheinwerk Präzision GmbH", "engineering_construction", EmployerSizeBand.MULTINATIONAL, "Munich", 64, CompanyCulture(82, 86, 62, 68, 76, 86)),
            SharedEmployerSeed("pool_de_tech", "Spreefeld Systems AG", "technology", EmployerSizeBand.LARGE, "Berlin", 14, CompanyCulture(76, 68, 80, 74, 72, 76)),
            SharedEmployerSeed("pool_de_fin", "Elbe Sparbank AG", "finance", EmployerSizeBand.LARGE, "Frankfurt", 49, CompanyCulture(80, 84, 52, 62, 68, 78)),
            SharedEmployerSeed("pool_de_civic", "Nordlicht Stadtwerke GmbH", "public_service", EmployerSizeBand.PUBLIC_BODY, "Hamburg", 52, CompanyCulture(58, 94, 40, 84, 82, 62))
        ),
        "IN" to listOf(
            SharedEmployerSeed("pool_in_tech", "Sahyadri Cloud Solutions", "technology", EmployerSizeBand.MULTINATIONAL, "Bengaluru", 18, CompanyCulture(76, 64, 86, 48, 64, 80)),
            SharedEmployerSeed("pool_in_fin", "IndusCore Capital Pvt. Ltd.", "finance", EmployerSizeBand.LARGE, "Mumbai", 29, CompanyCulture(84, 72, 68, 40, 56, 82)),
            SharedEmployerSeed("pool_in_bio", "Deccan Crest Biotech", "science_biotech", EmployerSizeBand.LARGE, "Hyderabad", 21, CompanyCulture(70, 74, 74, 52, 74, 76)),
            SharedEmployerSeed("pool_in_civic", "Narmada Civic Rail", "public_service", EmployerSizeBand.PUBLIC_BODY, "Pune", 45, CompanyCulture(50, 94, 34, 72, 70, 62))
        ),
        "JP" to listOf(
            SharedEmployerSeed("pool_jp_eng", "Asahioka Precision K.K.", "engineering_construction", EmployerSizeBand.MULTINATIONAL, "Tokyo", 58, CompanyCulture(76, 90, 58, 40, 82, 86)),
            SharedEmployerSeed("pool_jp_tech", "Aozora Robotics K.K.", "technology", EmployerSizeBand.LARGE, "Yokohama", 21, CompanyCulture(80, 82, 74, 46, 76, 84)),
            SharedEmployerSeed("pool_jp_trn", "Kuroshio Express Works", "transport_aviation", EmployerSizeBand.LARGE, "Osaka", 47, CompanyCulture(68, 86, 48, 44, 78, 74)),
            SharedEmployerSeed("pool_jp_civic", "Shinano Municipal Office", "public_service", EmployerSizeBand.PUBLIC_BODY, "Fukuoka", 65, CompanyCulture(54, 96, 32, 64, 86, 68))
        ),
        "PH" to listOf(
            SharedEmployerSeed("pool_ph_tech", "Bayani Digital Hub Inc.", "technology", EmployerSizeBand.LARGE, "Makati", 12, CompanyCulture(70, 60, 82, 56, 66, 72)),
            SharedEmployerSeed("pool_ph_health", "Sampaguita Medical Center", "healthcare", EmployerSizeBand.LARGE, "Manila", 34, CompanyCulture(62, 78, 56, 48, 78, 76)),
            SharedEmployerSeed("pool_ph_hos", "Palawan Terrace Resorts", "hospitality_tourism", EmployerSizeBand.MEDIUM, "Cebu City", 19, CompanyCulture(56, 62, 60, 58, 70, 68)),
            SharedEmployerSeed("pool_ph_civic", "Kalayaan Port Commission", "public_service", EmployerSizeBand.PUBLIC_BODY, "Manila", 43, CompanyCulture(46, 90, 32, 74, 68, 56))
        ),
        "ID" to listOf(
            SharedEmployerSeed("pool_id_tech", "Nusantara Signal Karya", "technology", EmployerSizeBand.LARGE, "Jakarta", 10, CompanyCulture(74, 56, 86, 54, 64, 76)),
            SharedEmployerSeed("pool_id_fin", "Garudapala Bank Nusantara", "finance", EmployerSizeBand.LARGE, "Jakarta", 32, CompanyCulture(78, 76, 60, 48, 58, 78)),
            SharedEmployerSeed("pool_id_ret", "Cendrawasih Supply Jaya", "retail_commerce", EmployerSizeBand.LARGE, "Surabaya", 24, CompanyCulture(58, 68, 58, 54, 64, 60)),
            SharedEmployerSeed("pool_id_civic", "BatikLine Transit Agency", "public_service", EmployerSizeBand.PUBLIC_BODY, "Bandung", 38, CompanyCulture(46, 90, 34, 74, 68, 56))
        ),
        "BR" to listOf(
            SharedEmployerSeed("pool_br_tech", "Planalto Cloud S.A.", "technology", EmployerSizeBand.LARGE, "São Paulo", 11, CompanyCulture(76, 58, 84, 58, 64, 76)),
            SharedEmployerSeed("pool_br_fin", "Atlântico Sul Banco S.A.", "finance", EmployerSizeBand.LARGE, "São Paulo", 39, CompanyCulture(84, 72, 60, 44, 54, 80)),
            SharedEmployerSeed("pool_br_agr", "Ipê Verde Agroindústria", "agriculture_environment", EmployerSizeBand.LARGE, "Curitiba", 28, CompanyCulture(64, 74, 58, 56, 66, 66)),
            SharedEmployerSeed("pool_br_civic", "Guanabara Civic Works", "public_service", EmployerSizeBand.PUBLIC_BODY, "Rio de Janeiro", 47, CompanyCulture(48, 92, 34, 76, 64, 58))
        ),
        "MX" to listOf(
            SharedEmployerSeed("pool_mx_tech", "Quetzal Digital S.A. de C.V.", "technology", EmployerSizeBand.MEDIUM, "Mexico City", 9, CompanyCulture(72, 58, 82, 58, 64, 72)),
            SharedEmployerSeed("pool_mx_eng", "Sierra Madre Manufactura", "engineering_construction", EmployerSizeBand.LARGE, "Monterrey", 34, CompanyCulture(74, 74, 60, 48, 62, 74)),
            SharedEmployerSeed("pool_mx_fin", "Vallemex Trust Grupo", "finance", EmployerSizeBand.LARGE, "Mexico City", 31, CompanyCulture(80, 70, 56, 46, 56, 76)),
            SharedEmployerSeed("pool_mx_civic", "Bajío Civic Commission", "public_service", EmployerSizeBand.PUBLIC_BODY, "Guadalajara", 44, CompanyCulture(48, 90, 32, 74, 64, 54))
        ),
        "XX" to listOf(
            SharedEmployerSeed("pool_xx_tech", "Halcyon Logic Group", "technology", EmployerSizeBand.MEDIUM, "Capital City", 11, CompanyCulture(74, 60, 82, 62, 68, 72)),
            SharedEmployerSeed("pool_xx_health", "Cornerstone General Clinics", "healthcare", EmployerSizeBand.LARGE, "Capital City", 29, CompanyCulture(66, 78, 56, 50, 78, 74)),
            SharedEmployerSeed("pool_xx_fin", "Meridian Reserve Corp.", "finance", EmployerSizeBand.LARGE, "Port Harbor", 36, CompanyCulture(82, 72, 58, 44, 54, 78)),
            SharedEmployerSeed("pool_xx_civic", "Northgate Civic Service", "public_service", EmployerSizeBand.PUBLIC_BODY, "Northgate", 45, CompanyCulture(48, 92, 34, 78, 74, 56))
        )
    )

    /** Ensures employed saves always hold an [EmployerProfile] matching their active job/company name. */
    fun ensureEmployerInitialized(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character),
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Character {
        val job = character.career.currentJob ?: return character
        val currentId = character.career.currentEmployerId
        if (!currentId.isNullOrBlank() && character.career.employersById.containsKey(currentId)) {
            return character
        }
        val industryId = character.career.industryId
            ?: catalog.resolveLegacyPosition(job, character.countryCode)?.let { it.industry?.id ?: it.path.industryId }
            ?: "technology"
        val generated = generateEmployer(
            countryCode = character.countryCode,
            industryId = industryId,
            job = job,
            forcedName = character.career.companyName?.takeIf { it.isNotBlank() && !containsBlockedRealCompanyName(it) },
            rng = rng,
            catalog = catalog,
            allowSharedPool = false
        )
        return character.copy(
            career = character.career.copy(
                currentEmployerId = generated.id,
                companyName = generated.name,
                employersById = character.career.employersById + (generated.id to generated)
            )
        )
    }

    /**
     * Picks or creates an active [EmployerProfile] for a job offer / application:
     * - Reuses an existing unbankrupt in-country employer in the same industry (~20% if present)
     * - Pulls from the shared recurring country pool (~45% so players recognize regional flagships)
     * - Otherwise generates a fresh fictional employer
     */
    fun pickOrGenerateEmployerForJob(
        character: Character,
        job: Job,
        rng: GameRandom,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Pair<Character, EmployerProfile> {
        val industryId = catalog.resolveLegacyPosition(job, character.countryCode)
            ?.let { it.industry?.id ?: it.path.industryId }
            ?: "technology"
        val code = normalizeCountry(character.countryCode)

        val reusable = character.career.employersById.values.filter {
            !it.isBankrupt &&
                !it.hiringFrozen &&
                it.countryCode == code &&
                it.industryId == industryId
        }
        if (reusable.isNotEmpty() && rng.nextFloat() < 0.20f) {
            val picked = reusable[rng.nextInt(reusable.size)]
            return character to picked
        }

        val profile = generateEmployer(
            countryCode = code,
            industryId = industryId,
            job = job,
            forcedName = null,
            rng = rng,
            catalog = catalog,
            allowSharedPool = rng.nextFloat() < 0.45f
        )

        val finalProfile = if (character.career.employersById.containsKey(profile.id)) {
            character.career.employersById.getValue(profile.id)
        } else {
            profile
        }

        val updatedMap = character.career.employersById + (finalProfile.id to finalProfile)
        return character.copy(career = character.career.copy(employersById = updatedMap)) to finalProfile
    }

    /** Deterministic non-mutating preview for job board cards before applying. */
    fun previewEmployerForListing(
        character: Character,
        job: Job,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): EmployerProfile {
        val industryId = catalog.resolveLegacyPosition(job, character.countryCode)
            ?.let { it.industry?.id ?: it.path.industryId }
            ?: "technology"
        val deterministicSeed = abs(
            (character.birthYear * 31L) +
                character.countryCode.hashCode() * 17L +
                job.id.hashCode()
        ) + 9001L
        val previewRng = GameRandom.seeded(deterministicSeed)
        return generateEmployer(
            countryCode = normalizeCountry(character.countryCode),
            industryId = industryId,
            job = job,
            forcedName = null,
            rng = previewRng,
            catalog = catalog,
            allowSharedPool = previewRng.nextFloat() < 0.45f
        )
    }

    fun generateEmployer(
        countryCode: String,
        industryId: String,
        job: Job? = null,
        forcedName: String? = null,
        rng: GameRandom = GameRandom.seeded(101L),
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog,
        allowSharedPool: Boolean = true
    ): EmployerProfile {
        val code = normalizeCountry(countryCode)
        val industry = catalog.industryById(industryId)
        val sector = industry?.worldSector ?: WorldJobSector.SERVICES_HOSPITALITY

        if (forcedName == null && allowSharedPool) {
            val pool = sharedFlagships[code] ?: sharedFlagships.getValue("XX")
            val matching = pool.filter { it.industryId == industryId }
            val seedList = if (matching.isNotEmpty()) matching else pool
            val picked = seedList[rng.nextInt(seedList.size)]
            return EmployerProfile(
                id = picked.id,
                name = picked.name,
                industryId = industryId,
                worldSector = sector,
                sizeBand = picked.sizeBand,
                countryCode = code,
                city = picked.city,
                ageYears = picked.ageYears,
                reputation = picked.reputation,
                financialHealth = picked.health,
                culture = picked.culture.clamped(),
                benefits = buildBenefitsPackage(code, industryId, picked.sizeBand, picked.culture, rng),
                isSharedCountryPool = true
            )
        }

        val sizeBand = pickSizeBand(job, industryId, rng)
        val cities = countryCities[code] ?: listOf(CountryCatalog.flavorFor(code).majorCity)
        val city = cities[rng.nextInt(cities.size)]
        val ageYears = when (sizeBand) {
            EmployerSizeBand.MICRO -> rng.nextInt(1, 9)
            EmployerSizeBand.SMALL -> rng.nextInt(3, 18)
            EmployerSizeBand.MEDIUM -> rng.nextInt(6, 30)
            EmployerSizeBand.LARGE -> rng.nextInt(12, 55)
            EmployerSizeBand.MULTINATIONAL -> rng.nextInt(20, 85)
            EmployerSizeBand.PUBLIC_BODY -> rng.nextInt(25, 90)
        }
        val culture = generateCulture(industryId, sizeBand, rng)
        val health = (52 + sizeBand.stabilityBias / 2 + rng.nextInt(-18, 22)).coerceIn(22, 95)
        val reputation = ((culture.prestige * 0.55f + culture.ethics * 0.45f).roundToInt() + rng.nextInt(-8, 9)).coerceIn(18, 96)
        val name = forcedName ?: generateFictionalCompanyName(code, industryId, sizeBand, rng)
        val id = "emp_${code.lowercase()}_${abs(name.hashCode() * 31 + rng.nextInt(10_000))}"

        return EmployerProfile(
            id = id,
            name = name,
            industryId = industryId,
            worldSector = sector,
            sizeBand = sizeBand,
            countryCode = code,
            city = city,
            ageYears = ageYears,
            reputation = reputation,
            financialHealth = health,
            culture = culture,
            benefits = buildBenefitsPackage(code, industryId, sizeBand, culture, rng),
            isSharedCountryPool = false
        )
    }

    fun generateFictionalCompanyName(
        countryCode: String,
        industryId: String,
        sizeBand: EmployerSizeBand,
        rng: GameRandom
    ): String {
        val code = normalizeCountry(countryCode)
        val prefixes = countryPrefixes[code] ?: countryPrefixes.getValue("XX")
        val roots = industryRoots[industryId] ?: listOf("Enterprise", "Solutions", "Partners", "Group")
        val suffixes = countrySuffixes[code] ?: countrySuffixes.getValue("XX")

        repeat(6) {
            val prefix = prefixes[rng.nextInt(prefixes.size)]
            val root = roots[rng.nextInt(roots.size)]
            val suffix = suffixes[rng.nextInt(suffixes.size)]
            val raw = when {
                sizeBand == EmployerSizeBand.PUBLIC_BODY -> "$prefix Civic Authority"
                rng.nextFloat() < 0.72f -> "$prefix $root $suffix"
                else -> "$prefix $root"
            }.trim()
            if (!containsBlockedRealCompanyName(raw)) {
                return raw
            }
        }
        return "${prefixes.first()} Meridian ${suffixes.first()}"
    }

    /** Builds country-appropriate statutory & competitive benefits tailored by size & culture. */
    fun buildBenefitsPackage(
        countryCode: String,
        industryId: String,
        sizeBand: EmployerSizeBand,
        culture: CompanyCulture,
        rng: GameRandom = GameRandom.seeded(7L)
    ): BenefitsPackage {
        val code = normalizeCountry(countryCode)
        val baseLeave = when (code) {
            "FR", "DE" -> 27
            "GB", "BR" -> 25
            "CA", "ZA" -> 20
            "KE", "NG", "EG", "IN", "ID", "PH", "MX", "JP" -> 18
            "US" -> 13
            else -> 20
        }
        val baseParentalWeeks = when (code) {
            "DE", "FR", "GB", "CA" -> 18
            "BR", "JP" -> 16
            "KE", "ZA", "NG", "IN", "EG", "MX", "PH", "ID" -> 12
            "US" -> 6
            else -> 12
        }
        val basePension = when (code) {
            "DE", "FR", "GB", "ZA", "KE", "NG" -> 6
            "US", "CA", "BR", "MX" -> 4
            else -> 5
        }

        val leaveBonus = ((culture.workLife - 50) / 14) + when (sizeBand) {
            EmployerSizeBand.MULTINATIONAL, EmployerSizeBand.PUBLIC_BODY -> 3
            EmployerSizeBand.LARGE -> 2
            EmployerSizeBand.MICRO -> -2
            else -> 0
        }
        val paidLeaveDays = (baseLeave + leaveBonus).coerceIn(10, 35)
        val parentalWeeks = (baseParentalWeeks + ((culture.workLife - 50) / 16) +
            if (sizeBand == EmployerSizeBand.PUBLIC_BODY || sizeBand == EmployerSizeBand.MULTINATIONAL) 4 else 0
            ).coerceIn(2, 28)
        val pensionMatchPct = (basePension + ((culture.stability - 50) / 20) +
            if (sizeBand == EmployerSizeBand.MICRO) -2 else 1).coerceIn(0, 14)

        val healthCover = when {
            sizeBand == EmployerSizeBand.MICRO && culture.pay < 45 -> if (code == "US") HealthCoverTier.NONE else HealthCoverTier.BASIC
            sizeBand in setOf(EmployerSizeBand.LARGE, EmployerSizeBand.MULTINATIONAL) && culture.pay >= 60 -> HealthCoverTier.COMPREHENSIVE
            sizeBand == EmployerSizeBand.PUBLIC_BODY || sizeBand == EmployerSizeBand.MEDIUM -> HealthCoverTier.STANDARD
            else -> HealthCoverTier.BASIC
        }

        val remotePolicy = when {
            industryId in setOf("healthcare", "trades_utilities", "engineering_construction", "agriculture_environment", "hospitality_tourism", "defence_security", "transport_aviation") -> RemotePolicy.ON_SITE
            industryId == "technology" && culture.workLife >= 65 -> if (rng.nextFloat() < 0.55f) RemotePolicy.REMOTE else RemotePolicy.HYBRID
            culture.workLife >= 70 && sizeBand != EmployerSizeBand.PUBLIC_BODY -> RemotePolicy.HYBRID
            culture.workLife >= 52 && industryId in setOf("finance", "legal_compliance", "media_arts", "education_research") -> RemotePolicy.HYBRID
            else -> RemotePolicy.ON_SITE
        }

        val regionalAllowanceFactor = when (code) {
            "KE", "NG", "IN", "EG", "ID", "PH", "JP" -> 1.25f
            "BR", "MX", "ZA", "FR", "DE" -> 1.0f
            else -> 0.55f
        }
        val sizeFactor = when (sizeBand) {
            EmployerSizeBand.MICRO -> 0.3f
            EmployerSizeBand.SMALL -> 0.6f
            EmployerSizeBand.MEDIUM -> 1.0f
            EmployerSizeBand.LARGE -> 1.35f
            EmployerSizeBand.MULTINATIONAL -> 1.6f
            EmployerSizeBand.PUBLIC_BODY -> 1.15f
        }
        val combinedFactor = regionalAllowanceFactor * sizeFactor * (0.75f + culture.pay / 200f)

        val housingKenya = if (sizeBand == EmployerSizeBand.MICRO && culture.pay < 50) 0
        else (48_000f * combinedFactor).roundToInt().coerceIn(0, 240_000)
        val transportKenya = if (remotePolicy == RemotePolicy.REMOTE) 0
        else (28_000f * combinedFactor).roundToInt().coerceIn(0, 120_000)
        val mealKenya = (22_000f * combinedFactor).roundToInt().coerceIn(0, 96_000)
        val trainingKenya = (15_000f * (0.5f + culture.growth / 100f) * sizeFactor).roundToInt().coerceIn(6_000, 150_000)

        val bonusStyle = when {
            sizeBand == EmployerSizeBand.PUBLIC_BODY -> BonusStyle.FLAT_ANNUAL
            industryId == "technology" && culture.growth >= 68 && sizeBand in setOf(EmployerSizeBand.SMALL, EmployerSizeBand.MEDIUM, EmployerSizeBand.LARGE) -> BonusStyle.EQUITY_HEAVY
            culture.pay >= 72 -> BonusStyle.PERFORMANCE_TIED
            culture.ethics >= 70 && culture.workLife >= 60 -> BonusStyle.PROFIT_SHARE
            culture.pay < 42 && sizeBand == EmployerSizeBand.MICRO -> BonusStyle.NONE
            else -> BonusStyle.FLAT_ANNUAL
        }

        return BenefitsPackage(
            healthCover = healthCover,
            pensionMatchPct = pensionMatchPct,
            paidLeaveDays = paidLeaveDays,
            parentalLeaveWeeks = parentalWeeks,
            remotePolicy = remotePolicy,
            housingAllowanceKenya = housingKenya,
            transportAllowanceKenya = transportKenya,
            mealAllowanceKenya = mealKenya,
            bonusStyle = bonusStyle,
            trainingBudgetKenya = trainingKenya
        )
    }

    /** Pay culture (plus financial distress discount) multiplier for salary offers and raises. */
    fun salaryMultiplier(employer: EmployerProfile?): Float {
        if (employer == null) return 1.0f
        val cultureDelta = (employer.culture.pay - 50) * 0.0036f // ~0.82 .. 1.18
        val distressPenalty = if (employer.financialHealth < 30) -0.06f else 0f
        return (1.0f + cultureDelta + distressPenalty).coerceIn(0.82f, 1.22f)
    }

    /** High work-life + remote policies cut burnout pressure; low work-life amplifies it. */
    fun burnoutMultiplier(employer: EmployerProfile?): Float {
        if (employer == null) return 1.0f
        val workLifeFactor = 1.0f - ((employer.culture.workLife - 50) * 0.0065f) // ~0.68 .. 1.32
        val remoteBonus = when (employer.benefits.remotePolicy) {
            RemotePolicy.REMOTE -> -0.10f
            RemotePolicy.HYBRID -> -0.04f
            RemotePolicy.ON_SITE -> 0f
        }
        return (workLifeFactor + remoteBonus).coerceIn(0.62f, 1.38f)
    }

    /** High growth culture + training budget accelerates competency and XP gains. */
    fun competencyGrowthMultiplier(employer: EmployerProfile?): Float {
        if (employer == null) return 1.0f
        val growthBonus = (employer.culture.growth - 50) * 0.0045f // ~0.78 .. 1.22
        val trainingLift = if (employer.benefits.trainingBudgetKenya >= 45_000) 0.06f else 0f
        return (1.0f + growthBonus + trainingLift).coerceIn(0.82f, 1.30f)
    }

    /** High stability lowers layoff odds; financial distress or low stability spikes it. */
    fun layoffRiskMultiplier(employer: EmployerProfile?): Float {
        if (employer == null) return 1.0f
        val stabilityFactor = 1.0f - ((employer.culture.stability - 50) * 0.009f) // ~0.55 .. 1.45
        val healthFactor = when {
            employer.financialHealth < 25 -> 1.65f
            employer.financialHealth < 40 -> 1.30f
            employer.financialHealth >= 80 -> 0.78f
            else -> 1.0f
        }
        val publicShield = if (employer.sizeBand == EmployerSizeBand.PUBLIC_BODY) 0.45f else 1.0f
        return (stabilityFactor * healthFactor * publicShield).coerceIn(0.28f, 2.40f)
    }

    /** Low ethics increases corporate scandal and workplace dilemma frequency. */
    fun dilemmaRiskMultiplier(employer: EmployerProfile?): Float {
        if (employer == null) return 1.0f
        val ethicsDelta = (50 - employer.culture.ethics) * 0.015f
        return (1.0f + ethicsDelta).coerceIn(0.55f, 1.90f)
    }

    /**
     * Yearly employer lifecycle tick:
     * - Ages all known employers and shifts financial health using [EconomicClimate] + [WorldModifierProvider]
     * - Accrues equity units at growth/equity employers
     * - Updates hiringFreeze / raiseFreeze counters
     * - Evaluates corporate events (bankruptcy, acquisition, IPO, scandal, restructuring, merger, relocation, new CEO)
     */
    fun tickEmployersYear(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character),
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog,
        worldModifierProvider: WorldModifierProvider = DefaultWorldModifierProvider,
        triggerCorporateEvents: Boolean = true
    ): Pair<Character, CorporateEventOutcome?> {
        var working = ensureEmployerInitialized(character, rng, catalog)
        if (working.career.employersById.isEmpty()) return working to null

        val worldModifiers = worldModifierProvider.modifiersFor(working)
        val climateDelta = when (working.economicState.climate) {
            EconomicClimate.BOOM -> 6
            EconomicClimate.STEADY -> 1
            EconomicClimate.INFLATION_SURGE -> -3
            EconomicClimate.RECESSION -> -9
        }

        val updatedMap = working.career.employersById.mapValues { (_, emp) ->
            if (emp.isBankrupt) {
                emp.copy(ageYears = emp.ageYears + 1, hiringFrozen = true, financialHealth = 0)
            } else {
                val sectorDelta = (worldModifiers.sectorBias(emp.worldSector) * 14f).roundToInt()
                val stabilityAnchor = (emp.culture.stability - 50) / 14
                val drift = climateDelta + sectorDelta + stabilityAnchor + rng.nextInt(-4, 5)
                val newHealth = (emp.financialHealth + drift).coerceIn(4, 100)
                val frozen = newHealth < 34 ||
                    (working.economicState.climate == EconomicClimate.RECESSION && newHealth < 46)
                val repDrift = if (newHealth >= 75) 1 else if (newHealth < 30) -2 else 0
                emp.copy(
                    ageYears = emp.ageYears + 1,
                    financialHealth = newHealth,
                    reputation = (emp.reputation + repDrift).coerceIn(10, 100),
                    hiringFrozen = frozen
                )
            }
        }

        val activeId = working.career.currentEmployerId
        val activeEmployer = activeId?.let { updatedMap[it] }
        val equityGain = if (working.career.currentJob != null && activeEmployer != null && !activeEmployer.isBankrupt) {
            when {
                activeEmployer.benefits.bonusStyle == BonusStyle.EQUITY_HEAVY -> 2
                activeEmployer.culture.growth >= 70 && activeEmployer.sizeBand != EmployerSizeBand.PUBLIC_BODY -> 1
                else -> 0
            }
        } else 0

        val nextFreeze = (working.career.annualRaiseFreezeYears - 1).coerceAtLeast(0).let { base ->
            if (working.economicState.climate == EconomicClimate.RECESSION && activeEmployer?.hiringFrozen == true) {
                maxOf(base, 1)
            } else {
                base
            }
        }

        working = working.copy(
            career = working.career.copy(
                employersById = updatedMap,
                employerEquityUnits = working.career.employerEquityUnits + equityGain,
                annualRaiseFreezeYears = nextFreeze
            )
        )

        if (!triggerCorporateEvents || activeEmployer == null || working.career.currentJob == null) {
            return working to null
        }

        val eventType = rollCorporateEventForActiveEmployer(working, activeEmployer, rng) ?: return working to null
        return applyCorporateEvent(working, activeEmployer.id, eventType, rng)
    }

    /** Evaluates and applies a corporate shock during [GameEngine] life-year progression. */
    fun evaluateActiveEmployerCorporateEvent(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Pair<Character, CorporateEventOutcome?> {
        if (character.career.currentJob == null) return character to null
        val activeId = character.career.currentEmployerId ?: return character to null
        val activeEmployer = character.career.employersById[activeId] ?: return character to null
        val eventType = rollCorporateEventForActiveEmployer(character, activeEmployer, rng) ?: return character to null
        return applyCorporateEvent(character, activeEmployer.id, eventType, rng)
    }

    fun buildCorporateLifeEvent(character: Character, outcome: CorporateEventOutcome): LifeEvent = LifeEvent(
        id = "career_corp_${outcome.eventType.name.lowercase()}",
        minAge = character.age,
        maxAge = character.age,
        text = outcome.headline,
        choices = listOf(
            EventChoice(
                label = if (outcome.playerLaidOff) "Start scanning the job market" else "Note the development",
                resultText = outcome.headline
            ),
            EventChoice(
                label = "Update your career plan",
                statEffects = mapOf("smarts" to 1),
                resultText = "You noted the lessons from this shake-up at ${outcome.employerName}."
            )
        ),
        tags = listOf("career", "employer", "one_time")
    )

    /** Executes a specific [CorporateEventType] on [employerId] cleanly end to end. */
    fun applyCorporateEvent(
        character: Character,
        employerId: String,
        eventType: CorporateEventType,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Pair<Character, CorporateEventOutcome> {
        val employer = character.career.employersById[employerId]
            ?: error("Unknown employerId '$employerId' in CareerState.employersById")
        val currentYear = character.birthYear + character.age
        val isPlayerHere = character.career.currentEmployerId == employerId && character.career.currentJob != null
        val jobTitle = character.career.currentJob?.title ?: "Employee"
        val baseSalary = character.career.currentJob?.baseSalary ?: 0

        var updatedEmployer = employer
        var playerLaidOff = false
        var equityCash = 0
        var severanceCash = 0
        var benefitCut = false
        var happinessDelta = 0
        var stressDelta = 0f

        val headline = when (eventType) {
            CorporateEventType.BANKRUPTCY -> {
                updatedEmployer = employer.copy(
                    financialHealth = 0,
                    reputation = (employer.reputation - 25).coerceAtLeast(5),
                    hiringFrozen = true,
                    isBankrupt = true,
                    lastCorporateEvent = CorporateEventType.BANKRUPTCY,
                    lastCorporateEventYear = currentYear
                )
                if (isPlayerHere) {
                    playerLaidOff = true
                    severanceCash = (baseSalary * 0.08f).roundToInt().coerceAtLeast(
                        EconomyScaler.scaleAmount(18_000, character.countryCode)
                    )
                    happinessDelta = -14
                    "${employer.name} collapsed into bankruptcy; positions terminated with ${formatMoney(severanceCash, character.countryCode)} estate payout."
                } else {
                    "${employer.name} filed for bankruptcy and closed operations."
                }
            }

            CorporateEventType.ACQUISITION -> {
                val acquirer = generateFictionalCompanyName(employer.countryCode, employer.industryId, EmployerSizeBand.MULTINATIONAL, rng)
                val newBand = when (employer.sizeBand) {
                    EmployerSizeBand.MICRO -> EmployerSizeBand.MEDIUM
                    EmployerSizeBand.SMALL -> EmployerSizeBand.MEDIUM
                    EmployerSizeBand.MEDIUM -> EmployerSizeBand.LARGE
                    else -> employer.sizeBand
                }
                val newCulture = employer.culture.copy(
                    stability = employer.culture.stability + 8,
                    pay = employer.culture.pay + 6,
                    workLife = employer.culture.workLife - 7,
                    prestige = employer.culture.prestige + 6
                ).clamped()
                updatedEmployer = employer.copy(
                    sizeBand = newBand,
                    acquiredByName = acquirer,
                    financialHealth = (employer.financialHealth + 14).coerceIn(20, 98),
                    reputation = (employer.reputation + 5).coerceIn(15, 98),
                    culture = newCulture,
                    lastCorporateEvent = CorporateEventType.ACQUISITION,
                    lastCorporateEventYear = currentYear
                )
                if (isPlayerHere) {
                    val units = character.career.employerEquityUnits
                    equityCash = if (units > 0) {
                        EconomyScaler.scaleAmount(units * 45_000, character.countryCode)
                    } else {
                        EconomyScaler.scaleAmount(25_000, character.countryCode)
                    }
                    playerLaidOff = rng.nextFloat() < 0.08f
                    if (playerLaidOff) {
                        severanceCash = (baseSalary * 0.20f).roundToInt()
                    }
                    stressDelta = 5f
                    "$acquirer acquired ${employer.name}. Payout: ${formatMoney(equityCash, character.countryCode)}."
                } else {
                    "$acquirer acquired ${employer.name}."
                }
            }

            CorporateEventType.IPO -> {
                val newBand = if (employer.sizeBand.ordinal < EmployerSizeBand.LARGE.ordinal) EmployerSizeBand.LARGE else employer.sizeBand
                val newCulture = employer.culture.copy(
                    pay = employer.culture.pay + 8,
                    stability = employer.culture.stability + 6,
                    workLife = employer.culture.workLife - 4,
                    prestige = employer.culture.prestige + 10
                ).clamped()
                updatedEmployer = employer.copy(
                    sizeBand = newBand,
                    ipoCompleted = true,
                    financialHealth = (employer.financialHealth + 16).coerceAtMost(99),
                    reputation = (employer.reputation + 12).coerceAtMost(99),
                    hiringFrozen = false,
                    culture = newCulture,
                    lastCorporateEvent = CorporateEventType.IPO,
                    lastCorporateEventYear = currentYear
                )
                if (isPlayerHere) {
                    val units = maxOf(1, character.career.employerEquityUnits)
                    equityCash = EconomyScaler.scaleAmount(units * 85_000, character.countryCode)
                    happinessDelta = 8
                    "${employer.name} went public! Equity windfall: ${formatMoney(equityCash, character.countryCode)}."
                } else {
                    "${employer.name} completed a public listing."
                }
            }

            CorporateEventType.MERGER -> {
                val newBand = if (employer.sizeBand.ordinal < EmployerSizeBand.LARGE.ordinal) EmployerSizeBand.LARGE else employer.sizeBand
                updatedEmployer = employer.copy(
                    sizeBand = newBand,
                    financialHealth = (employer.financialHealth + 6).coerceIn(20, 96),
                    reputation = (employer.reputation + 4).coerceIn(15, 96),
                    lastCorporateEvent = CorporateEventType.MERGER,
                    lastCorporateEventYear = currentYear
                )
                if (isPlayerHere && rng.nextFloat() < 0.08f) {
                    playerLaidOff = true
                    severanceCash = (baseSalary * 0.16f).roundToInt()
                    happinessDelta = -8
                    "${employer.name} merged with a rival; your role was cut in overlap restructuring."
                } else {
                    stressDelta = 3f
                    "${employer.name} completed a strategic merger."
                }
            }

            CorporateEventType.RESTRUCTURING -> {
                benefitCut = true
                val trimmedBenefits = employer.benefits.copy(
                    housingAllowanceKenya = (employer.benefits.housingAllowanceKenya * 0.75f).roundToInt(),
                    transportAllowanceKenya = (employer.benefits.transportAllowanceKenya * 0.75f).roundToInt(),
                    trainingBudgetKenya = (employer.benefits.trainingBudgetKenya * 0.65f).roundToInt()
                )
                updatedEmployer = employer.copy(
                    hiringFrozen = true,
                    reputation = (employer.reputation - 5).coerceAtLeast(15),
                    benefits = trimmedBenefits,
                    lastCorporateEvent = CorporateEventType.RESTRUCTURING,
                    lastCorporateEventYear = currentYear
                )
                if (isPlayerHere && rng.nextFloat() < 0.15f * layoffRiskMultiplier(updatedEmployer).coerceAtMost(1.8f)) {
                    playerLaidOff = true
                    severanceCash = (baseSalary * 0.15f).roundToInt()
                    happinessDelta = -10
                    "${employer.name} restructured; allowances were trimmed and your role was eliminated."
                } else {
                    happinessDelta = -3
                    stressDelta = 6f
                    "${employer.name} entered restructuring: raises frozen and allowances reduced."
                }
            }

            CorporateEventType.SCANDAL -> {
                val newCulture = employer.culture.copy(
                    ethics = (employer.culture.ethics - 10).coerceAtLeast(5),
                    stability = (employer.culture.stability - 6).coerceAtLeast(10),
                    prestige = (employer.culture.prestige - 10).coerceAtLeast(10)
                ).clamped()
                updatedEmployer = employer.copy(
                    reputation = (employer.reputation - 16).coerceAtLeast(8),
                    financialHealth = (employer.financialHealth - 10).coerceAtLeast(8),
                    culture = newCulture,
                    lastCorporateEvent = CorporateEventType.SCANDAL,
                    lastCorporateEventYear = currentYear
                )
                if (isPlayerHere) {
                    happinessDelta = -4
                    stressDelta = 5f
                }
                "${employer.name} was rocked by an ethics scandal, hitting company reputation."
            }

            CorporateEventType.RELOCATION -> {
                val code = normalizeCountry(employer.countryCode)
                val cities = countryCities[code]?.filter { it != employer.city }.orEmpty()
                val newCity = if (cities.isNotEmpty()) cities[rng.nextInt(cities.size)] else employer.city
                val tightenedPolicy = when (employer.benefits.remotePolicy) {
                    RemotePolicy.REMOTE -> RemotePolicy.HYBRID
                    RemotePolicy.HYBRID -> RemotePolicy.ON_SITE
                    RemotePolicy.ON_SITE -> RemotePolicy.ON_SITE
                }
                updatedEmployer = employer.copy(
                    city = newCity,
                    benefits = employer.benefits.copy(remotePolicy = tightenedPolicy),
                    lastCorporateEvent = CorporateEventType.RELOCATION,
                    lastCorporateEventYear = currentYear
                )
                if (isPlayerHere) {
                    happinessDelta = -2
                    stressDelta = 4f
                }
                "${employer.name} relocated operations to $newCity and tightened attendance policy."
            }

            CorporateEventType.NEW_CEO -> {
                val growthTurn = rng.nextBoolean()
                val newCulture = if (growthTurn) {
                    employer.culture.copy(
                        growth = employer.culture.growth + 8,
                        pay = employer.culture.pay + 4,
                        workLife = employer.culture.workLife - 5
                    )
                } else {
                    employer.culture.copy(
                        stability = employer.culture.stability + 8,
                        ethics = employer.culture.ethics + 6,
                        workLife = employer.culture.workLife + 6
                    )
                }.clamped()
                updatedEmployer = employer.copy(
                    financialHealth = (employer.financialHealth + 6).coerceAtMost(98),
                    reputation = (employer.reputation + 4).coerceAtMost(98),
                    culture = newCulture,
                    lastCorporateEvent = CorporateEventType.NEW_CEO,
                    lastCorporateEventYear = currentYear
                )
                "${employer.name} appointed a new CEO, reshaping workplace priorities."
            }
        }

        updatedEmployer = updatedEmployer.copy(lastCorporateEventSummary = headline)

        val nextEmployersMap = character.career.employersById + (updatedEmployer.id to updatedEmployer)
        var nextCareer = character.career.copy(
            employersById = nextEmployersMap,
            lastCorporateEventNote = headline,
            annualRaiseFreezeYears = if (eventType == CorporateEventType.RESTRUCTURING) {
                maxOf(character.career.annualRaiseFreezeYears, 1)
            } else {
                character.career.annualRaiseFreezeYears
            },
            employerEquityCashoutTotal = character.career.employerEquityCashoutTotal + equityCash,
            employerEquityUnits = when {
                eventType == CorporateEventType.IPO || eventType == CorporateEventType.ACQUISITION || playerLaidOff -> 0
                else -> character.career.employerEquityUnits
            },
            stress = (character.career.stress + stressDelta).coerceIn(0f, 100f)
        )

        if (isPlayerHere && playerLaidOff) {
            nextCareer = nextCareer.copy(
                currentJob = null,
                yearsAtCurrentJob = 0,
                jobHistory = nextCareer.jobHistory + jobTitle,
                companyName = null,
                currentEmployerId = null,
                industryId = null,
                pathId = null,
                roleId = null,
                branchId = null,
                preferredBranchId = null,
                unlockedBranchIds = emptyList(),
                roleXp = 0,
                performance = 50f,
                stress = 20f,
                bossRelationship = 0,
                colleagueRelationships = emptyMap(),
                workplaceRoster = emptyList(),
                isDeployed = false,
                pendingDeployment = false,
                employerEquityUnits = 0,
                annualRaiseFreezeYears = 0
            )
        }

        val nextCharacter = character.copy(
            career = nextCareer,
            stats = character.stats.copy(
                money = character.stats.money + equityCash + severanceCash,
                happiness = clampStat(character.stats.happiness + happinessDelta)
            ),
            eventLog = EventLogCap.prepend(character.eventLog, headline)
        )

        return nextCharacter to CorporateEventOutcome(
            eventType = eventType,
            employerId = updatedEmployer.id,
            employerName = updatedEmployer.name,
            headline = headline,
            playerLaidOff = playerLaidOff,
            equityWindfallCash = equityCash,
            severanceCash = severanceCash,
            benefitCutApplied = benefitCut
        )
    }

    private fun rollCorporateEventForActiveEmployer(
        character: Character,
        employer: EmployerProfile,
        rng: GameRandom
    ): CorporateEventType? {
        if (employer.isBankrupt) return null
        val isPublic = employer.sizeBand == EmployerSizeBand.PUBLIC_BODY

        if (!isPublic && employer.financialHealth <= 12) {
            return CorporateEventType.BANKRUPTCY
        }
        if (!isPublic && employer.financialHealth <= 20 &&
            character.economicState.climate == EconomicClimate.RECESSION &&
            rng.nextFloat() < 0.35f
        ) {
            return CorporateEventType.BANKRUPTCY
        }

        if (!isPublic &&
            !employer.ipoCompleted &&
            employer.sizeBand in setOf(EmployerSizeBand.MEDIUM, EmployerSizeBand.LARGE) &&
            employer.industryId in setOf("technology", "finance", "healthcare", "science_biotech") &&
            employer.financialHealth >= 82 &&
            employer.culture.growth >= 66 &&
            rng.nextFloat() < 0.14f
        ) {
            return CorporateEventType.IPO
        }

        val scandalChance = when {
            employer.culture.ethics < 35 -> 0.12f
            employer.culture.ethics < 50 -> 0.05f
            else -> 0.015f
        }
        if (rng.nextFloat() < scandalChance) {
            return CorporateEventType.SCANDAL
        }

        val restructuringChance = if (employer.financialHealth < 40 || character.economicState.climate == EconomicClimate.RECESSION) 0.14f else 0.03f
        if (rng.nextFloat() < restructuringChance) {
            return CorporateEventType.RESTRUCTURING
        }

        if (!isPublic && employer.sizeBand in setOf(EmployerSizeBand.MICRO, EmployerSizeBand.SMALL, EmployerSizeBand.MEDIUM) &&
            employer.reputation >= 55 &&
            rng.nextFloat() < 0.055f
        ) {
            return CorporateEventType.ACQUISITION
        }

        if (!isPublic && rng.nextFloat() < 0.035f) {
            return if (rng.nextBoolean()) CorporateEventType.MERGER else CorporateEventType.NEW_CEO
        }
        if (rng.nextFloat() < 0.025f) {
            return CorporateEventType.RELOCATION
        }
        return null
    }

    private fun pickSizeBand(job: Job?, industryId: String, rng: GameRandom): EmployerSizeBand {
        if (industryId == "public_service" || industryId == "defence_security") {
            return EmployerSizeBand.PUBLIC_BODY
        }
        val roll = rng.nextFloat()
        return when {
            job?.level ?: 1 >= 4 -> when {
                roll < 0.35f -> EmployerSizeBand.MULTINATIONAL
                roll < 0.75f -> EmployerSizeBand.LARGE
                else -> EmployerSizeBand.MEDIUM
            }
            industryId == "agriculture_environment" || industryId == "trades_utilities" -> when {
                roll < 0.25f -> EmployerSizeBand.MICRO
                roll < 0.65f -> EmployerSizeBand.SMALL
                else -> EmployerSizeBand.MEDIUM
            }
            else -> when {
                roll < 0.12f -> EmployerSizeBand.MICRO
                roll < 0.32f -> EmployerSizeBand.SMALL
                roll < 0.62f -> EmployerSizeBand.MEDIUM
                roll < 0.85f -> EmployerSizeBand.LARGE
                else -> EmployerSizeBand.MULTINATIONAL
            }
        }
    }

    private fun generateCulture(industryId: String, sizeBand: EmployerSizeBand, rng: GameRandom): CompanyCulture {
        fun jitter(base: Int, spread: Int = 18): Int = (base + rng.nextInt(-spread, spread + 1)).coerceIn(15, 96)
        return when (sizeBand) {
            EmployerSizeBand.PUBLIC_BODY -> CompanyCulture(
                pay = jitter(46, 12),
                stability = jitter(88, 8),
                growth = jitter(36, 14),
                workLife = jitter(76, 14),
                ethics = jitter(74, 14),
                prestige = jitter(58, 16)
            )
            EmployerSizeBand.MICRO, EmployerSizeBand.SMALL -> CompanyCulture(
                pay = jitter(if (industryId == "technology") 64 else 52, 18),
                stability = jitter(44, 16),
                growth = jitter(72, 18),
                workLife = jitter(60, 20),
                ethics = jitter(62, 18),
                prestige = jitter(48, 16)
            )
            EmployerSizeBand.MULTINATIONAL -> CompanyCulture(
                pay = jitter(78, 14),
                stability = jitter(74, 12),
                growth = jitter(64, 16),
                workLife = jitter(46, 18),
                ethics = jitter(56, 20),
                prestige = jitter(84, 12)
            )
            else -> CompanyCulture(
                pay = jitter(if (industryId in setOf("finance", "technology", "legal_compliance")) 72 else 58, 18),
                stability = jitter(64, 16),
                growth = jitter(60, 18),
                workLife = jitter(54, 18),
                ethics = jitter(60, 20),
                prestige = jitter(64, 16)
            )
        }.clamped()
    }

    private fun normalizeCountry(code: String): String =
        code.uppercase().takeIf { it in countryCities } ?: "XX"
}
