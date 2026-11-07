package com.careerassistant.core.data.backup

import android.content.Context
import android.net.Uri
import com.careerassistant.core.common.dispatchers.AppDispatcher
import com.careerassistant.core.common.dispatchers.Dispatcher
import com.careerassistant.core.database.CareerDatabase
import com.careerassistant.core.database.dao.BackupDao
import com.careerassistant.core.database.entity.CoverLetterEntity
import com.careerassistant.core.database.entity.CvAnalysisEntity
import com.careerassistant.core.database.entity.EducationEntity
import com.careerassistant.core.database.entity.InterviewMessageEntity
import com.careerassistant.core.database.entity.InterviewSessionEntity
import com.careerassistant.core.database.entity.JobApplicationEntity
import com.careerassistant.core.database.entity.JobDescriptionEntity
import com.careerassistant.core.database.entity.JobMatchEntity
import com.careerassistant.core.database.entity.ResumeEntity
import com.careerassistant.core.database.entity.SkillEntity
import com.careerassistant.core.database.entity.UserProfileEntity
import com.careerassistant.core.database.entity.WorkExperienceEntity
import com.careerassistant.core.database.transaction.TransactionRunner
import com.careerassistant.core.domain.repository.BackupRepository
import com.careerassistant.core.domain.repository.BackupResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

/**
 * The backup file: every table as it is stored, plus the schema version it came from.
 * Using the database rows (rather than domain models) keeps ids and links intact.
 */
@Serializable
internal data class BackupFile(
    val format: String = FORMAT,
    @SerialName("schema_version") val schemaVersion: Int,
    @SerialName("exported_at") val exportedAt: String,
    val profiles: List<UserProfileEntity> = emptyList(),
    val resumes: List<ResumeEntity> = emptyList(),
    val experiences: List<WorkExperienceEntity> = emptyList(),
    val education: List<EducationEntity> = emptyList(),
    val skills: List<SkillEntity> = emptyList(),
    @SerialName("cv_analyses") val cvAnalyses: List<CvAnalysisEntity> = emptyList(),
    @SerialName("job_descriptions") val jobDescriptions: List<JobDescriptionEntity> = emptyList(),
    @SerialName("job_matches") val jobMatches: List<JobMatchEntity> = emptyList(),
    @SerialName("interview_sessions") val interviewSessions: List<InterviewSessionEntity> = emptyList(),
    @SerialName("interview_messages") val interviewMessages: List<InterviewMessageEntity> = emptyList(),
    @SerialName("cover_letters") val coverLetters: List<CoverLetterEntity> = emptyList(),
    val applications: List<JobApplicationEntity> = emptyList(),
) {
    /** Records the user would recognise as "their data". */
    val itemCount: Int
        get() = resumes.size + jobMatches.size + interviewSessions.size + coverLetters.size + applications.size +
            experiences.count { it.profileId != null } + education.count { it.profileId != null } + skills.count { it.profileId != null }

    companion object {
        const val FORMAT = "career-assistant-backup"
    }
}

internal class OfflineBackupRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dao: BackupDao,
    private val transaction: TransactionRunner,
    private val clock: Clock,
    @param:Dispatcher(AppDispatcher.IO) private val ioDispatcher: CoroutineDispatcher,
) : BackupRepository {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun export(uri: String): BackupResult = withContext(ioDispatcher) {
        guard {
            val backup = transaction { snapshot() }
            val text = encode(backup)
            context.contentResolver.openOutputStream(Uri.parse(uri), "wt")?.use { it.write(text.toByteArray()) }
                ?: return@guard BackupResult.Failed
            BackupResult.Done(backup.itemCount)
        }
    }

    override suspend fun restore(uri: String): BackupResult = withContext(ioDispatcher) {
        guard {
            val text = context.contentResolver.openInputStream(Uri.parse(uri))?.use { it.readBytes().decodeToString() }
                ?: return@guard BackupResult.Failed
            val backup = parse(text) ?: return@guard BackupResult.NotABackup
            if (backup.schemaVersion > CareerDatabase.VERSION) return@guard BackupResult.TooNew
            transaction { replaceAll(backup) }
            BackupResult.Done(backup.itemCount)
        }
    }

    internal fun encode(backup: BackupFile): String = json.encodeToString(BackupFile.serializer(), backup)

    /** Null when [text] isn't one of our backups. */
    internal fun parse(text: String): BackupFile? = try {
        val header = json.parseToJsonElement(text).jsonObject
        if (header["format"]?.jsonPrimitive?.content != BackupFile.FORMAT) return null
        header["schema_version"]?.jsonPrimitive?.int ?: return null
        json.decodeFromString(BackupFile.serializer(), text)
    } catch (e: SerializationException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

    internal suspend fun snapshot() = BackupFile(
        schemaVersion = CareerDatabase.VERSION,
        exportedAt = Instant.now(clock).toString(),
        profiles = dao.profiles(),
        resumes = dao.resumes(),
        experiences = dao.experiences(),
        education = dao.education(),
        skills = dao.skills(),
        cvAnalyses = dao.cvAnalyses(),
        jobDescriptions = dao.jobDescriptions(),
        jobMatches = dao.jobMatches(),
        interviewSessions = dao.interviewSessions(),
        interviewMessages = dao.interviewMessages(),
        coverLetters = dao.coverLetters(),
        applications = dao.applications(),
    )

    /** Clears every table children-first, then inserts parents-first so foreign keys hold. */
    internal suspend fun replaceAll(backup: BackupFile) {
        dao.clearInterviewMessages()
        dao.clearInterviewSessions()
        dao.clearCoverLetters()
        dao.clearApplications()
        dao.clearJobMatches()
        dao.clearJobDescriptions()
        dao.clearCvAnalyses()
        dao.clearSkills()
        dao.clearEducation()
        dao.clearExperiences()
        dao.clearResumes()
        dao.clearProfiles()

        dao.insertProfiles(backup.profiles)
        dao.insertResumes(backup.resumes)
        dao.insertExperiences(backup.experiences)
        dao.insertEducation(backup.education)
        dao.insertSkills(backup.skills)
        dao.insertCvAnalyses(backup.cvAnalyses)
        dao.insertJobDescriptions(backup.jobDescriptions)
        dao.insertJobMatches(backup.jobMatches)
        dao.insertInterviewSessions(backup.interviewSessions)
        dao.insertInterviewMessages(backup.interviewMessages)
        dao.insertCoverLetters(backup.coverLetters)
        dao.insertApplications(backup.applications)
    }

    private inline fun guard(block: () -> BackupResult): BackupResult = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        BackupResult.Failed
    } catch (e: SecurityException) {
        BackupResult.Failed
    } catch (e: IllegalStateException) {
        // Room wraps constraint failures; the transaction was rolled back.
        BackupResult.Failed
    } catch (e: android.database.SQLException) {
        BackupResult.Failed
    }
}
