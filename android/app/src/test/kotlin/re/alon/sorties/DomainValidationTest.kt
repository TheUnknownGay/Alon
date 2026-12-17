package re.alon.sorties

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import re.alon.sorties.data.repository.ActivityRepository
import re.alon.sorties.data.repository.UserRepository
import re.alon.sorties.domain.model.ActivityCategory
import re.alon.sorties.domain.model.ActivityFilter
import re.alon.sorties.domain.model.ActivityOuting
import re.alon.sorties.domain.model.ActivityStatus
import re.alon.sorties.domain.model.BudgetFilterOption
import re.alon.sorties.domain.model.GeoUtils
import re.alon.sorties.domain.model.ReunionCommune
import re.alon.sorties.domain.model.StoryItem

class DomainValidationTest {

    @Test
    fun storyIsImmediatelyExpiredWhenNowEqualsOrExceedsExpiresAt() {
        val created = 1_700_000_000_000L
        val expires = created + 24 * 60 * 60 * 1000L
        val story = StoryItem(
            id = "story_1",
            authorId = "user_1",
            mediaType = "image",
            mediaUrl = "https://example.invalid/story.jpg",
            storagePath = "stories/user_1/story_1/photo.jpg",
            createdAtEpochMs = created,
            expiresAtEpochMs = expires
        )

        assertFalse(story.isExpiredAt(expires - 1L))
        assertTrue(story.isExpiredAt(expires))
        assertTrue(story.isExpiredAt(expires + 5_000L))
    }

    @Test
    fun activityRemainingSpotsNeverGoesNegative() {
        val outing = sampleOuting(id = "act_1", commune = "Salazie", max = 6, accepted = 6, budget = 0.0)
        assertEquals(0, outing.remainingSpots)
    }

    @Test
    fun usernameValidationEnforcesHandleRules() {
        assertTrue(UserRepository.isValidUsername("ti_dalon.974"))
        assertFalse(UserRepository.isValidUsername("ab"))
        assertFalse(UserRepository.isValidUsername("Invalid Upper"))
    }

    @Test
    fun reunionCommuneCatalogResolvesMainTowns() {
        assertNotNull(ReunionCommune.fromName("Saint-Denis"))
        assertNotNull(ReunionCommune.fromName("Saint-Pierre"))
        assertEquals(24, ReunionCommune.entries.size)
    }

    @Test
    fun activityFilterRespectsCommuneBudgetFavoritesAndBlockedUsers() {
        val a1 = sampleOuting("a1", "Saint-Denis", 10, 2, 0.0, organizer = "org_1")
        val a2 = sampleOuting("a2", "Saint-Pierre", 10, 2, 25.0, organizer = "org_blocked")
        val a3 = sampleOuting("a3", "Saint-Denis", 10, 2, 12.0, organizer = "org_2")

        val filtered = ActivityRepository.applyFilter(
            activities = listOf(a1, a2, a3),
            filter = ActivityFilter(
                commune = "Saint-Denis",
                budgetOption = BudgetFilterOption.UP_TO_15,
                favoritesOnly = true
            ),
            favoriteIds = setOf("a1"),
            blockedUserIds = setOf("org_blocked")
        )

        assertEquals(listOf("a1"), filtered.map { it.id })
    }

    @Test
    fun geoUtilsComputesReasonableDistanceAcrossReunion() {
        val stDenis = ReunionCommune.SAINT_DENIS
        val stPierre = ReunionCommune.SAINT_PIERRE
        val dist = GeoUtils.distanceKm(
            stDenis.centerLat, stDenis.centerLng,
            stPierre.centerLat, stPierre.centerLng
        )
        assertTrue(dist in 40.0..65.0)
        assertEquals(ReunionCommune.CILAOS, GeoUtils.findDestinationSuggestion("cilaos"))
    }

    private fun sampleOuting(
        id: String,
        commune: String,
        max: Int,
        accepted: Int,
        budget: Double,
        organizer: String = "org_1"
    ) = ActivityOuting(
        id = id,
        organizerId = organizer,
        title = "Sortie $id",
        description = "Description complète de l'activité à La Réunion.",
        category = ActivityCategory.RANDONNEE_NATURE,
        startTimeEpochMs = System.currentTimeMillis() + 3600_000L,
        endTimeEpochMs = System.currentTimeMillis() + 7200_000L,
        commune = commune,
        meetingPlace = "Centre $commune",
        latitude = -21.1151,
        longitude = 55.5364,
        maxParticipants = max,
        acceptedCount = accepted,
        estimatedBudgetEur = budget,
        status = if (accepted >= max) ActivityStatus.FULL else ActivityStatus.PUBLISHED,
        conversationId = "conv_$id"
    )

    @Test
    fun messagingPreviewFormatsTextImageAndVoiceProperly() {
        assertEquals(
            "Message vocal (18s)",
            re.alon.sorties.data.repository.MessagingRepository.buildMessagePreview(
                re.alon.sorties.domain.model.MessageType.VOICE,
                "",
                18
            )
        )
        assertEquals(
            "Photo partagée",
            re.alon.sorties.data.repository.MessagingRepository.buildMessagePreview(
                re.alon.sorties.domain.model.MessageType.IMAGE,
                "",
                0
            )
        )
    }

    @Test
    fun conversationSortingPlacesLatestActivityFirst() {
        val older = re.alon.sorties.domain.model.ConversationSummary(
            id = "c1",
            type = re.alon.sorties.domain.model.ConversationType.PRIVATE,
            title = "Ancienne",
            lastMessageAtEpochMs = 1_000L
        )
        val newer = re.alon.sorties.domain.model.ConversationSummary(
            id = "c2",
            type = re.alon.sorties.domain.model.ConversationType.ACTIVITY_GROUP,
            title = "Récente",
            lastMessageAtEpochMs = 5_000L
        )
        val sorted = re.alon.sorties.data.repository.MessagingRepository.sortConversations(listOf(older, newer))
        assertEquals(listOf("c2", "c1"), sorted.map { it.id })
    }

    @Test
    fun storyRemainingTimeAndActiveFilteringRespect24hAndBlocks() {
        val now = 1_700_000_000_000L
        val activeStory = StoryItem(
            id = "s_active",
            authorId = "u_ok",
            mediaType = "image",
            mediaUrl = "https://example.invalid/s1.jpg",
            storagePath = "stories/u_ok/s_active/s_active.jpg",
            createdAtEpochMs = now - 3_600_000L,
            expiresAtEpochMs = now + 20 * 3_600_000L
        )
        val expiredStory = activeStory.copy(
            id = "s_expired",
            expiresAtEpochMs = now - 1_000L
        )
        val blockedStory = activeStory.copy(
            id = "s_blocked",
            authorId = "u_blocked"
        )

        assertTrue(activeStory.remainingMsAt(now) > 0L)
        assertEquals(0L, expiredStory.remainingMsAt(now))

        val visible = re.alon.sorties.data.repository.FeedRepository.filterActiveStories(
            stories = listOf(activeStory, expiredStory, blockedStory),
            blockedUserIds = setOf("u_blocked"),
            nowEpochMs = now
        )
        assertEquals(listOf("s_active"), visible.map { it.id })
    }

    @Test
    fun postFeedFilteringExcludesDeletedPostsAndBlockedAuthors() {
        val p1 = re.alon.sorties.domain.model.PostItem(
            id = "p1",
            authorId = "u_ok",
            description = "Super rando à Mafate !",
            status = "active"
        )
        val p2 = p1.copy(id = "p2", status = "deleted")
        val p3 = p1.copy(id = "p3", authorId = "u_blocked")

        val visible = re.alon.sorties.data.repository.FeedRepository.filterVisiblePosts(
            posts = listOf(p1, p2, p3),
            blockedUserIds = setOf("u_blocked")
        )
        assertEquals(listOf("p1"), visible.map { it.id })
    }

    @Test
    fun reviewSummaryAggregatesPublishedMultiCriteriaRatings() {
        val r1 = re.alon.sorties.domain.model.ReviewItem(
            id = "a1_u1",
            activityId = "a1",
            organizerId = "org_1",
            reviewerId = "u1",
            overallRating = 5,
            organizationRating = 5,
            communicationRating = 4,
            punctualityRating = 5,
            accuracyRating = 5,
            welcomeRating = 5,
            status = "published"
        )
        val r2 = r1.copy(
            id = "a1_u2",
            reviewerId = "u2",
            overallRating = 3,
            organizationRating = 3,
            communicationRating = 4
        )
        val removed = r1.copy(id = "a1_u3", reviewerId = "u3", overallRating = 1, status = "removed")

        val summary = re.alon.sorties.data.repository.ReviewRepository.computeSummary(listOf(r1, r2, removed))
        assertEquals(2, summary.reviewCount)
        assertEquals(4.0, summary.averageOverall, 0.01)
        assertEquals(4.0, summary.averageOrganization, 0.01)
        assertEquals(4.0, summary.averageCommunication, 0.01)
    }

    @Test
    fun reviewEligibilityRequiresCompletedOutingAndAcceptedParticipant() {
        val completed = sampleOuting("a_done", "Cilaos", 8, 3, 0.0, organizer = "org_1")
            .copy(status = ActivityStatus.COMPLETED)
        val acceptedPart = re.alon.sorties.domain.model.ActivityParticipant(
            id = "a_done_u2",
            activityId = "a_done",
            userId = "u2",
            organizerId = "org_1",
            status = re.alon.sorties.domain.model.ParticipationStatus.ACCEPTED
        )

        assertTrue(
            re.alon.sorties.data.repository.ReviewRepository.canUserReview(
                activity = completed,
                myParticipation = acceptedPart,
                currentUid = "u2",
                existingActivityReviews = emptyList()
            )
        )
        assertFalse(
            re.alon.sorties.data.repository.ReviewRepository.canUserReview(
                activity = completed,
                myParticipation = acceptedPart,
                currentUid = "org_1",
                existingActivityReviews = emptyList()
            )
        )
        assertFalse(
            re.alon.sorties.data.repository.ReviewRepository.canUserReview(
                activity = completed.copy(status = ActivityStatus.PUBLISHED),
                myParticipation = acceptedPart,
                currentUid = "u2",
                existingActivityReviews = emptyList()
            )
        )
    }

    @Test
    fun inputSanitizersBlockUnsafeUrlsAndInvalidDeepLinks() {
        assertTrue(re.alon.sorties.domain.model.InputSanitizers.isValidHttpsUrl("https://images.example.re/pic.jpg"))
        assertTrue(re.alon.sorties.domain.model.InputSanitizers.isValidHttpsUrl("", allowBlank = true))
        assertFalse(re.alon.sorties.domain.model.InputSanitizers.isValidHttpsUrl("", allowBlank = false))
        assertFalse(re.alon.sorties.domain.model.InputSanitizers.isValidHttpsUrl("http://insecure.example/pic.jpg"))
        assertFalse(re.alon.sorties.domain.model.InputSanitizers.isValidHttpsUrl("javascript:alert(1)"))
        assertFalse(re.alon.sorties.domain.model.InputSanitizers.isValidHttpsUrl("file:///etc/passwd"))
        assertFalse(re.alon.sorties.domain.model.InputSanitizers.isValidHttpsUrl("https://bad host.re/a.jpg"))

        assertEquals(
            "activity" to "act_123_abc",
            re.alon.sorties.domain.model.InputSanitizers.sanitizeDeepLink("activity", "act_123_abc")
        )
        assertEquals(
            null,
            re.alon.sorties.domain.model.InputSanitizers.sanitizeDeepLink("admin_shell", "act_123")
        )
        assertEquals(
            null,
            re.alon.sorties.domain.model.InputSanitizers.sanitizeDeepLink("conversation", "../etc/passwd")
        )
    }
}
