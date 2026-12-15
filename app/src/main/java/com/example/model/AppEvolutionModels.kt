package com.example.model

import androidx.compose.ui.graphics.Color

data class AppVersionRelease(
    val id: String,
    val versionTag: String,
    val codename: String,
    val releasePhase: String,
    val devDateLabel: String,
    val storySummary: String,
    val uiLookDescription: String,
    val mockupBadge: String,
    val mockupHeaderTitle: String,
    val mockupSubtitle: String,
    val mockupBullets: List<String>,
    val previewBgColor: Color,
    val previewSurfaceColor: Color,
    val previewAccentColor: Color,
    val previewSecondaryColor: Color,
    val keyFeatures: List<String>,
    val architectureMilestone: String
)

object AppEvolutionCatalog {

    val allReleases: List<AppVersionRelease> = listOf(
        AppVersionRelease(
            id = "v1",
            versionTag = "v1.0",
            codename = "Genesis Slide Engine",
            releasePhase = "Phase 1 • Origins",
            devDateLabel = "Foundation Build",
            storySummary = "Built from scratch by Ayush (Class 9th) so any student could enter a Topic, Name, and Roll Number and get a complete 6-slide school or college presentation in seconds instead of spending hours formatting manually.",
            uiLookDescription = "Clean, minimal dark-slate single-screen form: 1 dark card at the top for Topic/Name/Roll, 4 classic color swatches, and a straightforward slide carousel with an Export PPTX button.",
            mockupBadge = "CLASSIC v1.0 UI",
            mockupHeaderTitle = "Simple 1-Screen PPT Form",
            mockupSubtitle = "Topic + Name + Roll No -> 6 Slides",
            mockupBullets = listOf(
                "Basic dark navy single card layout",
                "4 starter slide color themes only",
                "Offline OOXML .pptx ZIP generator"
            ),
            previewBgColor = Color(0xFF0B1220),
            previewSurfaceColor = Color(0xFF152036),
            previewAccentColor = Color(0xFF38BDF8),
            previewSecondaryColor = Color(0xFF94A3B8),
            keyFeatures = listOf(
                "6-Slide instant AI outline generator from a single topic prompt",
                "Automatic Student Name & Roll Number cover slide branding",
                "4 starter themes: Cyber, Obsidian Gold, Executive Navy, Nordic Clean",
                "Pure-Kotlin OOXML .pptx file exporter saved cleanly to Downloads"
            ),
            architectureMilestone = "Kotlin + Jetpack Compose + Custom OOXML PPTX ZIP Builder"
        ),
        AppVersionRelease(
            id = "v2",
            versionTag = "v2.0",
            codename = "Cyber Neon & Cloud QR",
            releasePhase = "Phase 2 • Cloud & Sharing",
            devDateLabel = "Cloud Expansion",
            storySummary = "Upgraded from a local single-user builder into a cloud-synced classroom app. Added Google Sign-In, Firestore Zero-Trust cloud storage, PDF handout export, and 6-character Classroom QR codes so classmates could scan and open decks immediately.",
            uiLookDescription = "Introduced the iconic AYZENIX Electric Cyan & Laser Crimson neon borders, dark Cyber Void backdrop, Bottom Navigation tabs (Create, My Decks, History, Admin), and QR Share modal.",
            mockupBadge = "CYBER NEON v2.0",
            mockupHeaderTitle = "Cloud Decks + QR Classroom Share",
            mockupSubtitle = "Cyan/Crimson Glow • Join Code: AYZ742",
            mockupBullets = listOf(
                "Electric cyan & crimson neon card borders",
                "Bottom Nav + My Decks + Offline History",
                "Scan QR code or enter 6-char Join Code"
            ),
            previewBgColor = Color(0xFF04060C),
            previewSurfaceColor = Color(0xFF0F1627),
            previewAccentColor = Color(0xFF00D4FF),
            previewSecondaryColor = Color(0xFFFF2E54),
            keyFeatures = listOf(
                "Google Sign-In via Jetpack Credential Manager + Zero-Trust Firestore rules",
                "6-character Classroom Join Codes & scannable QR code cards",
                "High-DPI .PDF slide handout exporter alongside .PPTX",
                "Auto-save Draft Recovery + Resume Editing card on Home"
            ),
            architectureMilestone = "Firebase Auth + Firestore Rules + Room Offline History + PDF Canvas Engine"
        ),
        AppVersionRelease(
            id = "v5",
            versionTag = "v5.0",
            codename = "HyperNova Glass Studio",
            releasePhase = "Phase 3 • Frosted Studio",
            devDateLabel = "Visual & Studio Leap",
            storySummary = "Redesigned the entire visual engine with live flowing aurora orbs and translucent frosted glass cards. Launched the multi-tool AI Studio, 30-second Voice-to-Slide pitch builder, Image Studio, and the Founder Intro story.",
            uiLookDescription = "Translucent frosted glass cards over animated glowing aurora spheres (HyperNova v5, Solar Ember v5, Neon Matrix v5) with a 1-tap theme switcher orb strip right on Home.",
            mockupBadge = "FROSTED GLASS v5.0",
            mockupHeaderTitle = "Animated Aurora + 10 AI Tools",
            mockupSubtitle = "Frosted Glass Moods & Voice-to-Slide",
            mockupBullets = listOf(
                "3D-depth floating neon aurora orbs",
                "Voice-to-Slide 30s Hindi/English recorder",
                "Image Studio, Flashcards & Doc-to-Deck"
            ),
            previewBgColor = Color(0xFF070416),
            previewSurfaceColor = Color(0xFF160E36),
            previewAccentColor = Color(0xFFFFD166),
            previewSecondaryColor = Color(0xFF2EE6D6),
            keyFeatures = listOf(
                "Animated frosted glass UI engine with 1-tap Glass Mood switcher",
                "Voice-to-Slide Instant Builder (speak 30s -> complete presentation)",
                "AI Image Studio (generate & edit 1K visuals), Flashcards & Document Scanner",
                "Synchronized per-slide Voice-Over recorder & AI caption alignment"
            ),
            architectureMilestone = "Animated Aurora Backdrop + Firebase AI Logic Multimodal + TTS Sync"
        ),
        AppVersionRelease(
            id = "v7",
            versionTag = "v7.0",
            codename = "Dhakar Cyber Kernel",
            releasePhase = "Phase 4 • Command & RBAC",
            devDateLabel = "Root Shell Upgrade",
            storySummary = "Added enterprise-grade command controls, Matrix cyber aesthetics, and multi-tier team management so the Root Owner could appoint Admins, Sub-Admins, Moderators & Editors with custom official Digital ID cards.",
            uiLookDescription = "Introduced the glowing Matrix Green Dhakar Loading Matrix, Tier-0 Hacker Terminal CLI window, and downloadable AYZENIX Official Identity Cards.",
            mockupBadge = "DHAKAR MATRIX v7.0",
            mockupHeaderTitle = "Hacker CLI Shell & Team RBAC",
            mockupSubtitle = "Matrix Green Terminal • ID: AYZ-HCK-0001",
            mockupBullets = listOf(
                "Pulsing Matrix Green boot overlay",
                "CLI commands: status, decks, broadcast",
                "Shareable PNG Official Staff ID Cards"
            ),
            previewBgColor = Color(0xFF040B08),
            previewSurfaceColor = Color(0xFF0A1F17),
            previewAccentColor = Color(0xFF22E58A),
            previewSecondaryColor = Color(0xFF00D4FF),
            keyFeatures = listOf(
                "Owner-only Hacker Terminal CLI (users, decks, settings, broadcasts)",
                "5-Tier RBAC Hierarchy: Tier 0 Owner -> Half-Admin -> Sub-Admin -> Moderator/Editor",
                "Official AYZENIX Digital Identity Cards with 1-tap PNG share",
                "Wireless OTA In-App Update publisher & Broadcast Push Alerts (FCM)"
            ),
            architectureMilestone = "Tiered Firestore RBAC Rules + FCM Broadcasts + Canvas ID Card Renderer"
        ),
        AppVersionRelease(
            id = "v10",
            versionTag = "v10.0",
            codename = "Apex Omni AI Suite",
            releasePhase = "Phase 5 • Pro Readiness",
            devDateLabel = "Omni Intelligence",
            storySummary = "Transformed AYZENIX into a complete stage-ready powerhouse: added 4-Tier AI Model Failover Shield, AI Deck Readiness Audit, Viva Cross-Question Simulator, Presenter Teleprompter HUD, and 1-Click White-Label BYOK.",
            uiLookDescription = "Midnight obsidian glass paired with Titanium Gold & Hyper-Mint accents, Bento tool directory with 17 AI tools, and live A+ grading gauges.",
            mockupBadge = "APEX OMNI v10.0",
            mockupHeaderTitle = "Viva AI + Teleprompter + BYOK",
            mockupSubtitle = "4-Tier AI Shield • Gold & Mint Glass",
            mockupBullets = listOf(
                "A+ Deck Readiness & Viva Q&A Simulator",
                "Scrolling Presenter Teleprompter HUD",
                "1-Click White-Label + Client BYOK API"
            ),
            previewBgColor = Color(0xFF03050C),
            previewSurfaceColor = Color(0xFF0B1124),
            previewAccentColor = Color(0xFFFFC857),
            previewSecondaryColor = Color(0xFF00F5D4),
            keyFeatures = listOf(
                "4-Tier Multi-Model AI Ladder (Hydrogen 4, Flash-Lite 3.5, Flash 3.8, Argon 4)",
                "Deck Readiness Score (A+ audit) & AI Examiner/VC Viva Simulator",
                "Presenter Teleprompter HUD with auto-scroll & script export",
                "White-Label & Client BYOK Gemini Gateway + WhatsApp AI Responder"
            ),
            architectureMilestone = "Multi-Model Quota Shield + Structured JSON Viva Engine + Adaptive Rail UI"
        ),
        AppVersionRelease(
            id = "v15",
            versionTag = "v15.0",
            codename = "Titanium Live Class & Recap PPT",
            releasePhase = "Phase 6 • Built-In Classroom",
            devDateLabel = "In-App Study Hub",
            storySummary = "Eliminated external meeting apps completely! Teachers and mentors can host live classes directly inside AYZENIX with camera, live whiteboard, slides, code lab, student hand-raise, and automatic AI Class Recap PPTs docked beside every class.",
            uiLookDescription = "Brushed Titanium Obsidian glass with a split side-by-side Class Card: Live Classroom Workspace on the left and the generated AI Class PPT tile docked right on the side.",
            mockupBadge = "TITANIUM v15.0",
            mockupHeaderTitle = "In-App Live Class + Side AI PPT",
            mockupSubtitle = "Zero External Meet App Required",
            mockupBullets = listOf(
                "In-app Cam, Whiteboard, Slides & Code",
                "Live speech-to-caption broadcast stream",
                "End Class -> Auto AI PPT attached beside"
            ),
            previewBgColor = Color(0xFF02040A),
            previewSurfaceColor = Color(0xFF0A1428),
            previewAccentColor = Color(0xFF00F0FF),
            previewSecondaryColor = Color(0xFF10B981),
            keyFeatures = listOf(
                "In-App Live Classroom: CameraX Stage, Synced Whiteboard, Code Lab & Live Slides",
                "Live Student Presence, Hand-Raise queue & Q&A Doubts thread",
                "Auto Post-Class AI PPT: End class and Gemini builds a Recap PPT beside the session",
                "Titanium v15 & Quantum Pulse v15 brushed obsidian themes"
            ),
            architectureMilestone = "CameraX Live Stage + Real-Time Whiteboard Sync + Post-Class Gemini Recap Pipeline"
        ),
        AppVersionRelease(
            id = "v20",
            versionTag = "v20.0.1",
            codename = "Quantum Infinity & Blue Pulse",
            releasePhase = "Phase 7 • Voice AI & Timeline",
            devDateLabel = "Voice AI Milestone",
            storySummary = "Introduced Blue Pulse — a hands-free Voice-to-Voice AI assistant where you speak your question aloud and AYZENIX thinks and speaks the answer back to you in natural English, Hindi, or Hinglish — plus the interactive App Evolution showcase.",
            uiLookDescription = "Deep Void Quantum Obsidian with Plasma Ultraviolet & Quantum Cyan aurora glass, glowing concentric Blue Pulse voice waves, and the interactive v1 -> v20 Time-Machine.",
            mockupBadge = "QUANTUM INFINITY v20.0.1",
            mockupHeaderTitle = "Blue Pulse Voice AI + App History",
            mockupSubtitle = "Bolke Puchho -> AI Bolke Jawab Dega",
            mockupBullets = listOf(
                "Glowing Blue Pulse Voice-to-Voice Orb",
                "Hands-free Hindi/Hinglish/English TTS",
                "Interactive v1 -> v20 Evolution Hub"
            ),
            previewBgColor = Color(0xFF010207),
            previewSurfaceColor = Color(0xFF070E20),
            previewAccentColor = Color(0xFF00F0FF),
            previewSecondaryColor = Color(0xFFB026FF),
            keyFeatures = listOf(
                "Blue Pulse Voice-to-Voice AI: Speak naturally & hear spoken AI answers back",
                "Hands-free Auto-Listen conversation loop with bilingual EN/HI voice control",
                "App Evolution Showcase: Inspect how v1 looked & every feature up to v20.0.1",
                "Quantum Infinity v20 & Nebula Pulse v20 flagship glass & slide themes"
            ),
            architectureMilestone = "Quantum Infinity Kernel + SpeechRecognizer/Audio + AI Speech Synthesis Loop"
        ),
        AppVersionRelease(
            id = "v25",
            versionTag = "v25.0.0",
            codename = "Aether Singularity & Mind Map AI",
            releasePhase = "Phase 8 • Visual Graph & Rewrite",
            devDateLabel = "Mind Map Milestone",
            storySummary = "Our biggest leap yet: Aether Singularity v25! Adds an interactive AI Mind Map & Study Graph Builder inside AI Studio, AI Slide Architect 1-tap rewrite modes (Shorter Keynote / Exam Deep-Dive / Real-World Stats) inside Deck Viewer, and our signature Ionized Cyan & Hyper-Rose frosted glass engine.",
            uiLookDescription = "Aether Singularity obsidian glass glowing with ionized cyan (#00E5FF), hyper-rose (#FF2A85), and champagne gold (#FFE082), custom Canvas radial Mind Map graphs, and AI Slide Architect docks.",
            mockupBadge = "AETHER SINGULARITY v25.0.0",
            mockupHeaderTitle = "Mind Map AI + Slide Architect",
            mockupSubtitle = "v25 Flagship • Cyan, Rose & Gold",
            mockupBullets = listOf(
                "AI Mind Map visual study graph -> PPT",
                "1-Tap AI Slide Polish (Short/Exam/Stats)",
                "Aether Singularity v25 & Solar Aurora v25"
            ),
            previewBgColor = Color(0xFF010206),
            previewSurfaceColor = Color(0xFF060E21),
            previewAccentColor = Color(0xFF00E5FF),
            previewSecondaryColor = Color(0xFFFF2A85),
            keyFeatures = listOf(
                "AI Mind Map Lab: Turn any topic or notes into an interactive radial concept map + 1-tap PPT",
                "AI Slide Architect inside Deck Viewer: 1-tap rewrite slides for Keynote, Exam Viva, or Stats",
                "Aether Singularity v25 & Solar Aurora v25 flagship frosted glass & slide themes",
                "Full v1.0 -> v25.0.0 App Evolution Showcase + Blue Pulse Voice AI integration"
            ),
            architectureMilestone = "Aether Singularity Kernel + Canvas Mind-Map Renderer + In-Deck AI Slide Architect"
        ),
        AppVersionRelease(
            id = "v30",
            versionTag = "v30.0.0",
            codename = "HyperNova Sovereign & Reimagined UI",
            releasePhase = "Phase 9 • Current Flagship",
            devDateLabel = "Complete Redesign",
            storySummary = "A ground-up architectural & visual overhaul from Login to Deck Studio! Replaces repetitive stacked screens with an asymmetric Bento Login portal, streamlined 2-mode Home Command Center (PPT Builder + Categorized Explore Hub), brand-new 3D obsidian-gold Cyber Crest logo, and razor cyan-crimson carbon glass.",
            uiLookDescription = "HyperNova Sovereign void-carbon surfaces with razor cyber-teal (#00F5D4), hyper-crimson (#FF1E6E), and champagne gold (#FFE29A), floating auth card hero overlap, quick-mode workspace switcher, and clean categorized bento navigation.",
            mockupBadge = "HYPERNOVA SOVEREIGN v30.0.0",
            mockupHeaderTitle = "All-New V30 Bento UI + Crest",
            mockupSubtitle = "Reimagined Login, Home & Dock",
            mockupBullets = listOf(
                "3D Obsidian & Gold AYZENIX V30 Crest",
                "Asymmetric Hero Login + Bento Highlights",
                "PPT Builder | Explore Hub 2-Mode Home"
            ),
            previewBgColor = Color(0xFF03040A),
            previewSurfaceColor = Color(0xFF0D1426),
            previewAccentColor = Color(0xFF00F5D4),
            previewSecondaryColor = Color(0xFFFF1E6E),
            keyFeatures = listOf(
                "Brand-new V30 3D obsidian & champagne-gold AYZENIX Cyber Crest logo & adaptive launcher icon",
                "Redesigned Login portal with hero banner overlap, sleek segmented tabs & Bento highlights grid",
                "Reorganized Home workspace: instant PPT Builder up front + categorized Explore Hub tab",
                "HyperNova Sovereign v30 & Chrome Noir Gold v30 flagship glass & slide themes"
            ),
            architectureMilestone = "HyperNova Sovereign Shell + Bento Workspace Architecture + V30 Cyber Crest"
        )
    )
}
