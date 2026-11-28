package com.example.community

enum class ChatThreadType {
    SPEAKING_ROOM,
    PRACTICE_PARTNER
}

data class RoomParticipant(
    val id: String,
    val name: String,
    val flag: String,
    val city: String,
    val level: String,
    val isSpeaking: Boolean = false,
    val isCurrentUser: Boolean = false
)

data class RoomMessage(
    val id: String,
    val senderName: String,
    val senderFlag: String,
    val isMe: Boolean,
    val germanText: String,
    val arabicNote: String = "",
    val timestamp: String
)

data class ChatThreadSummary(
    val id: String,
    val type: ChatThreadType,
    val title: String,
    val subtitle: String,
    val topicArabic: String,
    val levelBadge: String,
    val maxSeats: Int = 8,
    val participants: List<RoomParticipant> = emptyList(),
    val avatarEmoji: String = "💬",
    val messages: List<RoomMessage> = emptyList()
)

object ChatRoomsSeedData {

    val initialThreads: List<ChatThreadSummary> = listOf(
        ChatThreadSummary(
            id = "room_cafe",
            type = ChatThreadType.SPEAKING_ROOM,
            title = "A1 Café & Alltag Room",
            subtitle = "Live German Speaking Room",
            topicArabic = "غرفة محادثة: الحياة اليومية والمقهى",
            levelBadge = "A1",
            maxSeats = 8,
            avatarEmoji = "☕",
            participants = listOf(
                RoomParticipant("p1", "Youssef", "🇲🇦", "Casablanca", "A1", isSpeaking = true),
                RoomParticipant("p2", "Lina", "🇩🇪", "Berlin", "Native", isSpeaking = false),
                RoomParticipant("p3", "Salma", "🇲🇦", "Rabat", "A1", isSpeaking = false),
                RoomParticipant("p4", "Omar", "🇪🇬", "Cairo", "A2", isSpeaking = false),
                RoomParticipant("p5", "Hannah", "🇦🇹", "Vienna", "Native", isSpeaking = false)
            ),
            messages = listOf(
                RoomMessage(
                    id = "m1",
                    senderName = "Lina",
                    senderFlag = "🇩🇪",
                    isMe = false,
                    germanText = "Willkommen im Raum! Wie bestellt man auf Deutsch höflich einen Kaffee?",
                    arabicNote = "أهلاً بكم في الغرفة! كيف نطلب قهوة بأدب بالألمانية؟",
                    timestamp = "10:12"
                ),
                RoomMessage(
                    id = "m2",
                    senderName = "Youssef",
                    senderFlag = "🇲🇦",
                    isMe = false,
                    germanText = "Ich möchte bitte einen Kaffee mit Milch und Zucker!",
                    arabicNote = "أريد قهوة بالحليب والسكر من فضلك!",
                    timestamp = "10:14"
                ),
                RoomMessage(
                    id = "m3",
                    senderName = "Salma",
                    senderFlag = "🇲🇦",
                    isMe = false,
                    germanText = "Und danach sagt man: Zahlen, bitte!",
                    arabicNote = "وبعدها نقول: الحساب من فضلك!",
                    timestamp = "10:15"
                )
            )
        ),
        ChatThreadSummary(
            id = "room_amt",
            type = ChatThreadType.SPEAKING_ROOM,
            title = "A2 Job & Amt Hilfe",
            subtitle = "Work & Appointments Room",
            topicArabic = "غرفة محادثة: العمل ومكتب الأجانب",
            levelBadge = "A2",
            maxSeats = 8,
            avatarEmoji = "🏛️",
            participants = listOf(
                RoomParticipant("p6", "Kareem", "🇪🇬", "Alexandria", "A2", isSpeaking = false),
                RoomParticipant("p7", "Tobias", "🇩🇪", "Munich", "Native", isSpeaking = true),
                RoomParticipant("p8", "Amina", "🇲🇦", "Marrakech", "A1", isSpeaking = false),
                RoomParticipant("p9", "Deniz", "🇹🇷", "Hamburg", "A2", isSpeaking = false)
            ),
            messages = listOf(
                RoomMessage(
                    id = "m4",
                    senderName = "Tobias",
                    senderFlag = "🇩🇪",
                    isMe = false,
                    germanText = "Hallo alle! Üben wir Sätze für die Anmeldung oder ein Vorstellungsgespräch?",
                    arabicNote = "مرحباً جميعاً! هل نتدرب على جمل التسجيل أو مقابلة العمل؟",
                    timestamp = "09:40"
                ),
                RoomMessage(
                    id = "m5",
                    senderName = "Kareem",
                    senderFlag = "🇪🇬",
                    isMe = false,
                    germanText = "Ja! Ich habe am Montag um neun Uhr einen Termin beim Bürgeramt.",
                    arabicNote = "نعم! لدي موعد يوم الاثنين الساعة التاسعة في مكتب المواطنين.",
                    timestamp = "09:43"
                )
            )
        ),
        ChatThreadSummary(
            id = "room_pronunciation",
            type = ChatThreadType.SPEAKING_ROOM,
            title = "Umlauts & Speaking Club",
            subtitle = "Voice & Shadowing Practice",
            topicArabic = "نادي النطق والحروف الألمانية (ä, ö, ü)",
            levelBadge = "A1–A2",
            maxSeats = 8,
            avatarEmoji = "🎙️",
            participants = listOf(
                RoomParticipant("p10", "Nadia", "🇯🇴", "Amman", "A2", isSpeaking = true),
                RoomParticipant("p11", "Tariq", "🇲🇦", "Tangier", "A1", isSpeaking = false),
                RoomParticipant("p12", "Mehdi", "🇲🇦", "Fez", "A1", isSpeaking = false),
                RoomParticipant("p13", "Jonas", "🇩🇪", "Cologne", "Native", isSpeaking = false),
                RoomParticipant("p14", "Sara", "🇲🇦", "Casablanca", "A2", isSpeaking = false),
                RoomParticipant("p15", "Zainab", "🇹🇳", "Tunis", "A1", isSpeaking = false)
            ),
            messages = listOf(
                RoomMessage(
                    id = "m6",
                    senderName = "Jonas",
                    senderFlag = "🇩🇪",
                    isMe = false,
                    germanText = "Sprecht nach: Der Bäcker möchte fünf Brötchen und Käse.",
                    arabicNote = "كرروا ورائي: الخباز يريد خمس قطع خبز وجبن.",
                    timestamp = "11:05"
                )
            )
        ),
        ChatThreadSummary(
            id = "partner_sara",
            type = ChatThreadType.PRACTICE_PARTNER,
            title = "Sara Benali",
            subtitle = "Casablanca 🇲🇦 • Practicing A2",
            topicArabic = "شريكة تدريب • من الدار البيضاء",
            levelBadge = "A2",
            maxSeats = 2,
            avatarEmoji = "👩🏻",
            messages = listOf(
                RoomMessage(
                    id = "pm1",
                    senderName = "Sara Benali",
                    senderFlag = "🇲🇦",
                    isMe = false,
                    germanText = "Hallo! Möchtest du heute fünf neue Wörter zusammen üben?",
                    arabicNote = "مرحباً! هل تود أن نتدرب اليوم على خمس كلمات جديدة معاً؟",
                    timestamp = "Yesterday"
                )
            )
        ),
        ChatThreadSummary(
            id = "partner_jonas",
            type = ChatThreadType.PRACTICE_PARTNER,
            title = "Jonas Klein",
            subtitle = "Berlin 🇩🇪 • Native Tandem Buddy",
            topicArabic = "شريك لغة ألماني • برلين",
            levelBadge = "Native",
            maxSeats = 2,
            avatarEmoji = "🧔🏼",
            messages = listOf(
                RoomMessage(
                    id = "pm2",
                    senderName = "Jonas Klein",
                    senderFlag = "🇩🇪",
                    isMe = false,
                    germanText = "Hi! Schreib mir einfach auf Deutsch — ich helfe dir gern mit der Grammatik!",
                    arabicNote = "أهلاً! اكتب لي بالألمانية فقط وسأساعدك بكل سرور في القواعد!",
                    timestamp = "10:00"
                )
            )
        ),
        ChatThreadSummary(
            id = "partner_omar",
            type = ChatThreadType.PRACTICE_PARTNER,
            title = "Omar Tazi",
            subtitle = "Rabat 🇲🇦 • Preparing for Goethe A1",
            topicArabic = "شريك تدريب • يستعد لامتحان A1",
            levelBadge = "A1",
            maxSeats = 2,
            avatarEmoji = "🧑🏽",
            messages = listOf(
                RoomMessage(
                    id = "pm3",
                    senderName = "Omar Tazi",
                    senderFlag = "🇲🇦",
                    isMe = false,
                    germanText = "Guten Tag! Wie lernst du die Artikel der, die und das?",
                    arabicNote = "نهارك سعيد! كيف تحفظ أدوات التعريف der و die و das؟",
                    timestamp = "08:30"
                )
            )
        )
    )
}
