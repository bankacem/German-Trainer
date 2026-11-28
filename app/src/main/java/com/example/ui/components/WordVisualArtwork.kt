package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Signpost
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class WordVisualSpec(
    val conceptKey: String,
    val primaryIcon: ImageVector,
    val accentIcon: ImageVector? = null,
    val bgStart: Color,
    val bgEnd: Color,
    val iconTint: Color,
    val borderTint: Color,
    val badgeLabel: String? = null
)

private val PaletteSky = Triple(Color(0xFFE0F2FE), Color(0xFFBAE6FD), Color(0xFF0369A1))
private val PaletteAmber = Triple(Color(0xFFFEF3C7), Color(0xFFFDE68A), Color(0xFFB45309))
private val PaletteEmerald = Triple(Color(0xFFD1FAE5), Color(0xFFA7F3D0), Color(0xFF047857))
private val PaletteIndigo = Triple(Color(0xFFE0E7FF), Color(0xFFC7D2FE), Color(0xFF3730A3))
private val PaletteRose = Triple(Color(0xFFFFE4E6), Color(0xFFFECDD3), Color(0xFFBE123C))
private val PaletteTeal = Triple(Color(0xFFCCFBF1), Color(0xFF99F6E4), Color(0xFF0F766E))
private val PaletteViolet = Triple(Color(0xFFEDE9FE), Color(0xFFDDD6FE), Color(0xFF6D28D9))
private val PaletteOrange = Triple(Color(0xFFFFEDD5), Color(0xFFFED7AA), Color(0xFFC2410C))

private data class SemanticRule(
    val conceptKey: String,
    val keywords: List<String>,
    val icon: ImageVector,
    val accentIcon: ImageVector? = null,
    val palette: Triple<Color, Color, Color>,
    val badgeLabel: String? = null
)

private val SEMANTIC_RULES: List<SemanticRule> = listOf(
    // Transport & Vehicles
    SemanticRule("lkw_truck", listOf("lkw", "lastwagen", "lieferung", "spedition", "ladung", "palette", "rampe", "auflieger", "spanngurt", "lieferschein", "fahrtenschreiber", "maut", "raststätte", "tanken", "zoll", "nachtfahrt", "warnweste", "abfahrtskontrolle"), Icons.Rounded.LocalShipping, Icons.Rounded.Signpost, PaletteOrange),
    SemanticRule("bus", listOf("bus", "haltestelle", "abfahrt", "linie"), Icons.Rounded.DirectionsBus, Icons.Rounded.Schedule, PaletteAmber),
    SemanticRule("train", listOf("zug", "bahn", "bahnhof", "gleis", "s-bahn", "u-bahn", "umsteigen", "verspätung", "anschluss"), Icons.Rounded.Train, Icons.Rounded.Signpost, PaletteSky),
    SemanticRule("car", listOf("auto", "fahrer", "führerschein", "parkplatz", "verkehr", "ampel", "fahren", "stau", "umleitung"), Icons.Rounded.DirectionsCar, Icons.Rounded.Explore, PaletteIndigo),
    SemanticRule("bike", listOf("fahrrad", "radweg", "radfahren"), Icons.Rounded.DirectionsBike, null, PaletteEmerald),
    SemanticRule("flight", listOf("flug", "flugzeug", "flughafen", "abflug", "fliegen", "urlaubsreise"), Icons.Rounded.Flight, Icons.Rounded.Public, PaletteSky),
    SemanticRule("luggage", listOf("gepäck", "koffer", "rucksack", "tasche"), Icons.Rounded.Luggage, null, PaletteAmber),
    SemanticRule("ticket", listOf("fahrkarte", "ticket", "ausweis", "reisepass", "visum", "bescheinigung", "formular"), Icons.Rounded.Badge, Icons.Rounded.Description, PaletteIndigo),
    SemanticRule("map_city", listOf("stadt", "straße", "weg", "zentrum", "richtung", "karte", "stadtplan", "ort", "land", "nachbarschaft"), Icons.Rounded.LocationCity, Icons.Rounded.Map, PaletteTeal),

    // Water & Drinks
    SemanticRule("water", listOf("wasser", "trinken", "durst", "glas", "flasche", "saft"), Icons.Rounded.WaterDrop, Icons.Rounded.LocalDrink, PaletteSky),
    SemanticRule("coffee", listOf("kaffee", "café", "espresso", "frühstück"), Icons.Rounded.Coffee, null, PaletteAmber),
    SemanticRule("tea", listOf("tee", "minztee", "tasse"), Icons.Rounded.LocalCafe, Icons.Rounded.Eco, PaletteEmerald),
    SemanticRule("milk", listOf("milch", "käse", "butter", "joghurt"), Icons.Rounded.LocalDrink, null, PaletteSky),

    // Food & Kitchen
    SemanticRule("bread", listOf("brot", "brötchen", "bäcker", "bäckerei", "kuchen", "mehl"), Icons.Rounded.BakeryDining, null, PaletteAmber),
    SemanticRule("apple_fruit", listOf("apfel", "obst", "frucht", "banane", "orange", "birne"), Icons.Rounded.Eco, Icons.Rounded.Restaurant, PaletteRose),
    SemanticRule("soup", listOf("suppe", "kochen", "küche", "herd", "topf", "salz", "gewürz", "rezept"), Icons.Rounded.SoupKitchen, null, PaletteOrange),
    SemanticRule("egg", listOf("ei", "eier"), Icons.Rounded.Egg, null, PaletteAmber),
    SemanticRule("dessert", listOf("eis", "schokolade", "zucker", "süß", "geburtstagskuchen"), Icons.Rounded.Cake, Icons.Rounded.Icecream, PaletteRose),
    SemanticRule("restaurant_food", listOf("essen", "restaurant", "kellner", "gabel", "messer", "löffel", "teller", "speisekarte", "gemüse", "fleisch", "fisch", "mahlzeit", "mittagessen", "abendessen", "schmecken", "hunger"), Icons.Rounded.Restaurant, Icons.Rounded.LunchDining, PaletteOrange),

    // Home, Rooms & Furniture
    SemanticRule("house", listOf("haus", "wohnung", "zuhause", "miete", "vermieter", "umzug", "stock", "balkon", "wohnzimmer", "schlafzimmer"), Icons.Rounded.Home, Icons.Rounded.Apartment, PaletteAmber),
    SemanticRule("door", listOf("tür", "eingang", "klingel", "öffnen", "schließen"), Icons.Rounded.DoorFront, null, PaletteOrange),
    SemanticRule("window", listOf("fenster", "licht", "gardine", "aussicht"), Icons.Rounded.Window, Icons.Rounded.WbSunny, PaletteSky),
    SemanticRule("key", listOf("schlüssel", "schloss", "sicherheit"), Icons.Rounded.VpnKey, null, PaletteAmber),
    SemanticRule("table_chair", listOf("tisch", "stuhl", "schreibtisch", "möbel", "esstisch"), Icons.Rounded.TableRestaurant, Icons.Rounded.Chair, PaletteAmber),
    SemanticRule("sofa_bed", listOf("bett", "schlafen", "sofa", "couch", "kissen", "decke", "zimmer"), Icons.Rounded.Bed, Icons.Rounded.Weekend, PaletteViolet),
    SemanticRule("kitchen_room", listOf("kühlschrank", "spüle", "bad", "dusche", "waschmaschine", "lampe", "spiegel", "teppich", "schrank", "putzen", "sauber"), Icons.Rounded.Kitchen, null, PaletteTeal),

    // Education, Books & Language
    SemanticRule("school", listOf("schule", "universität", "hochschule", "studium", "kurs", "klasse", "unterricht", "ausbildung", "prüfung", "zeugnis", "abschluss", "stipendium"), Icons.Rounded.School, Icons.Rounded.EmojiEvents, PaletteIndigo),
    SemanticRule("book", listOf("buch", "bücher", "lesen", "bibliothek", "text", "artikel", "roman", "literatur", "kapitel", "seite", "wörterbuch"), Icons.Rounded.AutoStories, Icons.Rounded.MenuBook, PaletteIndigo),
    SemanticRule("write", listOf("schreiben", "stift", "heft", "brief", "notiz", "unterschreiben", "unterschrift", "dokument", "antrag", "lebenslauf"), Icons.Rounded.Edit, Icons.Rounded.Description, PaletteTeal),
    SemanticRule("speak_language", listOf("sprechen", "deutsch", "sprache", "wort", "satz", "aussprache", "dialog", "gespräch", "diskussion", "argument", "meinung", "reden", "erzählen", "fragen", "antwort", "erklären", "verstehen", "übersetzen", "akzent"), Icons.Rounded.RecordVoiceOver, Icons.Rounded.Translate, PaletteSky),
    SemanticRule("listen", listOf("hören", "zuhören", "stimme", "klang", "podcast", "radio"), Icons.Rounded.Hearing, Icons.Rounded.MusicNote, PaletteViolet),
    SemanticRule("learn_idea", listOf("lernen", "üben", "wissen", "idee", "lösung", "ziel", "erfolg", "typisch", "qualität", "wichtig", "vergleichen", "konzentrieren"), Icons.Rounded.Lightbulb, Icons.Rounded.Insights, PaletteAmber),

    // Greetings & Social
    SemanticRule("greeting", listOf("hallo", "guten", "tschüss", "danke", "bitte", "gerne", "entschuldigung", "willkommen", "gruß", "einladung", "fest", "feiern", "party", "geburtstag", "geschenk"), Icons.Rounded.Celebration, Icons.Rounded.Chat, PaletteRose),

    // People & Family
    SemanticRule("family", listOf("familie", "eltern", "geschwister", "hochzeit", "ehe", "verwandte"), Icons.Rounded.FamilyRestroom, null, PaletteRose),
    SemanticRule("child", listOf("kind", "kinder", "baby", "kindergarten"), Icons.Rounded.ChildCare, null, PaletteAmber),
    SemanticRule("love_emotion", listOf("liebe", "freude", "glück", "glücklich", "traurig", "angst", "mut", "hoffnung", "gefühl", "stolz", "geduld", "vertrauen", "zufrieden", "empathie", "streit", "entspannen"), Icons.Rounded.Favorite, Icons.Rounded.VolunteerActivism, PaletteRose),
    SemanticRule("people", listOf("mutter", "vater", "bruder", "schwester", "mann", "frau", "freund", "freundin", "nachbar", "leute", "mensch", "gast", "kollege", "chef", "name", "team", "zusammenarbeit", "mitarbeiter"), Icons.Rounded.Group, Icons.Rounded.Handshake, PaletteIndigo),

    // Health & Body
    SemanticRule("doctor_hospital", listOf("arzt", "ärztin", "krankenhaus", "klinik", "praxis", "notfall", "untersuchung", "termin beim arzt", "krankenkasse", "krankenwagen"), Icons.Rounded.LocalHospital, Icons.Rounded.MedicalServices, PaletteEmerald),
    SemanticRule("health_medicine", listOf("gesundheit", "gesund", "krank", "schmerz", "fieber", "erkältung", "medizin", "medikament", "tablette", "apotheke", "rezept", "heilen", "symptom", "therapie", "pflege"), Icons.Rounded.Medication, Icons.Rounded.HealthAndSafety, PaletteTeal),
    SemanticRule("fitness_mind", listOf("sport", "fuß", "hand", "kopf", "rücken", "auge", "herz", "bewegung", "training", "stress", "erholung", "schlaf", "mental", "psychologie", "seele", "bewusstsein"), Icons.Rounded.FitnessCenter, Icons.Rounded.Psychology, PaletteViolet),

    // Numbers & Time
    SemanticRule("numbers", listOf("eins", "zwei", "drei", "vier", "fünf", "sechs", "sieben", "acht", "neun", "zehn", "zahl", "zählen", "nummer", "prozent", "hälfte", "doppelt"), Icons.Rounded.Star, null, PaletteIndigo, "123"),
    SemanticRule("clock_time", listOf("zeit", "uhr", "stunde", "minute", "sekunde", "halb", "pünktlich", "spät", "früh", "dauer"), Icons.Rounded.AccessTime, Icons.Rounded.Schedule, PaletteSky),
    SemanticRule("morning_sun", listOf("morgen", "vormittag", "mittag", "sonne", "sonnig", "frühling", "sommer", "warm", "hitze"), Icons.Rounded.WbSunny, null, PaletteAmber),
    SemanticRule("night_moon", listOf("abend", "nacht", "schlaf", "dunkel", "traum", "mond"), Icons.Rounded.NightsStay, null, PaletteIndigo),
    SemanticRule("calendar_days", listOf("tag", "heute", "gestern", "woche", "montag", "dienstag", "mittwoch", "donnerstag", "freitag", "samstag", "sonntag", "monat", "jahr", "termin", "datum", "kalender", "alltag", "wochenende", "urlaub"), Icons.Rounded.CalendarMonth, Icons.Rounded.Today, PaletteTeal),

    // Work, Office, Business & Leadership
    SemanticRule("office_work", listOf("arbeit", "beruf", "büro", "job", "firma", "unternehmen", "abteilung", "besprechung", "meeting", "projekt", "aufgabe", "karriere", "bewerbung", "vorstellungsgespräch", "lebenslauf", "vertrag", "gehalt", "kündigung", "praktikum", "führung", "management", "verhandlung", "strategie", "zielsetzung", "ausbildung", "probezeit", "überstunde", "baustelle", "werkzeug", "schutzhelm", "bohrmaschine", "wasserwaage", "maßband", "meister", "stundenzettel"), Icons.Rounded.BusinessCenter, Icons.Rounded.Work, PaletteIndigo),

    // Tech & Media
    SemanticRule("phone_tech", listOf("handy", "telefon", "anrufen", "nachricht", "app", "digital", "akku", "kamera", "foto"), Icons.Rounded.PhoneAndroid, Icons.Rounded.CameraAlt, PaletteSky),
    SemanticRule("computer_web", listOf("computer", "laptop", "internet", "website", "passwort", "daten", "software", "ki", "künstlich", "digitalisierung", "technologie", "innovation", "netzwerk", "online"), Icons.Rounded.Laptop, Icons.Rounded.Computer, PaletteViolet),
    SemanticRule("email", listOf("e-mail", "post", "brief", "absender", "empfänger", "betreff", "beschwerde", "reklamation", "mitteilung", "anschreiben"), Icons.Rounded.Email, null, PaletteTeal),
    SemanticRule("news_media", listOf("zeitung", "nachrichten", "medien", "journalist", "bericht", "sendung", "fernsehen", "film", "kino", "video", "werbung", "information"), Icons.Rounded.Newspaper, Icons.Rounded.Movie, PaletteOrange),

    // Shopping & Finance
    SemanticRule("money_finance", listOf("geld", "euro", "preis", "kosten", "teuer", "billig", "rabatt", "rechnung", "quittung", "kasse", "bank", "konto", "girokonto", "iban", "dauerauftrag", "überweisung", "kredit", "sparen", "steuer", "wirtschaft", "budget", "investition", "gewinn", "finanzen", "kaution", "warmmiete", "kaltmiete", "kindergeld", "zinsen", "mahnung", "trinkgeld"), Icons.Rounded.Euro, Icons.Rounded.AccountBalance, PaletteEmerald),
    SemanticRule("shopping", listOf("einkaufen", "supermarkt", "laden", "geschäft", "markt", "kaufen", "verkaufen", "bestellen", "kunde", "ware", "konsum", "angebot", "garantie", "umtauschen"), Icons.Rounded.ShoppingCart, Icons.Rounded.Storefront, PaletteOrange),

    // Clothes & Colors & Arts
    SemanticRule("clothes", listOf("kleid", "kleidung", "hose", "hemd", "jacke", "mantel", "schuh", "schuhe", "mütze", "brille", "anzug", "socke", "größe"), Icons.Rounded.Checkroom, Icons.Rounded.ShoppingBag, PaletteViolet),
    SemanticRule("colors_art", listOf("farbe", "rot", "blau", "grün", "gelb", "schwarz", "weiß", "grau", "braun", "kunst", "malerei", "bild", "museum", "ausstellung", "theater", "design", "architektur", "kreativ"), Icons.Rounded.Palette, Icons.Rounded.Brush, PaletteRose),
    SemanticRule("music_hobby", listOf("musik", "klavier", "gitarre", "lied", "singen", "konzert", "hobby", "freizeit", "tanzen", "spiel", "spielen", "fußball"), Icons.Rounded.MusicNote, Icons.Rounded.Piano, PaletteViolet),

    // Weather, Nature & Environment
    SemanticRule("weather_rain", listOf("regen", "regnen", "schirm", "wolke", "sturm", "wind", "nass"), Icons.Rounded.Umbrella, null, PaletteSky),
    SemanticRule("weather_cold", listOf("schnee", "winter", "kalt", "frost", "eisig", "temperatur", "klima", "grad"), Icons.Rounded.AcUnit, Icons.Rounded.Thermostat, PaletteSky),
    SemanticRule("nature_env", listOf("natur", "umwelt", "wald", "baum", "pflanze", "garten", "park", "berg", "meer", "fluss", "see", "tier", "vogel", "eule", "qualle", "nachhaltig", "recycling", "energie", "müll", "schutz", "ökologie"), Icons.Rounded.Forest, Icons.Rounded.Park, PaletteEmerald),

    // Science, Law, Politics & Philosophy
    SemanticRule("science", listOf("wissenschaft", "forschung", "studie", "experiment", "labor", "theorie", "beweis", "analyse", "methode", "ergebnis", "statistik", "biologie", "physik", "chemie"), Icons.Rounded.Science, Icons.Rounded.Biotech, PaletteViolet),
    SemanticRule("law_ethics", listOf("recht", "gesetz", "regel", "pflicht", "verantwortung", "gerechtigkeit", "ethik", "moral", "freiheit", "menschenrechte", "verfassung", "gericht", "anwalt", "behörde", "amt", "polizei", "erlaubnis", "verbot"), Icons.Rounded.Gavel, Icons.Rounded.Balance, PaletteIndigo),
    SemanticRule("politics_global", listOf("politik", "gesellschaft", "demokratie", "wahl", "regierung", "staat", "europa", "global", "integration", "kultur", "vielfalt", "tradition", "zukunft", "kompromiss", "meinungsfreiheit", "bürger"), Icons.Rounded.Public, Icons.Rounded.Forum, PaletteTeal),

    // Verbs / General Action fallback cues
    SemanticRule("travel_walk", listOf("gehen", "kommen", "laufen", "spazieren", "reisen", "besuchen", "ankommen", "abfahren", "weggehen", "aussteigen", "einsteigen"), Icons.Rounded.DirectionsWalk, Icons.Rounded.Signpost, PaletteEmerald),
    SemanticRule("action_search", listOf("suchen", "finden", "wählen", "prüfen", "beobachten", "entdecken", "erkennen"), Icons.Rounded.Search, null, PaletteSky),
    SemanticRule("wellness_spa", listOf("leben", "ruhe", "ruhig", "wohlbefinden", "frieden", "harmonie", "achtsamkeit"), Icons.Rounded.Spa, null, PaletteEmerald)
)

private val FALLBACK_PALETTES = listOf(
    PaletteSky,
    PaletteAmber,
    PaletteEmerald,
    PaletteIndigo,
    PaletteRose,
    PaletteTeal,
    PaletteViolet,
    PaletteOrange
)

private val FALLBACK_ICONS = listOf(
    Icons.Rounded.AutoStories,
    Icons.Rounded.Chat,
    Icons.Rounded.Lightbulb,
    Icons.Rounded.Public,
    Icons.Rounded.Star,
    Icons.Rounded.Insights,
    Icons.Rounded.Translate,
    Icons.Rounded.Explore
)

fun resolveWordVisualSpec(
    word: String,
    targetWord: String = "",
    exampleSentence: String = "",
    article: String = "",
    arabicTranslation: String = ""
): WordVisualSpec {
    val combined = listOf(word, targetWord, exampleSentence, arabicTranslation)
        .joinToString(" ")
        .lowercase()

    // Check explicit digit cues inside number/age sentences
    val wordLower = word.lowercase()
    for (rule in SEMANTIC_RULES) {
        if (rule.keywords.any { kw -> wordLower.contains(kw) || targetWord.lowercase().contains(kw) }) {
            return WordVisualSpec(
                conceptKey = rule.conceptKey,
                primaryIcon = rule.icon,
                accentIcon = rule.accentIcon,
                bgStart = rule.palette.first,
                bgEnd = rule.palette.second,
                iconTint = rule.palette.third,
                borderTint = rule.palette.third.copy(alpha = 0.22f),
                badgeLabel = rule.badgeLabel
            )
        }
    }

    for (rule in SEMANTIC_RULES) {
        if (rule.keywords.any { kw -> combined.contains(kw) }) {
            return WordVisualSpec(
                conceptKey = rule.conceptKey,
                primaryIcon = rule.icon,
                accentIcon = rule.accentIcon,
                bgStart = rule.palette.first,
                bgEnd = rule.palette.second,
                iconTint = rule.palette.third,
                borderTint = rule.palette.third.copy(alpha = 0.22f),
                badgeLabel = rule.badgeLabel
            )
        }
    }

    val hash = kotlin.math.abs((word.ifBlank { exampleSentence }).hashCode())
    val palette = when (article.lowercase()) {
        "der" -> PaletteSky
        "die" -> PaletteRose
        "das" -> PaletteEmerald
        else -> FALLBACK_PALETTES[hash % FALLBACK_PALETTES.size]
    }
    val fallbackIcon = FALLBACK_ICONS[hash % FALLBACK_ICONS.size]

    return WordVisualSpec(
        conceptKey = "editorial_${hash % 100}",
        primaryIcon = fallbackIcon,
        accentIcon = null,
        bgStart = palette.first,
        bgEnd = palette.second,
        iconTint = palette.third,
        borderTint = palette.third.copy(alpha = 0.22f),
        badgeLabel = null
    )
}

@Composable
fun WordVisualArtwork(
    word: String,
    targetWord: String = "",
    exampleSentence: String = "",
    article: String = "",
    arabicTranslation: String = "",
    size: Dp = 108.dp,
    cornerRadius: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    val spec = remember(word, targetWord, exampleSentence, article, arabicTranslation) {
        resolveWordVisualSpec(
            word = word,
            targetWord = targetWord,
            exampleSentence = exampleSentence,
            article = article,
            arabicTranslation = arabicTranslation
        )
    }

    val isCompact = size <= 56.dp
    val mainIconSize = size * 0.48f
    val accentBadgeSize = size * 0.28f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    Brush.linearGradient(
                        colors = listOf(spec.bgStart, spec.bgEnd)
                    )
                )
                .border(1.2.dp, spec.borderTint, RoundedCornerShape(cornerRadius)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.45f),
                    radius = this.size.minDimension * 0.34f,
                    center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
                )
                if (!isCompact) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = this.size.minDimension * 0.18f,
                        center = Offset(this.size.width * 0.20f, this.size.height * 0.22f)
                    )
                }
            }

            if (spec.badgeLabel != null && !isCompact) {
                Text(
                    text = spec.badgeLabel,
                    fontSize = (size.value * 0.26f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = spec.iconTint
                )
            } else {
                Icon(
                    imageVector = spec.primaryIcon,
                    contentDescription = word,
                    tint = spec.iconTint,
                    modifier = Modifier.size(mainIconSize)
                )
            }
        }

        val accent = spec.accentIcon
        if (accent != null && !isCompact) {
            Surface(
                color = Color.White,
                shape = CircleShape,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 3.dp, y = 3.dp)
                    .size(accentBadgeSize)
                    .border(1.dp, spec.borderTint, CircleShape)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(3.dp)) {
                    Icon(
                        imageVector = accent,
                        contentDescription = null,
                        tint = spec.iconTint,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        if (article.isNotBlank() && !isCompact) {
            val articleColor = when (article.lowercase()) {
                "der" -> Color(0xFF1D4ED8)
                "die" -> Color(0xFFBE123C)
                "das" -> Color(0xFF047857)
                else -> spec.iconTint
            }
            Surface(
                color = Color.White.copy(alpha = 0.94f),
                shape = RoundedCornerShape(8.dp),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-3).dp, y = (-3).dp)
                    .border(1.dp, articleColor.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
            ) {
                Text(
                    text = article,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = articleColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}
