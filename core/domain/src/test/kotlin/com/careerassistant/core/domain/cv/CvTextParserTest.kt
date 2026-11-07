package com.careerassistant.core.domain.cv

import com.careerassistant.core.domain.model.CvSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CvTextParserTest {

    private val cv = """
        Deniz Kaya
        Senior Android Developer
        Istanbul, Türkiye | deniz.kaya@example.com | +90 555 010 2030

        SUMMARY
        Android developer with 7 years of experience building fintech apps.
        I care about fast, accessible Compose UIs.

        EXPERIENCE
        Senior Android Developer | Fintory | Istanbul
        Mar 2022 – Present
        • Led the migration to Jetpack Compose across 14 feature modules.
        • Cut cold start time by 38%.
        Android Developer — Pathway Health, Ankara
        Jun 2019 - Feb 2022
        • Responsible for the appointment booking flow.
        Junior Android Developer, Brightloop
        09/2017 - 05/2019
        • Worked on UI bug fixes.

        EDUCATION
        Middle East Technical University
        BSc in Computer Engineering
        2014 - 2018

        Technical Skills:
        Languages: Kotlin, Java
        Android: Jetpack Compose, Coroutines, Room; Hilt
        • Git | Gradle

        PROJECTS
        Habitly — open-source habit tracker
        • 10k downloads on Google Play.

        Certifications
        Associate Android Developer (Google), 2020

        LANGUAGES
        Turkish (Native), English (Fluent)
    """.trimIndent()

    private val parsed = CvTextParser.parse(cv)
    private val content = parsed.content

    @Test
    fun `contact details come from the header`() {
        assertEquals("Deniz Kaya", content.fullName)
        assertEquals("deniz.kaya@example.com", content.email)
        assertEquals("+90 555 010 2030", content.phone)
    }

    @Test
    fun `summary joins its lines`() {
        assertEquals(
            "Android developer with 7 years of experience building fintech apps. I care about fast, accessible Compose UIs.",
            content.summary,
        )
    }

    @Test
    fun `experience entries split on date ranges with title, company and location`() {
        val (fintory, pathway, brightloop) = content.experiences
        assertEquals(3, content.experiences.size)

        assertEquals("Senior Android Developer", fintory.title)
        assertEquals("Fintory", fintory.company)
        assertEquals("Istanbul", fintory.location)
        assertEquals(LocalDate.of(2022, 3, 1), fintory.startDate)
        assertTrue(fintory.isCurrent)
        assertNull(fintory.endDate)
        assertEquals("Led the migration to Jetpack Compose across 14 feature modules.\nCut cold start time by 38%.", fintory.description)

        assertEquals("Pathway Health", pathway.company)
        assertEquals("Ankara", pathway.location)
        assertEquals(LocalDate.of(2022, 2, 1), pathway.endDate)

        assertEquals("Junior Android Developer", brightloop.title)
        assertEquals("Brightloop", brightloop.company)
        assertEquals(LocalDate.of(2017, 9, 1), brightloop.startDate)
        assertEquals(LocalDate.of(2019, 5, 1), brightloop.endDate)
    }

    @Test
    fun `education separates institution, degree and field`() {
        val education = content.education.single()
        assertEquals("Middle East Technical University", education.institution)
        assertEquals("BSc", education.degree)
        assertEquals("Computer Engineering", education.fieldOfStudy)
        assertEquals(LocalDate.of(2018, 1, 1), education.endDate)
    }

    @Test
    fun `skills drop category labels and split on separators`() {
        assertEquals(
            listOf("Kotlin", "Java", "Jetpack Compose", "Coroutines", "Room", "Hilt", "Git", "Gradle"),
            content.skills.map { it.name },
        )
    }

    @Test
    fun `projects, certifications and languages become lists`() {
        assertEquals(listOf("Habitly — open-source habit tracker. 10k downloads on Google Play."), content.projects)
        assertEquals(listOf("Associate Android Developer (Google), 2020"), content.certifications)
        assertEquals(listOf("Turkish (Native)", "English (Fluent)"), content.languages)
    }

    @Test
    fun `all expected sections are detected`() {
        assertTrue(parsed.missingSections.isEmpty())
        assertTrue(CvSection.Projects in parsed.detectedSections)
    }

    @Test
    fun `a single graduation year is the end date`() {
        val education = CvTextParser.parse("Education\nBoğaziçi University, MSc in Software Engineering (2021)").content.education.single()
        assertEquals("Boğaziçi University", education.institution)
        assertEquals("MSc", education.degree)
        assertEquals(LocalDate.of(2021, 1, 1), education.endDate)
        assertNull(education.startDate)
    }

    @Test
    fun `text without headings still yields contact details and reports missing sections`() {
        val parsed = CvTextParser.parse("Ada Lovelace\nada@example.com\nI write programs for the Analytical Engine.")
        assertEquals("Ada Lovelace", parsed.content.fullName)
        assertEquals("ada@example.com", parsed.content.email)
        assertEquals(
            setOf(CvSection.Summary, CvSection.Experience, CvSection.Education, CvSection.Skills),
            parsed.missingSections,
        )
    }

    @Test
    fun `date ranges and years are not mistaken for phone numbers`() {
        val parsed = CvTextParser.parse("Jane Doe\n2014 - 2018\n09/2017 - 05/2019")
        assertEquals("", parsed.content.phone)
    }

    @Test
    fun `lines wrapped by the PDF are joined back onto their bullet`() {
        val experience = CvTextParser.parse(
            """
            Experience
            Android Developer | Acme
            2019 - 2022
            • Built offline-first booking with Room and
            WorkManager for 40k patients.
            • Mentored two developers.
            """.trimIndent(),
        ).content.experiences.single()

        assertEquals(
            "Built offline-first booking with Room and WorkManager for 40k patients.\nMentored two developers.",
            experience.description,
        )
    }

    @Test
    fun `undated experience falls back to a single entry`() {
        val experience = CvTextParser.parse("Experience\nFreelance Android work\nBuilt apps for local businesses.")
            .content.experiences.single()
        assertEquals("Freelance Android work", experience.title)
        assertEquals("Built apps for local businesses.", experience.description)
    }

    @Test
    fun `a Turkish CV is parsed with Turkish headings, months and current-job words`() {
        val text = """
            Ayşe Yılmaz
            ayse.yilmaz@example.com | +90 532 000 11 22

            ÖZET
            Mobil uygulamalarda 6 yıllık deneyime sahip Android geliştiricisi.

            İŞ DENEYİMİ
            Kıdemli Android Geliştirici | Fintory
            Mart 2021 - Halen
            • Ödeme uygulamasını Jetpack Compose\'a taşıdım.

            Android Geliştirici | Pathway
            Eyl 2018 – Şub 2021
            • Randevu akışını geliştirdim.

            EĞİTİM
            Orta Doğu Teknik Üniversitesi
            Lisans, Bilgisayar Mühendisliği, 2018

            YETENEKLER
            Kotlin, Jetpack Compose, Coroutines

            YABANCI DİLLER
            İngilizce, Almanca
        """.trimIndent()

        val result = CvTextParser.parse(text)
        val content = result.content

        assertEquals("Ayşe Yılmaz", content.fullName)
        assertTrue(content.summary.startsWith("Mobil uygulamalarda"))
        assertEquals(2, content.experiences.size)
        val current = content.experiences.first()
        assertEquals(LocalDate.of(2021, 3, 1), current.startDate)
        assertTrue(current.isCurrent)
        assertEquals(LocalDate.of(2018, 9, 1), content.experiences[1].startDate)
        assertEquals(LocalDate.of(2021, 2, 1), content.experiences[1].endDate)
        assertEquals(1, content.education.size)
        assertEquals(listOf("Kotlin", "Jetpack Compose", "Coroutines"), content.skills.map { it.name })
        assertEquals(listOf("İngilizce", "Almanca"), content.languages)
    }
}
