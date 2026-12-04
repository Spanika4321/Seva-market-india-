package com.foodrescueindia.app.model

/** The four roles supported by Food Rescue India. */
enum class Role {
    DONOR, NGO, VOLUNTEER, ADMIN;

    fun labelRes(): Int = when (this) {
        DONOR -> com.foodrescueindia.app.R.string.role_donor
        NGO -> com.foodrescueindia.app.R.string.role_receiver
        VOLUNTEER -> com.foodrescueindia.app.R.string.role_volunteer
        ADMIN -> com.foodrescueindia.app.R.string.role_admin
    }
}

enum class DonationStatus {
    AVAILABLE, CLAIMED, PICKED_UP, DELIVERED, EXPIRED, CANCELLED;

    fun labelRes(): Int = when (this) {
        AVAILABLE -> com.foodrescueindia.app.R.string.status_available
        CLAIMED -> com.foodrescueindia.app.R.string.status_claimed
        PICKED_UP -> com.foodrescueindia.app.R.string.status_picked_up
        DELIVERED -> com.foodrescueindia.app.R.string.status_delivered
        EXPIRED -> com.foodrescueindia.app.R.string.status_expired
        CANCELLED -> com.foodrescueindia.app.R.string.status_cancelled
    }
}

enum class FoodCategory {
    COOKED, BAKERY, FRUITS, PACKAGED, BEVERAGES, GRAINS, EVENT, OTHER;

    fun labelRes(): Int = when (this) {
        COOKED -> com.foodrescueindia.app.R.string.cat_cooked
        BAKERY -> com.foodrescueindia.app.R.string.cat_bakery
        FRUITS -> com.foodrescueindia.app.R.string.cat_fruits
        PACKAGED -> com.foodrescueindia.app.R.string.cat_packaged
        BEVERAGES -> com.foodrescueindia.app.R.string.cat_beverages
        GRAINS -> com.foodrescueindia.app.R.string.cat_grains
        EVENT -> com.foodrescueindia.app.R.string.cat_event
        OTHER -> com.foodrescueindia.app.R.string.cat_other
    }

    fun iconRes(): Int = when (this) {
        COOKED -> com.foodrescueindia.app.R.drawable.ic_bowl
        BAKERY -> com.foodrescueindia.app.R.drawable.ic_cake
        FRUITS -> com.foodrescueindia.app.R.drawable.ic_apple
        PACKAGED -> com.foodrescueindia.app.R.drawable.ic_box
        BEVERAGES -> com.foodrescueindia.app.R.drawable.ic_cup
        GRAINS -> com.foodrescueindia.app.R.drawable.ic_wheat
        EVENT -> com.foodrescueindia.app.R.drawable.ic_star
        OTHER -> com.foodrescueindia.app.R.drawable.ic_dots
    }
}

data class User(
    val name: String,
    val email: String,
    val phone: String,
    val city: String,
    val role: Role,
    val memberSince: Long = System.currentTimeMillis(),
    val verified: Boolean = false
)

data class Donation(
    val id: String,
    val title: String,
    val description: String,
    val category: FoodCategory,
    val quantity: String,
    val meals: Int,
    val freshUntil: Long,
    val pickupBy: Long,
    val address: String,
    val city: String,
    val area: String,
    val distanceKm: Double,
    val donorName: String,
    val contactPhone: String,
    val isVeg: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val status: DonationStatus = DonationStatus.AVAILABLE,
    val claimedBy: String = "",
    val claimedAt: Long = 0L,
    val volunteerBy: String = "",
    val pickedUpAt: Long = 0L,
    val deliveredAt: Long = 0L,
    val pickupCode: String = ""
)

enum class NgoVerifyStatus { PENDING, VERIFIED, REJECTED }

data class NgoVerification(
    val id: String,
    val ngoName: String,
    val regNo: String,
    val contactPerson: String,
    val kitchenAddress: String,
    val submittedAt: Long = System.currentTimeMillis(),
    val status: NgoVerifyStatus = NgoVerifyStatus.PENDING
)

/** Impact tracking, computed from completed food rescues. */
data class ImpactStats(
    val mealsRescued: Int,
    val rescuesCompleted: Int
) {
    /** 1 rescued meal ≈ 0.4 kg of good food saved. */
    val foodSavedKg: Double get() = mealsRescued * 0.4

    /** Saving 1 kg of surplus food avoids ≈ 2.5 kg of CO2-equivalent emissions. */
    val co2AvoidedKg: Double get() = foodSavedKg * 2.5

    /** People fed equals meals rescued (one meal per person). */
    val peopleFed: Int get() = mealsRescued
}
