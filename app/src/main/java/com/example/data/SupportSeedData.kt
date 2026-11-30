package com.example.data

object SupportSeedData {
    const val LOGO_URL =
        "https://lh3.googleusercontent.com/aida/ALJJyrBc4CNAb3Qg9GhihCFArPwDjtxH-5z8cVCOlI4Ty6uW5E3gUFrKqtEbsOQZGONvnwbZw_Pabko1ny6LWdng4OePAGz-r86hP5fNmzAa6p-Psj9meGy9a2vB2BKuSLIjZSEVIbRT_f0V3Sdd3yn7ed3U3xmNOMraLjeGQkGrzyfRwPbgTnaps0AAS3W5s-C7RSD7LQJv4kr1yKYIqyViVf8AQMu1kx9gQTV7t9RoodJs"

    const val DELIVERY_PROOF_PHOTO_URL =
        "https://lh3.googleusercontent.com/aida-public/AB6AXuCrihYJI-39Y---zxVxG-JXpSiGkH9SMvMB2YKs-nrgzFN4KviNb2o_ucbvX5rGhd9pE9m-LsZU1fT6kYJJWduKZSIiW7PnLTW1DZE7b_Wy__b3yN1upfcG7EGAULchJR2ZhnfaxprZJwLJq_zwuBsmGzAADszo6CsZ1yGEIqcm9sH4b2MEIy9EU-nE_ff6zPwMVXtCFsKcG7LF4Ppqcx6LG5Us1CqgsiyRR5ABqAGx"

    val order4821 = OrderSummary(
        id = "order_4821",
        orderCode = "Order #4821",
        itemTitle = "AirPods Pro 2",
        priceFormatted = "$249.00",
        statusLabel = "Delivered Today",
        carrierDetails = "Premium 2-Day Air • Front Porch",
        deliverySummary = "Front Porch Behind Planter at 10:18 AM",
        gpsCoordinates = "GPS: 41.8781° N, 87.6298° W",
        dropTag = "Carrier Drop Tag #9924",
        proofPhotoUrl = DELIVERY_PROOF_PHOTO_URL,
        isInsured = true,
    )

    val order4790 = OrderSummary(
        id = "order_4790",
        orderCode = "Order #4790",
        itemTitle = "Keychron Q1 Pro",
        priceFormatted = "$199.00",
        statusLabel = "In Transit",
        carrierDetails = "Express Ground • Arriving Tomorrow",
        deliverySummary = "Out of Chicago Sorting Hub at 6:40 AM",
        gpsCoordinates = "GPS: 41.8917° N, 87.6042° W",
        dropTag = "Hub Scan #7712",
        proofPhotoUrl = DELIVERY_PROOF_PHOTO_URL,
        isInsured = true,
    )

    val order4855 = OrderSummary(
        id = "order_4855",
        orderCode = "Order #4855",
        itemTitle = "Anker Thunderbolt Dock",
        priceFormatted = "$149.00",
        statusLabel = "Refund Approved",
        carrierDetails = "Instant Card Credit • Processing",
        deliverySummary = "Return drop-off scanned at Locker #14",
        gpsCoordinates = "GPS: 41.8825° N, 87.6321° W",
        dropTag = "Return Tag #5510",
        proofPhotoUrl = DELIVERY_PROOF_PHOTO_URL,
        isInsured = false,
    )

    val allOrders = listOf(order4821, order4790, order4855)

    val initialTickets = listOf(
        SupportTicket(
            id = "ticket_4821",
            order = order4821,
            title = "Resume Order #4821 issue",
            subtitle = "Delivery delay flagged · Carrier re-routing confirmed. Tap to finalize instant resolution.",
            updatedAgo = "12 mins ago",
            status = TicketStatus.IN_PROGRESS,
            slaText = "Avg. resolution: < 30 sec",
            messages = listOf(
                ChatMessage(
                    id = "m1",
                    sender = MessageSender.USER,
                    senderName = "You",
                    timestamp = "10:24 AM",
                    text = "My package says delivered but I can't find it anywhere.",
                ),
                ChatMessage(
                    id = "m2",
                    sender = MessageSender.AI,
                    senderName = "ResolveAI Assistant",
                    timestamp = "Just now",
                    richSolution = RichDeliverySolution(
                        headline = "Package was placed at Front Porch Behind Planter at 10:18 AM.",
                        description = "Carrier noted tucking the parcel behind the stone planter beside the welcome mat to shield from rain and street view.",
                        verificationBadge = "Real-time Verified",
                        steps = listOf(
                            DeliveryStep(label = "Shipped", isCompleted = true),
                            DeliveryStep(label = "Transit", isCompleted = true),
                            DeliveryStep(label = "10:18 AM", isCompleted = false, isFinalLocation = true),
                        ),
                        gpsCoordinates = "GPS: 41.8781° N, 87.6298° W",
                        dropTag = "Carrier Drop Tag #9924",
                        photoLabel = "Driver Safe-Place Photo",
                        photoUrl = DELIVERY_PROOF_PHOTO_URL,
                    ),
                ),
            ),
        ),
        SupportTicket(
            id = "ticket_4790",
            order = order4790,
            title = "Address update for Order #4790",
            subtitle = "Carrier intercept requested · Gate code #4419 attached to courier instructions.",
            updatedAgo = "2 hrs ago",
            status = TicketStatus.ACTION_NEEDED,
            slaText = "Avg. resolution: < 30 sec",
            messages = listOf(
                ChatMessage(
                    id = "t4790_m1",
                    sender = MessageSender.USER,
                    senderName = "You",
                    timestamp = "8:15 AM",
                    text = "Can I add my apartment gate code #4419 to Order #4790?",
                ),
                ChatMessage(
                    id = "t4790_m2",
                    sender = MessageSender.AI,
                    senderName = "ResolveAI Assistant",
                    timestamp = "8:15 AM",
                    text = "I have queued gate code #4419 with the courier dispatch for Order #4790. Your delivery remains on schedule for tomorrow between 11:00 AM and 2:00 PM.",
                ),
            ),
        ),
        SupportTicket(
            id = "ticket_4855",
            order = order4855,
            title = "Instant refund for Order #4855",
            subtitle = "Store-drop verified · $149.00 credit issued directly to Visa ending in 4012.",
            updatedAgo = "Yesterday",
            status = TicketStatus.RESOLVED,
            slaText = "Resolved in 18 sec",
            messages = listOf(
                ChatMessage(
                    id = "t4855_m1",
                    sender = MessageSender.USER,
                    senderName = "You",
                    timestamp = "Yesterday",
                    text = "I dropped off my Thunderbolt Dock return at Locker #14. When will I get my refund?",
                ),
                ChatMessage(
                    id = "t4855_m2",
                    sender = MessageSender.AI,
                    senderName = "ResolveAI Assistant",
                    timestamp = "Yesterday",
                    text = "Confirmed! Locker #14 scan received. Your instant refund of $149.00 has been released back to your original card.",
                ),
            ),
            feedbackVote = FeedbackVote.HELPFUL,
        ),
    )

    val defaultHandoffBrief = HandoffBrief(
        issueType = "Missing Delivered Package / Delivery Dispute",
        targetItem = "Order #4821 (AirPods Pro 2 • $249.00)",
        insuredBadge = "Insured",
        steps = listOf(
            "1. Checked GPS delivery radius (Within 5m)",
            "2. Showed Front Porch proof photo (10:18 AM)",
            "3. User verified porch & planter are empty",
        ),
        recommendedAction = "Authorize instant carrier trace or 1-tap store credit refund.",
    )

    val quickReplyChips = listOf(
        "Check neighbor drop-off",
        "Request instant refund",
        "Call delivery driver",
    )

    val allSolutionArticles = listOf(
        SolutionArticle(
            id = "sol_track",
            title = "Track Order",
            subtitle = "Live GPS & ETA",
            category = "Delivery",
            estimatedTime = "< 10s",
            iconKey = "local_shipping",
            accentType = "primary",
            starterPrompt = "Track my Order #4821 live GPS and proof of delivery.",
        ),
        SolutionArticle(
            id = "sol_refund",
            title = "Instant Refund",
            subtitle = "Direct to card in 60s",
            category = "Billing",
            estimatedTime = "< 30s",
            iconKey = "payments",
            accentType = "secondary",
            starterPrompt = "I want to check instant refund eligibility for my order.",
        ),
        SolutionArticle(
            id = "sol_cancel",
            title = "Cancel / Modify",
            subtitle = "Stop shipment",
            category = "Orders",
            estimatedTime = "< 20s",
            iconKey = "edit_calendar",
            accentType = "tertiary",
            starterPrompt = "How can I cancel or modify my active shipment before dispatch?",
        ),
        SolutionArticle(
            id = "sol_account",
            title = "Account Fix",
            subtitle = "Login & 2FA assist",
            category = "Security",
            estimatedTime = "< 30s",
            iconKey = "lock_reset",
            accentType = "tint",
            starterPrompt = "I need help resetting my 2FA and account login verification.",
        ),
        SolutionArticle(
            id = "sol_return",
            title = "Return Item",
            subtitle = "QR label-free drop-off",
            category = "Returns",
            estimatedTime = "< 15s",
            iconKey = "replay",
            accentType = "tertiary",
            starterPrompt = "Generate a label-free return QR code for my recent item.",
        ),
        SolutionArticle(
            id = "sol_damage",
            title = "Damaged Item Claim",
            subtitle = "Photo verify & auto-replace",
            category = "Claims",
            estimatedTime = "< 45s",
            iconKey = "broken_image",
            accentType = "primary",
            starterPrompt = "My item arrived damaged. Help me submit a photo claim.",
        ),
        SolutionArticle(
            id = "sol_warranty",
            title = "Warranty Coverage",
            subtitle = "AppleCare & insured gear",
            category = "Protection",
            estimatedTime = "< 25s",
            iconKey = "verified_user",
            accentType = "secondary",
            starterPrompt = "Check warranty and insured protection coverage on Order #4821.",
        ),
        SolutionArticle(
            id = "sol_address",
            title = "Change Delivery Spot",
            subtitle = "Locker or neighbor drop",
            category = "Delivery",
            estimatedTime = "< 15s",
            iconKey = "home_pin",
            accentType = "primary",
            starterPrompt = "Redirect my next delivery to a secure pickup locker.",
        ),
        SolutionArticle(
            id = "sol_receipt",
            title = "Invoice & Tax Receipt",
            subtitle = "Download itemized PDF",
            category = "Billing",
            estimatedTime = "< 10s",
            iconKey = "receipt_long",
            accentType = "tint",
            starterPrompt = "Send me an itemized tax invoice for Order #4821.",
        ),
    )
}
