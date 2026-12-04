package com.foodrescueindia.app.data

import android.content.Context
import android.content.SharedPreferences
import com.foodrescueindia.app.model.Donation
import com.foodrescueindia.app.model.DonationStatus
import com.foodrescueindia.app.model.FoodCategory
import com.foodrescueindia.app.model.ImpactStats
import com.foodrescueindia.app.model.NgoVerification
import com.foodrescueindia.app.model.NgoVerifyStatus
import com.foodrescueindia.app.model.Role
import com.foodrescueindia.app.model.User
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Local demo data store for Food Rescue India.
 *
 * Zero-budget demo mode: everything is persisted on-device as JSON in
 * SharedPreferences — no backend, no paid API. The store is seeded with
 * realistic Chennai sample data on first launch so every screen has life.
 *
 * Swap the methods in this class for a real backend later; the UI layer
 * does not care where the data comes from.
 */
object DataStore {

    private const val PREFS = "food_rescue_store"
    private const val KEY_DONATIONS = "donations_v1"
    private const val KEY_USERS = "users_v1"
    private const val KEY_NGOS = "ngo_verifications_v1"
    private const val KEY_SEEDED = "seeded_v1"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_SEEDED, false)) {
            seed()
            prefs.edit().putBoolean(KEY_SEEDED, true).apply()
        }
        expireStale()
    }

    // ------------------------------------------------------------------
    // Donations
    // ------------------------------------------------------------------

    fun donations(): MutableList<Donation> {
        val raw = prefs.getString(KEY_DONATIONS, "[]") ?: "[]"
        val list = mutableListOf<Donation>()
        val array = JSONArray(raw)
        for (i in 0 until array.length()) {
            list.add(jsonToDonation(array.getJSONObject(i)))
        }
        return list
    }

    private fun persistDonations(list: List<Donation>) {
        val array = JSONArray()
        list.forEach { array.put(donationToJson(it)) }
        prefs.edit().putString(KEY_DONATIONS, array.toString()).apply()
    }

    fun donation(id: String): Donation? = donations().firstOrNull { it.id == id }

    fun addDonation(d: Donation) {
        val list = donations()
        list.add(0, d)
        persistDonations(list)
    }

    fun updateDonation(updated: Donation) {
        val list = donations().map { if (it.id == updated.id) updated else it }
        persistDonations(list)
    }

    fun availableDonations(): List<Donation> =
        donations().filter { it.status == DonationStatus.AVAILABLE }
            .sortedBy { it.distanceKm }

    /** Rescues relevant to the signed-in user, based on their role. */
    fun rescuesFor(user: User): List<Donation> {
        val all = donations()
        return when (user.role) {
            Role.DONOR -> all.filter { it.donorName == user.name }
            Role.NGO -> all.filter { it.claimedBy == user.name }
            Role.VOLUNTEER -> all.filter { it.volunteerBy == user.name }
            Role.ADMIN -> all
        }.sortedByDescending { it.createdAt }
    }

    fun claimDonation(id: String, ngoName: String): Donation? {
        val d = donation(id) ?: return null
        if (d.status != DonationStatus.AVAILABLE) return null
        val updated = d.copy(
            status = DonationStatus.CLAIMED,
            claimedBy = ngoName,
            claimedAt = System.currentTimeMillis(),
            pickupCode = (1000..9999).random().toString()
        )
        updateDonation(updated)
        return updated
    }

    fun volunteerForPickup(id: String, volunteerName: String): Donation? {
        val d = donation(id) ?: return null
        if (d.status != DonationStatus.CLAIMED || d.volunteerBy.isNotEmpty()) return null
        val updated = d.copy(volunteerBy = volunteerName)
        updateDonation(updated)
        return updated
    }

    fun confirmPickup(id: String, code: String): Boolean {
        val d = donation(id) ?: return false
        if (d.status != DonationStatus.CLAIMED) return false
        if (code.trim() != d.pickupCode) return false
        updateDonation(d.copy(
            status = DonationStatus.PICKED_UP,
            pickedUpAt = System.currentTimeMillis()
        ))
        return true
    }

    fun confirmDelivery(id: String): Donation? {
        val d = donation(id) ?: return null
        if (d.status != DonationStatus.PICKED_UP) return null
        val updated = d.copy(
            status = DonationStatus.DELIVERED,
            deliveredAt = System.currentTimeMillis()
        )
        updateDonation(updated)
        return updated
    }

    private fun expireStale() {
        val now = System.currentTimeMillis()
        var changed = false
        val list = donations().map {
            if (it.status == DonationStatus.AVAILABLE && it.freshUntil < now) {
                changed = true
                it.copy(status = DonationStatus.EXPIRED)
            } else it
        }
        if (changed) persistDonations(list)
    }

    // ------------------------------------------------------------------
    // Impact
    // ------------------------------------------------------------------

    private fun completedRescues(donations: List<Donation>): List<Donation> =
        donations.filter { it.status == DonationStatus.DELIVERED }

    fun impactFor(user: User): ImpactStats {
        val mine = when (user.role) {
            Role.DONOR -> donations().filter { it.donorName == user.name }
            Role.NGO -> donations().filter { it.claimedBy == user.name }
            Role.VOLUNTEER -> donations().filter { it.volunteerBy == user.name }
            Role.ADMIN -> donations()
        }
        val meals = completedRescues(mine).sumOf { it.meals }
        return ImpactStats(mealsRescued = meals, rescuesCompleted = completedRescues(mine).size)
    }

    fun communityImpact(): ImpactStats {
        val all = donations()
        val meals = completedRescues(all).sumOf { it.meals }
        return ImpactStats(mealsRescued = meals, rescuesCompleted = completedRescues(all).size)
    }

    fun weeklyImpactFor(user: User): ImpactStats {
        val weekAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        val mine = when (user.role) {
            Role.DONOR -> donations().filter { it.donorName == user.name }
            Role.NGO -> donations().filter { it.claimedBy == user.name }
            Role.VOLUNTEER -> donations().filter { it.volunteerBy == user.name }
            Role.ADMIN -> donations()
        }
        val delivered = completedRescues(mine).filter { it.deliveredAt >= weekAgo }
        return ImpactStats(mealsRescued = delivered.sumOf { it.meals }, rescuesCompleted = delivered.size)
    }

    // ------------------------------------------------------------------
    // NGO verification (admin)
    // ------------------------------------------------------------------

    fun ngoVerifications(): MutableList<NgoVerification> {
        val raw = prefs.getString(KEY_NGOS, "[]") ?: "[]"
        val list = mutableListOf<NgoVerification>()
        val array = JSONArray(raw)
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            list.add(
                NgoVerification(
                    id = o.getString("id"),
                    ngoName = o.getString("ngoName"),
                    regNo = o.optString("regNo", ""),
                    contactPerson = o.optString("contactPerson", ""),
                    kitchenAddress = o.optString("kitchenAddress", ""),
                    submittedAt = o.optLong("submittedAt", 0L),
                    status = runCatching {
                        NgoVerifyStatus.valueOf(o.optString("status", "PENDING"))
                    }.getOrDefault(NgoVerifyStatus.PENDING)
                )
            )
        }
        return list
    }

    private fun persistNgos(list: List<NgoVerification>) {
        val array = JSONArray()
        list.forEach { n ->
            array.put(
                JSONObject()
                    .put("id", n.id)
                    .put("ngoName", n.ngoName)
                    .put("regNo", n.regNo)
                    .put("contactPerson", n.contactPerson)
                    .put("kitchenAddress", n.kitchenAddress)
                    .put("submittedAt", n.submittedAt)
                    .put("status", n.status.name)
            )
        }
        prefs.edit().putString(KEY_NGOS, array.toString()).apply()
    }

    fun setNgoStatus(id: String, status: NgoVerifyStatus) {
        val list = ngoVerifications().map { if (it.id == id) it.copy(status = status) else it }
        persistNgos(list)
    }

    fun ngoNameVerified(name: String): Boolean =
        ngoVerifications().any {
            it.ngoName.equals(name, ignoreCase = true) && it.status == NgoVerifyStatus.VERIFIED
        }

    // ------------------------------------------------------------------
    // Registered users (demo auth)
    // ------------------------------------------------------------------

    fun registeredUsers(): List<User> {
        val raw = prefs.getString(KEY_USERS, "[]") ?: "[]"
        val list = mutableListOf<User>()
        val array = JSONArray(raw)
        for (i in 0 until array.length()) {
            list.add(jsonToUser(array.getJSONObject(i)))
        }
        return list
    }

    fun registerUser(user: User) {
        val list = registeredUsers().toMutableList()
        list.removeAll { it.email.equals(user.email, ignoreCase = true) }
        list.add(user)
        val array = JSONArray()
        list.forEach { array.put(userToJson(it)) }
        prefs.edit().putString(KEY_USERS, array.toString()).apply()
    }

    fun findUser(email: String): User? =
        registeredUsers().firstOrNull { it.email.equals(email.trim(), ignoreCase = true) }

    fun updateUser(updated: User) {
        val list = registeredUsers().map {
            if (it.email.equals(updated.email, ignoreCase = true)) updated else it
        }
        val array = JSONArray()
        list.forEach { array.put(userToJson(it)) }
        prefs.edit().putString(KEY_USERS, array.toString()).apply()
    }

    // ------------------------------------------------------------------
    // JSON helpers
    // ------------------------------------------------------------------

    private fun donationToJson(d: Donation): JSONObject = JSONObject()
        .put("id", d.id)
        .put("title", d.title)
        .put("description", d.description)
        .put("category", d.category.name)
        .put("quantity", d.quantity)
        .put("meals", d.meals)
        .put("freshUntil", d.freshUntil)
        .put("pickupBy", d.pickupBy)
        .put("address", d.address)
        .put("city", d.city)
        .put("area", d.area)
        .put("distanceKm", d.distanceKm)
        .put("donorName", d.donorName)
        .put("contactPhone", d.contactPhone)
        .put("isVeg", d.isVeg)
        .put("createdAt", d.createdAt)
        .put("status", d.status.name)
        .put("claimedBy", d.claimedBy)
        .put("claimedAt", d.claimedAt)
        .put("volunteerBy", d.volunteerBy)
        .put("pickedUpAt", d.pickedUpAt)
        .put("deliveredAt", d.deliveredAt)
        .put("pickupCode", d.pickupCode)

    private fun jsonToDonation(o: JSONObject): Donation = Donation(
        id = o.getString("id"),
        title = o.getString("title"),
        description = o.optString("description", ""),
        category = runCatching { FoodCategory.valueOf(o.optString("category", "COOKED")) }
            .getOrDefault(FoodCategory.COOKED),
        quantity = o.optString("quantity", ""),
        meals = o.optInt("meals", 0),
        freshUntil = o.optLong("freshUntil", 0L),
        pickupBy = o.optLong("pickupBy", 0L),
        address = o.optString("address", ""),
        city = o.optString("city", ""),
        area = o.optString("area", ""),
        distanceKm = o.optDouble("distanceKm", 0.0),
        donorName = o.optString("donorName", ""),
        contactPhone = o.optString("contactPhone", ""),
        isVeg = o.optBoolean("isVeg", true),
        createdAt = o.optLong("createdAt", 0L),
        status = runCatching { DonationStatus.valueOf(o.optString("status", "AVAILABLE")) }
            .getOrDefault(DonationStatus.AVAILABLE),
        claimedBy = o.optString("claimedBy", ""),
        claimedAt = o.optLong("claimedAt", 0L),
        volunteerBy = o.optString("volunteerBy", ""),
        pickedUpAt = o.optLong("pickedUpAt", 0L),
        deliveredAt = o.optLong("deliveredAt", 0L),
        pickupCode = o.optString("pickupCode", "")
    )

    private fun userToJson(u: User): JSONObject = JSONObject()
        .put("name", u.name)
        .put("email", u.email)
        .put("phone", u.phone)
        .put("city", u.city)
        .put("role", u.role.name)
        .put("memberSince", u.memberSince)
        .put("verified", u.verified)

    private fun jsonToUser(o: JSONObject): User = User(
        name = o.optString("name", ""),
        email = o.optString("email", ""),
        phone = o.optString("phone", ""),
        city = o.optString("city", ""),
        role = runCatching { Role.valueOf(o.optString("role", "DONOR")) }
            .getOrDefault(Role.DONOR),
        memberSince = o.optLong("memberSince", System.currentTimeMillis()),
        verified = o.optBoolean("verified", false)
    )

    // ------------------------------------------------------------------
    // Seed data (Chennai demo)
    // ------------------------------------------------------------------

    private fun seed() {
        val now = System.currentTimeMillis()
        val hour = 60L * 60 * 1000
        val day = 24L * hour

        val donations = listOf(
            Donation(
                id = newId(), title = "Veg biryani — 40 boxes",
                description = "Freshly prepared vegetarian biryani packed in sealed food-grade boxes from tonight's bulk order.",
                category = FoodCategory.COOKED, quantity = "40 meals", meals = 40,
                freshUntil = now + 5 * hour, pickupBy = now + 4 * hour,
                address = "12, Usman Road, T. Nagar", city = "Chennai", area = "T. Nagar",
                distanceKm = 1.2, donorName = "Ananda Bhavan", contactPhone = "9840012345",
                createdAt = now - 2 * hour
            ),
            Donation(
                id = newId(), title = "Assorted bread & buns",
                description = "Today's unsold bread, buns and croissants. Sealed packs, baked this morning.",
                category = FoodCategory.BAKERY, quantity = "25 packs", meals = 25,
                freshUntil = now + 9 * hour, pickupBy = now + 8 * hour,
                address = "5, Sastri Avenue, Adyar", city = "Chennai", area = "Adyar",
                distanceKm = 3.4, donorName = "Bake Theory", contactPhone = "9840077889",
                createdAt = now - 4 * hour
            ),
            Donation(
                id = newId(), title = "Seasonal fruit crates",
                description = "Mixed banana, papaya and guava crates from the wholesale market. Ripe — best used today.",
                category = FoodCategory.FRUITS, quantity = "8 crates (~60 kg)", meals = 60,
                freshUntil = now + 14 * hour, pickupBy = now + 12 * hour,
                address = "Koyambedu Market Road, Koyambedu", city = "Chennai", area = "Koyambedu",
                distanceKm = 6.8, donorName = "Koyambedu Wholesale Traders", contactPhone = "9123456780",
                createdAt = now - 6 * hour
            ),
            Donation(
                id = newId(), title = "Packaged biscuits & namkeen",
                description = "Unopened packaged snacks with 3+ months shelf life. Ideal for take-home ration kits.",
                category = FoodCategory.PACKAGED, quantity = "4 cartons", meals = 20,
                freshUntil = now + 30 * hour, pickupBy = now + 28 * hour,
                address = "78, Luz Church Road, Mylapore", city = "Chennai", area = "Mylapore",
                distanceKm = 4.1, donorName = "Grand Sweets", contactPhone = "9841122334",
                createdAt = now - 8 * hour
            ),
            Donation(
                id = newId(), title = "Filter coffee & tea thermoses",
                description = "Sealed beverage thermoses from this evening's cafe service. Still hot.",
                category = FoodCategory.BEVERAGES, quantity = "3 thermoses (~15 cups)", meals = 15,
                freshUntil = now + 3 * hour, pickupBy = now + 2 * hour,
                address = "2nd Avenue, Anna Nagar", city = "Chennai", area = "Anna Nagar",
                distanceKm = 5.0, donorName = "Cafe Meraki", contactPhone = "9962771234",
                createdAt = now - 1 * hour
            ),
            Donation(
                id = newId(), title = "Wedding buffet surplus — veg meals",
                description = "Hot buffet meals from a wedding reception. Packed hygienically by the catering team.",
                category = FoodCategory.EVENT, quantity = "80 meals", meals = 80,
                freshUntil = now + 8 * hour, pickupBy = now + 6 * hour,
                address = "CAT Road, Guindy", city = "Chennai", area = "Guindy",
                distanceKm = 2.5, donorName = "Sri Catering Services", contactPhone = "9840984098",
                status = DonationStatus.CLAIMED, claimedBy = "Udhavum Karangal",
                claimedAt = now - hour, pickupCode = "2468",
                createdAt = now - 3 * hour
            ),
            Donation(
                id = newId(), title = "Rice & dal sacks",
                description = "Sealed 10 kg sacks of rice and toor dal from a temple donation drive.",
                category = FoodCategory.GRAINS, quantity = "12 sacks (~120 kg)", meals = 120,
                freshUntil = now + 40 * hour, pickupBy = now + 38 * hour,
                address="Mount Poonamallee Road, Porur", city = "Chennai", area = "Porur",
                distanceKm = 7.9, donorName = "Sri Annadhana Trust", contactPhone = "9444012345",
                status = DonationStatus.PICKED_UP, claimedBy = "Banyan Community Kitchen",
                claimedAt = now - 5 * hour, volunteerBy = "Divya R", pickedUpAt = now - 2 * hour,
                pickupCode = "1357",
                createdAt = now - 7 * hour
            ),
            Donation(
                id = newId(), title = "Festival sweets boxes",
                description = "Sealed mysore pak and laddu boxes from festival stock. Collected and delivered to a shelter.",
                category = FoodCategory.BAKERY, quantity = "30 boxes", meals = 30,
                freshUntil = now - day, pickupBy = now - day,
                address = "100 Feet Road, Velachery", city = "Chennai", area = "Velachery",
                distanceKm = 2.2, donorName = "Sweet Talk Bakery", contactPhone = "9791012345",
                status = DonationStatus.DELIVERED, claimedBy = "Udhavum Karangal",
                claimedAt = now - 2 * day, volunteerBy = "Arun K", pickedUpAt = now - 2 * day + 3 * hour,
                deliveredAt = now - 2 * day + 5 * hour, pickupCode = "9876",
                createdAt = now - 2 * day - hour
            ),
            Donation(
                id = newId(), title = "Evening buffet surplus",
                description = "Conference buffet surplus delivered to a community kitchen in Mylapore.",
                category = FoodCategory.EVENT, quantity = "55 meals", meals = 55,
                freshUntil = now - 3 * day, pickupBy = now - 3 * day,
                address = "GST Road, St. Thomas Mount", city = "Chennai", area = "St. Thomas Mount",
                distanceKm = 4.8, donorName = "Grand Meridian Caterers", contactPhone = "9884012345",
                status = DonationStatus.DELIVERED, claimedBy = "Banyan Community Kitchen",
                claimedAt = now - 4 * day, volunteerBy = "Vikram S", pickedUpAt = now - 4 * day + 2 * hour,
                deliveredAt = now - 4 * day + 4 * hour, pickupCode = "5555",
                createdAt = now - 4 * day - 2 * hour
            ),
            Donation(
                id = newId(), title = "Fresh idli-dosa batter",
                description = "Batter tubs not collected in time — past best-before, marked expired for safety.",
                category = FoodCategory.OTHER, quantity = "18 tubs", meals = 18,
                freshUntil = now - 2 * hour, pickupBy = now - 3 * hour,
                address = "Beach Road, Adyar", city = "Chennai", area = "Adyar",
                distanceKm = 3.0, donorName = "Darshini Kitchen", contactPhone = "9094012345",
                createdAt = now - 20 * hour
            )
        )
        persistDonations(donations)

        val ngos = listOf(
            NgoVerification(
                id = newId(), ngoName = "Udhavum Karangal Foundation",
                regNo = "TN/2019/0087", contactPerson = "Meena R (98400 12345)",
                kitchenAddress = "Community kitchen, Mylapore", submittedAt = now - 2 * day
            ),
            NgoVerification(
                id = newId(), ngoName = "Banyan Community Kitchen",
                regNo = "TN/2017/0433", contactPerson = "Suresh P (99620 55441)",
                kitchenAddress = "Kitchen annex, Adyar", submittedAt = now - day
            ),
            NgoVerification(
                id = newId(), ngoName = "Anna Nagar Food Bank",
                regNo = "TN/2015/0121", contactPerson = "Fatima A (91230 88776)",
                kitchenAddress = "Food bank hub, Anna Nagar", submittedAt = now - 5 * day,
                status = NgoVerifyStatus.VERIFIED
            )
        )
        persistNgos(ngos)

        registerUser(
            User(
                name = "Demo Admin", email = "admin@foodrescueindia.org",
                phone = "9000000000", city = "Chennai", role = Role.ADMIN,
                memberSince = now - 30L * day, verified = true
            )
        )
    }

    fun newId(): String = UUID.randomUUID().toString().take(8)
}
