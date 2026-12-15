package com.example.ui.viewmodel

import com.example.model.CuratedTemplate
import com.example.model.DeckStatus
import com.example.model.PresentationDeck
import com.example.model.SlideItem
import com.example.model.SlideLayoutType
import com.example.model.SlideThemeId

fun buildSamplePreviewDecks(userId: String): List<PresentationDeck> {
    return listOf(
        PresentationDeck(
            id = "preview_deck_1",
            userId = userId,
            topic = "Artificial Intelligence in Modern Medicine",
            studentName = "Preview Explorer",
            rollNumber = "PREVIEW-01",
            course = "B.Tech CSE",
            institution = "AYZENIX Demo Academy",
            themeId = SlideThemeId.ROYAL_INDIGO.name,
            layoutTemplateId = "AUTO_BALANCED",
            photoStyle = "DSLR_PHOTOJOURNALISM",
            status = DeckStatus.APPROVED.name,
            slideCount = 4,
            slides = listOf(
                SlideItem(
                    slideNumber = 1,
                    title = "AI in Modern Medicine",
                    subtitle = "Transforming diagnostics, drug discovery & patient care",
                    layoutType = SlideLayoutType.COVER.name,
                    bullets = listOf("Accelerating early disease detection", "Precision oncology and genomics", "Autonomous surgical robotics"),
                    speakerNotes = "Welcome to our preview presentation on AI in modern medicine."
                ),
                SlideItem(
                    slideNumber = 2,
                    title = "Diagnostic Accuracy & Metrics",
                    subtitle = "Comparative performance vs traditional radiology",
                    layoutType = SlideLayoutType.METRICS_HIGHLIGHT.name,
                    bullets = listOf("98.4% detection rate in early MRI scans", "4x faster triage in emergency rooms", "Zero fatigue algorithmic reading"),
                    highlightMetric = "98.4%",
                    highlightLabel = "Diagnostic Precision",
                    speakerNotes = "Notice how highlight metrics instantly draw focus to clinical impact."
                ),
                SlideItem(
                    slideNumber = 3,
                    title = "Drug Discovery Pipeline",
                    subtitle = "From molecular simulation to clinical trials in months",
                    layoutType = SlideLayoutType.SPLIT_PHOTO_RIGHT.name,
                    bullets = listOf("Generative chemistry models", "Predicting protein folding structures", "Simulating toxicity profiles"),
                    speakerNotes = "AI reduces drug discovery timelines from a decade to under 12 months."
                ),
                SlideItem(
                    slideNumber = 4,
                    title = "The Future of Healthcare",
                    subtitle = "Empowering physicians and saving millions of lives",
                    layoutType = SlideLayoutType.CLOSING.name,
                    bullets = listOf("Continuous remote patient monitoring", "Personalized gene-targeted therapies", "Open access global medical intelligence"),
                    speakerNotes = "Thank you for exploring AYZENIX without login."
                )
            )
        ),
        PresentationDeck(
            id = "preview_deck_2",
            userId = userId,
            topic = "Renewable Solar & Smart Grids",
            studentName = "Preview Explorer",
            rollNumber = "PREVIEW-01",
            course = "B.Tech Electrical",
            institution = "AYZENIX Demo Academy",
            themeId = SlideThemeId.EMERALD_EDITORIAL.name,
            layoutTemplateId = "DATA_METRICS_FOCUS",
            photoStyle = "DSLR_PHOTOJOURNALISM",
            status = DeckStatus.GENERATED.name,
            slideCount = 3,
            slides = listOf(
                SlideItem(
                    slideNumber = 1,
                    title = "Renewable Solar & Smart Grids",
                    subtitle = "Decentralized clean energy networks for sustainable cities",
                    layoutType = SlideLayoutType.COVER.name,
                    bullets = listOf("Solar PV efficiency breakthroughs", "AI-driven load balancing", "Battery storage innovations"),
                    speakerNotes = "Previewing clean energy transition."
                ),
                SlideItem(
                    slideNumber = 2,
                    title = "Grid Efficiency Metrics",
                    subtitle = "Real-time energy distribution optimization",
                    layoutType = SlideLayoutType.METRICS_HIGHLIGHT.name,
                    bullets = listOf("35% reduction in transmission loss", "99.99% uptime with autonomous rerouting", "Sub-second peak demand response"),
                    highlightMetric = "35%",
                    highlightLabel = "Loss Reduction",
                    speakerNotes = "Smart grids ensure zero waste."
                ),
                SlideItem(
                    slideNumber = 3,
                    title = "Clean Energy Future",
                    subtitle = "Powering tomorrow with zero carbon footprint",
                    layoutType = SlideLayoutType.CLOSING.name,
                    bullets = listOf("Universal clean power access", "Electric vehicle V2G integration", "Decentralized microgrids"),
                    speakerNotes = "Explore more topics by creating your own deck."
                )
            )
        )
    )
}

fun buildSamplePreviewTemplates(): List<CuratedTemplate> {
    return listOf(
        CuratedTemplate(
            id = "tmpl_ai_med",
            title = "Artificial Intelligence in Modern Medicine",
            category = "Medical Tech",
            recommendedThemeId = SlideThemeId.ROYAL_INDIGO.name,
            suggestedSlideCount = 4L,
            description = "Explore how machine learning and computer vision are revolutionizing healthcare diagnostics and drug discovery."
        ),
        CuratedTemplate(
            id = "tmpl_solar",
            title = "Renewable Solar & Smart Grids",
            category = "Clean Energy",
            recommendedThemeId = SlideThemeId.EMERALD_EDITORIAL.name,
            suggestedSlideCount = 3L,
            description = "High-impact slides covering solar power efficiency, decentralized microgrids, and intelligent load balancing."
        ),
        CuratedTemplate(
            id = "tmpl_space",
            title = "Space Exploration & Mars Habitats",
            category = "Aerospace",
            recommendedThemeId = SlideThemeId.OBSIDIAN_GOLD.name,
            suggestedSlideCount = 4L,
            description = "Discover the engineering and life support systems required for permanent human settlement on Mars."
        ),
        CuratedTemplate(
            id = "tmpl_cyber",
            title = "Cybersecurity & Zero Trust Architecture",
            category = "Computing",
            recommendedThemeId = SlideThemeId.NORDIC_MINIMAL.name,
            suggestedSlideCount = 4L,
            description = "Modern security paradigms based on continuous verification, micro-segmentation, and encryption."
        )
    )
}
