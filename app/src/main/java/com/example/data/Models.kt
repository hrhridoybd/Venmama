package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "hrhridoychaudhary2.0@gmail.com"

const val COLLECTION_USERS = "users"
const val COLLECTION_DRIVER_VERIFICATIONS = "driver_verifications"
const val COLLECTION_MAMAS = "mamas"
const val COLLECTION_TRIPS = "trips"
const val SUBCOLLECTION_BIDS = "bids"
const val SUBCOLLECTION_MESSAGES = "messages"
const val COLLECTION_DRIVER_DEALS = "driver_deals"
const val COLLECTION_CONVERSATIONS = "conversations"
const val COLLECTION_SUPPORT_CONTACTS = "support_contacts"
const val COLLECTION_SUPPORT_CHATS = "support_chats"
const val COLLECTION_ADMIN_SETTINGS = "admin_settings"

val SUGGESTED_AREAS = listOf(
    "মিরপুর",
    "উত্তরা",
    "ধানমন্ডি",
    "মোহাম্মদপুর",
    "গুলশান",
    "বাড্ডা",
    "যাত্রাবাড়ী",
    "ফার্মগেট",
    "পুরান ঢাকা",
    "সাভার",
    "গাজীপুর",
    "নারায়ণগঞ্জ",
    "চট্টগ্রাম",
    "সিলেট"
)

val SUGGESTED_CARGO_TYPES = listOf(
    "বাসা বদলের মাল",
    "ফার্নিচার / খাট-আলমারি",
    "বাজার / মুদি সামগ্রী",
    "কার্টুন ও পার্সেল",
    "ফ্রিজ / ইলেকট্রনিক্স",
    "ইট-বালু / হার্ডওয়্যার",
    "দোকানের মালামাল",
    "অন্যান্য মাল"
)

val SUGGESTED_FARES_BDT = listOf(150L, 250L, 400L, 600L, 1000L, 1500L)

val QUICK_CHAT_REPLIES_BN = listOf(
    "আমি রওনা দিয়েছি",
    "সঠিক লোকেশনটা বলবেন?",
    "৫-১০ মিনিটে আসছি",
    "ভাড়াটা ঠিক আছে",
    "গেটের সামনে এসেছি",
    "একটু ফোন ধরুন"
)

enum class SimOperator(val wireValue: String, val shortLabel: String, val labelBn: String) {
    GP("gp", "GP", "গ্রামীণফোন"),
    ROBI("robi", "Robi", "রবি"),
    AIRTEL("airtel", "Airtel", "এয়ারটেল"),
    BANGLALINK("banglalink", "BL", "বাংলালিংক"),
    TELETALK("teletalk", "TT", "টেলিটক"),
    OTHER("other", "SIM", "অন্যান্য সিম");

    companion object {
        fun fromWire(raw: String?): SimOperator =
            entries.firstOrNull { it.wireValue == raw } ?: OTHER
    }
}

enum class UserRole(val wireValue: String, val labelBn: String) {
    CUSTOMER("customer", "কাস্টমার"),
    MAMA("mama", "ড্রাইভার (মামা)");

    companion object {
        fun fromWire(raw: String?): UserRole =
            entries.firstOrNull { it.wireValue == raw } ?: CUSTOMER
    }
}

enum class SupportCategory(val wireValue: String, val labelBn: String) {
    HELPLINE("helpline", "হেল্পলাইন"),
    BOOKING("booking", "বুকিং সাপোর্ট"),
    DRIVER_HELP("driver_help", "ড্রাইভার সহায়তা"),
    COMPLAINT("complaint", "অভিযোগ"),
    EMERGENCY("emergency", "জরুরি সেবা"),
    OFFICE("office", "অফিস");

    companion object {
        fun fromWire(raw: String?): SupportCategory =
            entries.firstOrNull { it.wireValue == raw } ?: HELPLINE
    }
}

enum class PickupOption(val wireValue: String, val labelBn: String) {
    GROUND_GATE("ground_gate", "বাসার গেট / নিচতলা"),
    UPSTAIRS_CARRY("upstairs_carry", "উপর থেকে নামানো (লেবারসহ)"),
    SHOP_WAREHOUSE("shop_warehouse", "দোকান / গোডাউন"),
    MARKET_ROAD("market_road", "বাজার / রাস্তার পাশ");

    companion object {
        fun fromWire(raw: String?): PickupOption =
            entries.firstOrNull { it.wireValue == raw } ?: GROUND_GATE
    }
}

enum class DropOption(val wireValue: String, val labelBn: String) {
    GATE_DROP("gate_drop", "গেটে নামিয়ে দেওয়া"),
    UPSTAIRS_DROP("upstairs_drop", "ফ্ল্যাট / উপরে উঠানো"),
    SHOP_DROP("shop_drop", "দোকান / গোডাউনে নামানো"),
    MARKET_DROP("market_drop", "বাজার / রাস্তায় নামানো");

    companion object {
        fun fromWire(raw: String?): DropOption =
            entries.firstOrNull { it.wireValue == raw } ?: GATE_DROP
    }
}

enum class FareType(val wireValue: String, val labelBn: String) {
    FIXED("fixed", "নির্ধারিত ভাড়া"),
    NEGOTIABLE("negotiable", "আলোচনা সাপেক্ষে");

    companion object {
        fun fromWire(raw: String?): FareType =
            entries.firstOrNull { it.wireValue == raw } ?: NEGOTIABLE
    }
}

enum class VanType(val wireValue: String, val labelBn: String) {
    BATTERY_VAN("battery_van", "ব্যাটারি ভ্যান"),
    PEDAL_VAN("pedal_van", "প্যাডেল ভ্যান"),
    PICKUP_VAN("pickup_van", "মিনি পিকআপ / ভ্যান"),
    PUSH_CART("push_cart", "ঠেলাগাড়ি");

    companion object {
        fun fromWire(raw: String?): VanType =
            entries.firstOrNull { it.wireValue == raw } ?: BATTERY_VAN
    }
}

enum class PhoneType(val wireValue: String, val labelBn: String) {
    BUTTON_PHONE("button_phone", "বাটন ফোন"),
    SMARTPHONE("smartphone", "স্মার্টফোন");

    companion object {
        fun fromWire(raw: String?): PhoneType =
            entries.firstOrNull { it.wireValue == raw } ?: BUTTON_PHONE
    }
}

enum class MamaStatus(val wireValue: String, val labelBn: String) {
    AVAILABLE("available", "কাজ খুঁজছি"),
    BUSY("busy", "ব্যস্ত আছি"),
    INACTIVE("inactive", "বন্ধ আছে");

    companion object {
        fun fromWire(raw: String?): MamaStatus =
            entries.firstOrNull { it.wireValue == raw } ?: AVAILABLE
    }
}

enum class TripStatus(val wireValue: String, val labelBn: String) {
    PENDING_APPROVAL("pending_approval", "যাচাইয়ে আছে"),
    OPEN("open", "খোলা টিপ"),
    ASSIGNED("assigned", "এক্সেপ্টেড"),
    COMPLETED("completed", "সম্পন্ন"),
    CANCELLED("cancelled", "বাতিল"),
    REJECTED("rejected", "বাতিল (অ্যাডমিন)");

    fun isTerminal(): Boolean = this == COMPLETED || this == CANCELLED || this == REJECTED

    companion object {
        fun fromWire(raw: String?): TripStatus =
            entries.firstOrNull { it.wireValue == raw } ?: OPEN
    }
}

enum class VerificationStatus(val wireValue: String, val labelBn: String) {
    PENDING("pending", "যাচাইয়ের অপেক্ষায়"),
    APPROVED("approved", "ভেরিফায়েড (চালু)"),
    REJECTED("rejected", "বাতিল হয়েছে"),
    SUSPENDED("suspended", "সাময়িক বন্ধ");

    companion object {
        fun fromWire(raw: String?): VerificationStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PENDING
    }
}

enum class BidStatus(val wireValue: String, val labelBn: String) {
    PENDING("pending", "বিড অপেক্ষমাণ"),
    COUNTERED("countered", "পাল্টা দাম"),
    ACCEPTED("accepted", "ডিল চূড়ান্ত"),
    REJECTED("rejected", "বাতিল"),
    WITHDRAWN("withdrawn", "তুলে নেওয়া");

    companion object {
        fun fromWire(raw: String?): BidStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PENDING
    }
}

enum class EarningsPeriod(val labelBn: String) {
    DAILY("আজ (প্রতিদিন)"),
    MONTHLY("এই মাস"),
    YEARLY("এই বছর")
}

@Keep
@IgnoreExtraProperties
data class UserSimProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val name: String = "",
    val simPhone: String = "",
    val simOperator: String = SimOperator.OTHER.wireValue,
    val role: String = UserRole.CUSTOMER.wireValue,
    val area: String = "",
    val phoneType: String = PhoneType.SMARTPHONE.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun operatorEnum(): SimOperator = SimOperator.fromWire(simOperator)
    fun roleEnum(): UserRole = UserRole.fromWire(role)
    fun phoneTypeEnum(): PhoneType = PhoneType.fromWire(phoneType)
}

@Keep
@IgnoreExtraProperties
data class Mama(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val area: String = "",
    val location: String = "",
    val vanType: String = VanType.BATTERY_VAN.wireValue,
    val phoneType: String = PhoneType.BUTTON_PHONE.wireValue,
    val status: String = MamaStatus.AVAILABLE.wireValue,
    val registeredByAdmin: Boolean = false,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun vanTypeEnum(): VanType = VanType.fromWire(vanType)
    fun phoneTypeEnum(): PhoneType = PhoneType.fromWire(phoneType)
    fun statusEnum(): MamaStatus = MamaStatus.fromWire(status)
    fun sortTimestamp(): Timestamp = updatedAt ?: createdAt ?: Timestamp(0, 0)
}

@Keep
@IgnoreExtraProperties
data class Trip(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val area: String = "",
    val pickupLocation: String = "",
    val dropLocation: String = "",
    val pickupOption: String = PickupOption.GROUND_GATE.wireValue,
    val dropOption: String = DropOption.GATE_DROP.wireValue,
    val pickupLat: Double? = null,
    val pickupLng: Double? = null,
    val cargoType: String = "",
    val cargoNote: String = "",
    val fareBdt: Long = 0L,
    val agreedFareBdt: Long = 0L,
    val fareType: String = FareType.NEGOTIABLE.wireValue,
    val status: String = TripStatus.PENDING_APPROVAL.wireValue,
    val adminNote: String = "",
    val assignedMamaUid: String = "",
    val assignedMamaName: String = "",
    val assignedMamaPhone: String = "",
    @ServerTimestamp val acceptedAt: Timestamp? = null,
    @ServerTimestamp val completedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun pickupOptionEnum(): PickupOption = PickupOption.fromWire(pickupOption)
    fun dropOptionEnum(): DropOption = DropOption.fromWire(dropOption)
    fun fareTypeEnum(): FareType = FareType.fromWire(fareType)
    fun statusEnum(): TripStatus = TripStatus.fromWire(status)
    fun effectiveFareBdt(): Long = if (agreedFareBdt > 0L) agreedFareBdt else fareBdt
    fun hasGpsCoords(): Boolean = pickupLat != null && pickupLng != null
    fun hasAssignedChat(): Boolean = assignedMamaUid.isNotBlank()
    fun sortTimestamp(): Timestamp = createdAt ?: updatedAt ?: Timestamp(0, 0)
}

@Keep
@IgnoreExtraProperties
data class TripMessage(
    @DocumentId val id: String = "",
    val tripId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "customer",
    val customerUid: String = "",
    val mamaUid: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun sortTimestamp(): Timestamp = createdAt ?: Timestamp(0, 0)
}

data class ChatMessageItem(
    val message: TripMessage,
    val pendingLocalSync: Boolean
)

/**
 * Deterministic ID for a separate private 1-on-1 conversation between two users.
 */
fun buildDirectConversationId(uidA: String, uidB: String): String {
    val cleanA = uidA.trim()
    val cleanB = uidB.trim()
    return if (cleanA == cleanB) {
        "dm_${cleanA}"
    } else if (cleanA < cleanB) {
        "dm_${cleanA}_${cleanB}"
    } else {
        "dm_${cleanB}_${cleanA}"
    }.take(128)
}

@Keep
@IgnoreExtraProperties
data class DirectConversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val customerUid: String = "",
    val driverUid: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val topic: String = "",
    val lastMessageText: String = "",
    val lastSenderName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun sortTimestamp(): Timestamp = updatedAt ?: createdAt ?: Timestamp(0, 0)
}

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "customer",
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun sortTimestamp(): Timestamp = createdAt ?: Timestamp(0, 0)
}

data class DirectMessageItem(
    val message: DirectMessage,
    val pendingLocalSync: Boolean
)

@Keep
@IgnoreExtraProperties
data class SupportContact(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val phone: String = "",
    val category: String = SupportCategory.HELPLINE.wireValue,
    val serviceHours: String = "২৪ ঘণ্টা খোলা",
    val note: String = "",
    val active: Boolean = true,
    val displayOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): SupportCategory = SupportCategory.fromWire(category)
    fun sortTimestamp(): Timestamp = updatedAt ?: createdAt ?: Timestamp(0, 0)
}

data class SupportContactDraft(
    val title: String,
    val phone: String,
    val category: SupportCategory = SupportCategory.HELPLINE,
    val serviceHours: String = "২৪ ঘণ্টা খোলা",
    val note: String = "",
    val active: Boolean = true,
    val displayOrder: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class AdminLockConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pinHash: String = "",
    val pinSalt: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DirectoryContact(
    val id: String,
    val name: String,
    val phone: String,
    val area: String,
    val subtitle: String,
    val roleType: ContactRole,
    val phoneType: PhoneType? = null,
    val email: String = "",
    val userUid: String = ""
)

enum class ContactRole {
    MAMA,
    CUSTOMER
}

data class SimProfileDraft(
    val name: String,
    val simPhone: String,
    val role: UserRole,
    val area: String,
    val phoneType: PhoneType
)

data class MamaDraft(
    val name: String,
    val phone: String,
    val area: String,
    val location: String,
    val vanType: VanType,
    val phoneType: PhoneType,
    val status: MamaStatus = MamaStatus.AVAILABLE,
    val note: String = "",
    val registeredByAdmin: Boolean = false
)

data class TripDraft(
    val customerName: String,
    val customerPhone: String,
    val area: String,
    val pickupLocation: String,
    val dropLocation: String,
    val pickupOption: PickupOption = PickupOption.GROUND_GATE,
    val dropOption: DropOption = DropOption.GATE_DROP,
    val pickupLat: Double? = null,
    val pickupLng: Double? = null,
    val cargoType: String,
    val cargoNote: String = "",
    val fareBdt: Long = 0L,
    val fareType: FareType = FareType.NEGOTIABLE,
    val status: TripStatus = TripStatus.OPEN,
    val assignedMamaUid: String = "",
    val assignedMamaName: String = "",
    val assignedMamaPhone: String = ""
)

data class GpsLocationResult(
    val latitude: Double,
    val longitude: Double,
    val addressLine: String,
    val areaHint: String
)

// --- Driver NID Card & Photo KYC Verification (Strictly Private: Owner + Admin) ---

@Keep
@IgnoreExtraProperties
data class DriverVerification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val driverName: String = "",
    val simPhone: String = "",
    val area: String = "",
    val vanType: String = VanType.BATTERY_VAN.wireValue,
    val nidNumber: String = "",
    val profilePhotoBase64: String = "",
    val nidFrontBase64: String = "",
    val nidBackBase64: String = "",
    val status: String = VerificationStatus.PENDING.wireValue,
    val adminNote: String = "",
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val reviewedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): VerificationStatus = VerificationStatus.fromWire(status)
    fun vanTypeEnum(): VanType = VanType.fromWire(vanType)
    fun sortTimestamp(): Timestamp = updatedAt ?: submittedAt ?: Timestamp(0, 0)
}

data class DriverVerificationDraft(
    val driverName: String,
    val simPhone: String,
    val area: String,
    val vanType: VanType = VanType.BATTERY_VAN,
    val nidNumber: String,
    val profilePhotoBase64: String,
    val nidFrontBase64: String,
    val nidBackBase64: String = ""
)

// --- Trip Fare Bidding & Counter-Offer Negotiation ---

@Keep
@IgnoreExtraProperties
data class TripBid(
    @DocumentId val id: String = "",
    val tripId: String = "",
    val customerUid: String = "",
    val driverUid: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val driverArea: String = "",
    val vanType: String = VanType.BATTERY_VAN.wireValue,
    val offerFareBdt: Long = 0L,
    val counterFareBdt: Long? = null,
    val note: String = "",
    val status: String = BidStatus.PENDING.wireValue,
    val lastOfferBy: String = "driver",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): BidStatus = BidStatus.fromWire(status)
    fun vanTypeEnum(): VanType = VanType.fromWire(vanType)
    fun currentProposedFareBdt(): Long =
        if (statusEnum() == BidStatus.COUNTERED && (counterFareBdt ?: 0L) >= 20L) {
            counterFareBdt!!
        } else {
            offerFareBdt
        }
}

data class TripBidDraft(
    val driverName: String,
    val driverPhone: String,
    val driverArea: String,
    val vanType: VanType = VanType.BATTERY_VAN,
    val offerFareBdt: Long,
    val note: String = ""
)

// --- Zero-PII Agreed Deal Ledger for Earnings & Daily/Monthly/Yearly Leaderboard ---

@Keep
@IgnoreExtraProperties
data class DriverDeal(
    @DocumentId val id: String = "",
    val tripId: String = "",
    val driverUid: String = "",
    val driverName: String = "",
    val driverArea: String = "",
    val customerUid: String = "",
    val agreedFareBdt: Long = 0L,
    val originalFareBdt: Long = 0L,
    val status: String = "active",
    val dayKey: String = "",
    val monthKey: String = "",
    val yearKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun sortTimestamp(): Timestamp = updatedAt ?: createdAt ?: Timestamp(0, 0)
}

data class DriverEarningsSummary(
    val totalAgreedBdt: Long = 0L,
    val completedBdt: Long = 0L,
    val activeBdt: Long = 0L,
    val totalDeals: Int = 0,
    val completedDeals: Int = 0,
    val activeDeals: Int = 0,
    val deals: List<DriverDeal> = emptyList()
)

data class LeaderboardEntry(
    val rank: Int,
    val driverUid: String,
    val driverName: String,
    val driverArea: String,
    val totalAgreedBdt: Long,
    val completedBdt: Long,
    val dealCount: Int
)

// --- Live 1-on-1 Support Chat Directly With Admin ---

@Keep
@IgnoreExtraProperties
data class SupportChat(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val userRole: String = "customer",
    val lastMessageText: String = "",
    val lastSenderRole: String = "customer",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun sortTimestamp(): Timestamp = updatedAt ?: createdAt ?: Timestamp(0, 0)
}

@Keep
@IgnoreExtraProperties
data class SupportChatMessage(
    @DocumentId val id: String = "",
    val chatUserId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "customer",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun sortTimestamp(): Timestamp = createdAt ?: Timestamp(0, 0)
}

data class SupportChatMessageItem(
    val message: SupportChatMessage,
    val pendingLocalSync: Boolean
)

val QUICK_SUPPORT_REPLIES_BN = listOf(
    "আমার NID ভেরিফিকেশন চেক করবেন?",
    "আমার টিপটি অনুমোদন করুন",
    "ভাড়া নিয়ে সাহায্য লাগবে",
    "জরুরি কথা বলতে চাই",
    "ধন্যবাদ অ্যাডমিন"
)
