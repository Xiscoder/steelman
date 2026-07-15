package com.steelman.android.data

object SeedData {
    const val CARS_QUESTION_ID = "11111111-1111-1111-1111-111111111111"
    const val REMOTE_QUESTION_ID = "22222222-2222-2222-2222-222222222222"
    const val AGE_QUESTION_ID = "33333333-3333-3333-3333-333333333333"

    val questions = listOf(
        Question(
            id = CARS_QUESTION_ID,
            prompt = "Should cities ban cars from downtown cores on weekdays?",
            sideALabel = "Ban cars downtown",
            sideBLabel = "Keep cars downtown",
            detail = "Public space, climate, equity for people who can't easily switch modes.",
            category = "Cities",
            createdAt = 3,
        ),
        Question(
            id = REMOTE_QUESTION_ID,
            prompt = "Is remote work better for most knowledge workers than full-time office?",
            sideALabel = "Remote-first is better",
            sideBLabel = "Office-first is better",
            detail = "Productivity, mentorship, loneliness, real-estate, and who bears the costs.",
            category = "Work",
            createdAt = 2,
        ),
        Question(
            id = AGE_QUESTION_ID,
            prompt = "Should social platforms be legally required to verify adult users' ages?",
            sideALabel = "Require age verification",
            sideBLabel = "No mandated verification",
            detail = "Child safety, privacy, free speech, and enforcement costs.",
            category = "Technology",
            createdAt = 1,
        ),
    )

    val answers = listOf(
        answer(
            id = "a1111111-1111-1111-1111-111111111111",
            questionId = CARS_QUESTION_ID,
            side = ArgumentSide.A,
            confidence = .92,
            summary = "Argues for reclaiming streets and reducing pollution via a weekday ban.",
            text = "Banning weekday cars downtown reclaims public space for people, cuts pollution where density is highest, and makes transit and walking the default. Cities that tried it saw calmer streets and more foot traffic for local shops. Emergency and disability access can be designed in with permits — the point is ending default car priority, not trapping residents.",
            createdAt = 8,
        ),
        answer(
            id = "b1111111-1111-1111-1111-111111111111",
            questionId = CARS_QUESTION_ID,
            side = ArgumentSide.B,
            confidence = .90,
            summary = "Argues bans harm workers and businesses; prefers pricing and transit.",
            text = "A downtown car ban punishes people who can't easily switch — night-shift workers, parents with gear, small businesses that need deliveries, and disabled drivers when paratransit is thin. Congestion just moves to ring roads. Better tools: congestion pricing, better transit, and targeted delivery windows — without a blanket ban that treats every car trip as frivolous.",
            createdAt = 7,
        ),
        answer(
            id = "a1111111-2222-1111-1111-111111111111",
            questionId = CARS_QUESTION_ID,
            side = ArgumentSide.A,
            confidence = .88,
            summary = "Frames the ban as normal urban regulation and empirically reversible.",
            text = "We already ban lots of things in dense cores for collective benefit — smoking, loud industry, trucks on residential streets. Cars are the last sacred cow. A weekday ban is reversible policy, not permanent exile; measure retail sales and air quality and adjust. The strongest honest version of the ban isn't anti-car — it's pro-city.",
            createdAt = 6,
        ),
        answer(
            id = "b1111111-2222-1111-1111-111111111111",
            questionId = CARS_QUESTION_ID,
            side = ArgumentSide.B,
            confidence = .86,
            summary = "Prefers enforcement of existing rules over a brittle total ban.",
            text = "If the goal is cleaner air and safer streets, enforce existing rules: speed limits, truck routes, bus lanes. A full ban is politically brittle and invites black-market drop-offs at the boundary. Steelmanning the ban's best case still leaves a fairness problem: who gets the scarce exceptions, and who decides?",
            createdAt = 5,
        ),
        answer(
            id = "a2222222-1111-2222-2222-222222222222",
            questionId = REMOTE_QUESTION_ID,
            side = ArgumentSide.A,
            confidence = .90,
            summary = "Defends remote-first for focus, equity of location, and async work.",
            text = "Remote-first respects focus work, cuts commute dead time, and expands the talent pool beyond coastal rent prices. The strongest case for the office — spontaneous mentorship — can be scheduled and measured instead of assumed from proximity. Most knowledge work is async writing and code review; the office is a habit, not a law of nature.",
            createdAt = 4,
        ),
        answer(
            id = "b2222222-1111-2222-2222-222222222222",
            questionId = REMOTE_QUESTION_ID,
            side = ArgumentSide.B,
            confidence = .89,
            summary = "Defends office-first for apprenticeship, trust, and coordination.",
            text = "Junior people learn by overhearing, and trust forms in unscheduled hallway time. Fully remote companies often reintroduce offices under new names — offsites, hubs — because coordination cost is real. The strongest case for office-first is not surveillance; it's apprenticeship and culture that text can't fully carry.",
            createdAt = 3,
        ),
        answer(
            id = "a3333333-1111-3333-3333-333333333333",
            questionId = AGE_QUESTION_ID,
            side = ArgumentSide.A,
            confidence = .87,
            summary = "Supports age verification as an extension of existing platform duties.",
            text = "Platforms already age-gate alcohol ads and payments; verifying age for adult content and social feeds is continuous with that duty of care. Kids cannot meaningfully consent to addictive design. Privacy risks are real, but they're engineerable — government ID tokens, zero-knowledge proofs — not an argument for zero duty.",
            createdAt = 2,
        ),
        answer(
            id = "b3333333-1111-3333-3333-333333333333",
            questionId = AGE_QUESTION_ID,
            side = ArgumentSide.B,
            confidence = .91,
            summary = "Opposes mandates; prefers design and parental tools over ID checkpoints.",
            text = "Mandatory ID checks create a honeypot of identity data, chill anonymous speech, and fail against determined teens with a VPN. The strongest honest version of verification still centralizes power in platforms and governments. Better: default private accounts for minors, parental tools, and design limits — without turning the open web into a checkpoint.",
            createdAt = 1,
        ),
    )

    private fun answer(
        id: String,
        questionId: String,
        side: ArgumentSide,
        confidence: Double,
        summary: String,
        text: String,
        createdAt: Long,
    ) = Answer(
        id = id,
        questionId = questionId,
        claimedSide = side,
        text = text,
        createdAt = createdAt,
        analysis = AnswerAnalysis(
            leanSide = side,
            leanConfidence = confidence,
            containsProfanity = false,
            profanityScore = 0.0,
            summary = summary,
            analyzedAt = createdAt,
        ),
    )
}
