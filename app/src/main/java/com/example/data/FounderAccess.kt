package com.example.data

import com.example.model.MembershipPlan
import com.example.model.NexoraState
import com.example.model.PlatformConfig
import com.example.model.UiSurfaceStyle
import com.example.model.UserRole
import com.google.firebase.auth.FirebaseUser

/**
 * Founder / Owner allowlist matching server-side firestore.rules verification.
 * UI checks only display navigation; actual privilege enforcement lives in Firestore Security Rules
 * using request.auth.token.email_verified == true and the allowlisted emails.
 */
object FounderAccess {
    val FOUNDER_EMAILS: Set<String> = setOf(
        "upadhyayarjun2014@gmail.com",
        "nexoraarjun@gmail.com"
    )

    fun isVerifiedFounderEmail(email: String?, isEmailVerified: Boolean): Boolean {
        if (!isEmailVerified || email.isNullOrBlank()) return false
        return email.trim().lowercase() in FOUNDER_EMAILS
    }

    fun isVerifiedFounderUser(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return isVerifiedFounderEmail(user.email, user.isEmailVerified)
    }

    fun resolveRole(email: String?, isEmailVerified: Boolean): UserRole =
        if (isVerifiedFounderEmail(email, isEmailVerified)) UserRole.OWNER else UserRole.MEMBER

    fun effectivePlan(state: NexoraState, isOwner: Boolean): MembershipPlan =
        if (isOwner) MembershipPlan.PREMIUM else state.subscription.effectivePlan()

    fun hasPremiumAccess(
        state: NexoraState,
        isOwner: Boolean,
        platformConfig: PlatformConfig = PlatformConfig()
    ): Boolean {
        if (isOwner) return true
        val plan = effectivePlan(state, isOwner = false)
        return plan == MembershipPlan.PREMIUM || plan == MembershipPlan.TRIAL
    }

    fun canUseSurfaceStyle(
        style: UiSurfaceStyle,
        state: NexoraState,
        isOwner: Boolean,
        platformConfig: PlatformConfig = PlatformConfig()
    ): Boolean {
        if (isOwner) return true
        if (platformConfig.enableCustomSurfaceEffectsForFree) return true
        return style == UiSurfaceStyle.LIQUID_GLASS || style == UiSurfaceStyle.CLAYMORPHISM ||
            hasPremiumAccess(state, isOwner = false, platformConfig = platformConfig)
    }
}
